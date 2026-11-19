package com.translog.financeiro.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.application.FinanceiroViews.CustoView;
import com.translog.financeiro.application.FinanceiroViews.CustosDaViagem;
import com.translog.financeiro.domain.CustoViagem;
import com.translog.financeiro.domain.EstimativaDeCustos;
import com.translog.financeiro.domain.LancamentoFinanceiro;
import com.translog.financeiro.domain.TipoCusto;
import com.translog.financeiro.infrastructure.CustoRepository;
import com.translog.financeiro.infrastructure.LancamentoRepository;
import com.translog.viagens.application.ViagensParaFinanceiro.ViagemFinanceira;

/** Custos da viagem (RF-20): estimado ao lançar, realizado depois; o realizado gera o lançamento a pagar (D2). */
@Service
@Transactional
public class CustoService {

    private static final int TAMANHO_DESCRICAO = 150;

    public record NovoCusto(TipoCusto tipo, String descricao, BigDecimal valorEstimado,
            BigDecimal consumoDieselLitros) {
    }

    public record EstimativaDiesel(BigDecimal kmPorLitro, BigDecimal precoLitro) {
    }

    public record Realizado(BigDecimal valorRealizado, LocalDate dataVencimento) {
    }

    private final CustoRepository custos;
    private final LancamentoRepository lancamentos;
    private final ViagemDoFinanceiro viagens;
    private final Auditor auditor;
    private final Clock relogio;

    public CustoService(CustoRepository custos, LancamentoRepository lancamentos, ViagemDoFinanceiro viagens,
            Auditor auditor, Clock relogio) {
        this.custos = custos;
        this.lancamentos = lancamentos;
        this.viagens = viagens;
        this.auditor = auditor;
        this.relogio = relogio;
    }

    public CustoView registrar(UUID viagemId, NovoCusto novo) {
        ViagemFinanceira viagem = viagens.obterAtiva(viagemId);
        return salvar(new CustoViagem(viagem.id(), novo.tipo(), novo.descricao(), novo.consumoDieselLitros(),
                novo.valorEstimado(), relogio.instant()));
    }

    /** Diesel estimado pela distância prevista da viagem, o consumo médio e o preço do litro. */
    public CustoView estimarDiesel(UUID viagemId, EstimativaDiesel pedido) {
        ViagemFinanceira viagem = viagens.obterAtiva(viagemId);
        var diesel = EstimativaDeCustos.diesel(viagem.distanciaPrevistaKm(), pedido.kmPorLitro(),
                pedido.precoLitro());
        return salvar(new CustoViagem(viagem.id(), TipoCusto.DIESEL, "Diesel estimado da viagem " + viagem.codigo(),
                diesel.litros(), diesel.valor(), relogio.instant()));
    }

    @Transactional(readOnly = true)
    public CustosDaViagem listar(UUID viagemId) {
        ViagemFinanceira viagem = viagens.obter(viagemId);
        List<CustoViagem> lista = custos.findByIdViagemOrderByIdAsc(viagem.id());
        BigDecimal estimado = lista.stream().map(CustoViagem::getValorEstimado).reduce(BigDecimal.ZERO,
                BigDecimal::add);
        BigDecimal realizado = lista.stream().map(CustoViagem::getValorRealizado).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CustosDaViagem(viagem.publicId(), lista.stream().map(CustoService::visao).toList(), estimado,
                realizado);
    }

    public CustoView registrarRealizado(UUID viagemId, Long idCusto, Realizado pedido) {
        ViagemFinanceira viagem = viagens.obterAtiva(viagemId);
        CustoViagem custo = custos.findByIdAndIdViagem(idCusto, viagem.id())
                .orElseThrow(() -> new NaoEncontradoException("Custo não encontrado"));
        var antes = custo.snapshot();
        custo.registrarRealizado(pedido.valorRealizado());
        custos.flush();
        auditor.registrar(new RegistroAuditoria("custo_viagem", custo.getId(), OperacaoAuditoria.UPDATE, antes,
                custo.snapshot(), null));

        LocalDate hoje = LocalDate.now(relogio.withZone(ZoneOffset.UTC));
        LocalDate vencimento = pedido.dataVencimento() == null ? hoje : pedido.dataVencimento();
        String descricao = limitar("Custo " + custo.getTipo() + " da viagem " + viagem.codigo() + ": "
                + custo.getDescricao());
        LancamentoFinanceiro pagar = lancamentos.saveAndFlush(LancamentoFinanceiro.pagar(descricao,
                custo.getValorRealizado(), vencimento, custo.getId(), relogio.instant()));
        auditor.registrar(new RegistroAuditoria("lancamento_financeiro", pagar.getId(), OperacaoAuditoria.CREATE,
                java.util.Map.of(), pagar.snapshot(), null));
        return visao(custo);
    }

    private CustoView salvar(CustoViagem custo) {
        CustoViagem salvo = custos.saveAndFlush(custo);
        auditor.registrar(new RegistroAuditoria("custo_viagem", salvo.getId(), OperacaoAuditoria.CREATE,
                java.util.Map.of(), salvo.snapshot(), null));
        return visao(salvo);
    }

    private static String limitar(String texto) {
        if (texto.isBlank()) {
            throw new RegraDeNegocioException("Descrição do lançamento vazia");
        }
        return texto.length() <= TAMANHO_DESCRICAO ? texto : texto.substring(0, TAMANHO_DESCRICAO);
    }

    private static CustoView visao(CustoViagem c) {
        return new CustoView(c.getId(), c.getTipo(), c.getDescricao(), c.getConsumoDieselLitros(),
                c.getValorEstimado(), c.getValorRealizado(), c.getDataLancamento());
    }
}
