package com.translog.financeiro.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.application.ContratosParaFaturamento;
import com.translog.comercial.application.ContratosParaFaturamento.FreteCalculado;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.financeiro.application.FinanceiroViews.FaturamentoView;
import com.translog.financeiro.application.FinanceiroViews.ItemFaturamentoView;
import com.translog.financeiro.application.FinanceiroViews.ResultadoFaturamento;
import com.translog.financeiro.application.FinanceiroViews.SemFaturamento;
import com.translog.financeiro.domain.CalculoDeFaturamento;
import com.translog.financeiro.domain.CalculoDeFaturamento.ItemDeFrete;
import com.translog.financeiro.domain.CalculoDeFaturamento.Totais;
import com.translog.financeiro.domain.Faturamento;
import com.translog.financeiro.domain.GatilhoDeFaturamento;
import com.translog.financeiro.domain.GatilhoDeFaturamento.Decisao;
import com.translog.financeiro.domain.GatilhoDeFaturamento.PedidoNaViagem;
import com.translog.financeiro.domain.LancamentoFinanceiro;
import com.translog.financeiro.infrastructure.FaturamentoRepository;
import com.translog.financeiro.infrastructure.LancamentoRepository;
import com.translog.rastreabilidade.application.AtrasosDePedidos;
import com.translog.viagens.application.ViagemConcluida;
import com.translog.viagens.application.ViagensParaFinanceiro;
import com.translog.viagens.application.ViagensParaFinanceiro.ViagemFinanceira;
import com.translog.wms.application.PedidosParaFinanceiro;
import com.translog.wms.application.PedidosParaFinanceiro.PedidoFinanceiro;

/** Faturamento pós-viagem (RF-20, RN-13): um por cliente, idempotente, gera lançamento a receber. */
@Service
@Transactional
public class FaturamentoService {

    private static final String ENTIDADE = "faturamento";

    public record FiltroFaturamento(Long idCliente, Long idViagem) {
    }

    private final FaturamentoRepository faturamentos;
    private final LancamentoRepository lancamentos;
    private final PedidosParaFinanceiro pedidos;
    private final ContratosParaFaturamento contratos;
    private final AtrasosDePedidos atrasos;
    private final ViagensParaFinanceiro viagens;
    private final Auditor auditor;
    private final Clock relogio;

    public FaturamentoService(FaturamentoRepository faturamentos, LancamentoRepository lancamentos,
            PedidosParaFinanceiro pedidos, ContratosParaFaturamento contratos, AtrasosDePedidos atrasos,
            ViagensParaFinanceiro viagens, Auditor auditor, Clock relogio) {
        this.faturamentos = faturamentos;
        this.lancamentos = lancamentos;
        this.pedidos = pedidos;
        this.contratos = contratos;
        this.atrasos = atrasos;
        this.viagens = viagens;
        this.auditor = auditor;
        this.relogio = relogio;
    }

    /** Reação ao evento de viagem concluída; falha aqui desfaz a finalização (mesma transação). */
    public ResultadoFaturamento aoConcluirViagem(ViagemConcluida evento) {
        ViagemFinanceira viagem = viagens.porId(evento.idViagem())
                .orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
        return gerar(viagem, evento.idsPedidos(), viagem.idUsuarioCriacao());
    }

    @Transactional(readOnly = true)
    public FaturamentoView obter(UUID id) {
        return visao(faturamentos.findByPublicId(id).orElseThrow(() -> new NaoEncontradoException(
                "Faturamento não encontrado")));
    }

    @Transactional(readOnly = true)
    public Page<FaturamentoView> listar(FiltroFaturamento filtro, Pageable pageable) {
        Specification<Faturamento> spec = (raiz, q, cb) -> cb.conjunction();
        if (filtro.idCliente() != null) {
            spec = spec.and((raiz, q, cb) -> cb.equal(raiz.get("idCliente"), filtro.idCliente()));
        }
        if (filtro.idViagem() != null) {
            spec = spec.and((raiz, q, cb) -> cb.equal(raiz.get("idViagem"), filtro.idViagem()));
        }
        return faturamentos.findAll(spec, pageable).map(this::visao);
    }

    public FaturamentoView cancelar(UUID id, Long idUsuario) {
        Faturamento faturamento = faturamentos.findByPublicId(id)
                .orElseThrow(() -> new NaoEncontradoException("Faturamento não encontrado"));
        var antes = faturamento.snapshot();
        faturamento.cancelar(relogio.instant());
        List<LancamentoFinanceiro> contas = lancamentos.findByIdFaturamento(faturamento.getId());
        for (LancamentoFinanceiro l : contas) {
            if (l.liquidado()) {
                throw new ConflitoException("Não é possível cancelar: há lançamento já liquidado");
            }
            auditor.registrar(new RegistroAuditoria("lancamento_financeiro", l.getId(), OperacaoAuditoria.DELETE,
                    l.snapshot(), Map.of(), idUsuario));
            lancamentos.delete(l);
        }
        faturamentos.flush();
        auditor.registrar(new RegistroAuditoria(ENTIDADE, faturamento.getId(), OperacaoAuditoria.UPDATE, antes,
                faturamento.snapshot(), idUsuario));
        return visao(faturamento);
    }

    ResultadoFaturamento gerar(ViagemFinanceira viagem, Set<Long> idsPedidos, Long idUsuarioEmissao) {
        if (idsPedidos.isEmpty()) {
            return new ResultadoFaturamento(List.of(), List.of());
        }
        List<PedidoFinanceiro> lista = pedidos.porIds(idsPedidos);
        LocalDate data = viagem.dataFim() == null ? LocalDate.now(relogio)
                : LocalDate.ofInstant(viagem.dataFim(), ZoneOffset.UTC);
        Set<Long> idsAtrasados = atrasos.atrasados(
                lista.stream().filter(p -> "ENTREGUE".equals(p.status())).map(PedidoFinanceiro::id).toList());

        Map<Long, List<PedidoFinanceiro>> porCliente = lista.stream()
                .collect(Collectors.groupingBy(PedidoFinanceiro::idCliente, LinkedHashMap::new, Collectors.toList()));

        List<FaturamentoView> gerados = new ArrayList<>();
        List<SemFaturamento> sem = new ArrayList<>();

        for (var entry : porCliente.entrySet()) {
            Long idCliente = entry.getKey();
            if (faturamentos.existsByIdViagemAndIdCliente(viagem.id(), idCliente)) {
                faturamentos.findByIdViagemOrderByIdAsc(viagem.id()).stream()
                        .filter(f -> f.getIdCliente().equals(idCliente)).findFirst().ifPresent(f -> gerados.add(visao(f)));
                continue;
            }
            List<PedidoNaViagem> naViagem = entry.getValue().stream()
                    .map(p -> new PedidoNaViagem(p.id(), p.numero(), p.status())).toList();
            Decisao decisao = GatilhoDeFaturamento.avaliar(naViagem);
            if (!decisao.gerar()) {
                sem.add(new SemFaturamento(idCliente, decisao.motivo()));
                continue;
            }
            BigDecimal multaPct = contratos.percentualMultaAtraso(idCliente, data);
            List<ItemDeFrete> itensFrete = new ArrayList<>();
            Long idTabela = null;
            for (PedidoFinanceiro cobravel : entry.getValue().stream()
                    .filter(p -> decisao.cobraveis().stream().anyMatch(c -> c.id().equals(p.id()))).toList()) {
                FreteCalculado frete = contratos.calcularFrete(cobravel.idCliente(), cobravel.ufOrigem(),
                        cobravel.ufDestino(), cobravel.pesoKg(), cobravel.distanciaKm(), cobravel.valorMercadoria(),
                        data);
                idTabela = frete.idTabelaFrete();
                itensFrete.add(new ItemDeFrete(cobravel.id(), "Frete pedido " + cobravel.numero(), frete.valor(),
                        idsAtrasados.contains(cobravel.id())));
            }
            Totais totais = CalculoDeFaturamento.calcular(itensFrete, multaPct);
            Faturamento emitido = Faturamento.emitir(gerarNumero(), viagem.id(), idCliente, idTabela, idUsuarioEmissao,
                    totais, itensFrete, relogio.instant());
            emitido = faturamentos.saveAndFlush(emitido);
            auditor.registrar(new RegistroAuditoria(ENTIDADE, emitido.getId(), OperacaoAuditoria.CREATE, Map.of(),
                    emitido.snapshot(), idUsuarioEmissao));

            LocalDate vencimento = data.plusDays(30);
            String descricao = "Faturamento " + emitido.getNumeroFaturamento() + " viagem " + viagem.codigo();
            LancamentoFinanceiro receber = lancamentos.saveAndFlush(LancamentoFinanceiro.receber(descricao,
                    emitido.getValorTotal(), vencimento, emitido.getId(), relogio.instant()));
            if (idUsuarioEmissao != null) {
                auditor.registrar(new RegistroAuditoria("lancamento_financeiro", receber.getId(), OperacaoAuditoria.CREATE,
                        Map.of(), receber.snapshot(), idUsuarioEmissao));
            }
            gerados.add(visao(emitido));
        }
        return new ResultadoFaturamento(gerados, sem);
    }

    private String gerarNumero() {
        String prefixo = "FAT-" + DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT)
                .format(LocalDate.now(relogio.withZone(ZoneOffset.UTC))) + "-";
        String numero;
        do {
            numero = prefixo + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        } while (faturamentos.existsByNumeroFaturamento(numero));
        return numero;
    }

    private FaturamentoView visao(Faturamento f) {
        ViagemFinanceira viagem = viagens.porId(f.getIdViagem()).orElse(null);
        UUID viagemPublicId = viagem == null ? null : viagem.publicId();
        String codigo = viagem == null ? null : viagem.codigo();
        return new FaturamentoView(f.getPublicId(), f.getNumeroFaturamento(), f.getStatus(), viagemPublicId, codigo,
                f.getIdCliente(), f.getValorFrete(), f.getValorMultaSla(), f.getValorTotal(), f.getDataEmissao(),
                f.getItens().stream()
                        .map(i -> new ItemFaturamentoView(i.getIdPedido(), i.getDescricao(), i.getValorFrete()))
                        .toList());
    }
}