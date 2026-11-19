package com.translog.viagens.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.AcessoNegadoException;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.frota.application.VeiculoAptoParaViagem;
import com.translog.frota.application.VeiculoDaViagem;
import com.translog.iam.application.UsuarioAtual;
import com.translog.iam.domain.Perfis;
import com.translog.motoristas.application.MotoristaAptoParaViagem;
import com.translog.motoristas.application.MotoristaDaViagem;
import com.translog.viagens.application.ViagemViews.MotoristaRef;
import com.translog.viagens.application.ViagemViews.ParadaView;
import com.translog.viagens.application.ViagemViews.PedidoDaViagem;
import com.translog.viagens.application.ViagemViews.VeiculoRef;
import com.translog.viagens.application.ViagemViews.ViagemResumo;
import com.translog.viagens.application.ViagemViews.ViagemView;
import com.translog.viagens.domain.CapacidadeDoVeiculo;
import com.translog.viagens.domain.CargaDoPedido;
import com.translog.viagens.domain.FechamentoDeViagem;
import com.translog.viagens.domain.FechamentoDeViagem.CargaParaFechamento;
import com.translog.viagens.domain.ParadaViagem;
import com.translog.viagens.domain.RegrasDeInicio;
import com.translog.viagens.domain.ResultadoFinal;
import com.translog.viagens.domain.StatusViagem;
import com.translog.viagens.domain.Viagem;
import com.translog.viagens.domain.Viagem.DadosViagem;
import com.translog.viagens.infrastructure.ViagemRepository;
import com.translog.wms.application.CentrosParaViagem;
import com.translog.wms.application.AvariasDosPedidos;
import com.translog.wms.application.PedidosParaViagem;
import com.translog.wms.application.PedidosParaViagem.PedidoParaViagem;

/** Casos de uso de viagens (RF-09 a RF-11). As regras vivem no domínio; aqui só se orquestram os contextos. */
@Service
@Transactional
public class ViagemService {

    private static final String ENTIDADE = "viagem";
    private static final List<StatusViagem> ATIVAS = List.of(StatusViagem.PLANEJADA, StatusViagem.EM_ROTA);

    public record CriarViagem(List<UUID> pedidos, UUID veiculoId, UUID motoristaId, Long idCd,
            java.time.Instant dataSaidaPrevista) {
    }

    public record FiltroViagens(Long idCliente, LocalDate de, LocalDate ate, StatusViagem status,
            UUID motoristaId) {
    }

    private final ViagemRepository viagens;
    private final PedidosParaViagem pedidos;
    private final CentrosParaViagem centros;
    private final AvariasDosPedidos avarias;
    private final VeiculoAptoParaViagem veiculosAptos;
    private final VeiculoDaViagem veiculos;
    private final MotoristaAptoParaViagem motoristasAptos;
    private final MotoristaDaViagem motoristas;
    private final DocumentosFiscaisDaViagem fiscais;
    private final OcorrenciasDaViagem ocorrencias;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;
    private final boolean exigirFiscaisAntesDeIniciar;

    public ViagemService(ViagemRepository viagens, PedidosParaViagem pedidos, CentrosParaViagem centros,
            AvariasDosPedidos avarias, VeiculoAptoParaViagem veiculosAptos, VeiculoDaViagem veiculos,
            MotoristaAptoParaViagem motoristasAptos, MotoristaDaViagem motoristas,
            DocumentosFiscaisDaViagem fiscais, OcorrenciasDaViagem ocorrencias, Auditor auditor,
            UsuarioAtual usuarioAtual, ApplicationEventPublisher eventos, Clock relogio,
            @Value("${translog.fiscal.exigir-antes-de-iniciar:true}") boolean exigirFiscaisAntesDeIniciar) {
        this.viagens = viagens;
        this.pedidos = pedidos;
        this.centros = centros;
        this.avarias = avarias;
        this.veiculosAptos = veiculosAptos;
        this.veiculos = veiculos;
        this.motoristasAptos = motoristasAptos;
        this.motoristas = motoristas;
        this.fiscais = fiscais;
        this.ocorrencias = ocorrencias;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.eventos = eventos;
        this.relogio = relogio;
        this.exigirFiscaisAntesDeIniciar = exigirFiscaisAntesDeIniciar;
    }

    @Transactional(readOnly = true)
    public Page<ViagemResumo> listar(FiltroViagens filtro, Pageable pageable) {
        Specification<Viagem> spec = (raiz, q, cb) -> cb.conjunction();
        Optional<Long> proprias = motoristaRestrito();
        if (proprias.isPresent()) {
            spec = spec.and(igual("idMotorista", proprias.get()));
        } else if (filtro.motoristaId() != null) {
            spec = spec.and(igual("idMotorista", motoristasAptos.idPorPublicId(filtro.motoristaId())));
        }
        if (filtro.status() != null) {
            spec = spec.and(igual("status", filtro.status()));
        }
        if (filtro.de() != null) {
            var inicio = filtro.de().atStartOfDay().toInstant(ZoneOffset.UTC);
            spec = spec.and((raiz, q, cb) -> cb.greaterThanOrEqualTo(raiz.get("dataSaidaPrevista"), inicio));
        }
        if (filtro.ate() != null) {
            var fim = filtro.ate().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            spec = spec.and((raiz, q, cb) -> cb.lessThan(raiz.get("dataSaidaPrevista"), fim));
        }
        if (filtro.idCliente() != null) {
            Set<Long> pedidosDoCliente = pedidos.idsDoCliente(filtro.idCliente());
            List<Long> idsViagens = pedidosDoCliente.isEmpty() ? List.of()
                    : viagens.idsDeViagensComPedidos(pedidosDoCliente);
            if (idsViagens.isEmpty()) {
                return Page.empty(pageable);
            }
            spec = spec.and((raiz, q, cb) -> raiz.get("id").in(idsViagens));
        }
        return viagens.findAll(spec, pageable).map(this::resumir);
    }

    @Transactional(readOnly = true)
    public ViagemView obter(UUID id) {
        return visao(buscar(id));
    }

    /** RF-09: consolida os pedidos, valida RN-04, RN-06, RN-07, RN-10 e RN-12 e gera o roteiro (RF-10). */
    public ViagemView criar(CriarViagem pedido) {
        if (pedido.pedidos().size() != new HashSet<>(pedido.pedidos()).size()) {
            throw new RegraDeNegocioException("A lista de pedidos tem itens repetidos");
        }
        Long idVeiculo = veiculosAptos.idPorPublicId(pedido.veiculoId());
        Long idMotorista = motoristasAptos.idPorPublicId(pedido.motoristaId());
        centros.exigirAtivo(pedido.idCd());
        if (viagens.existsByIdVeiculoAndStatusIn(idVeiculo, ATIVAS)) {
            throw new ConflitoException("O veículo já está em outra viagem ativa");
        }
        if (viagens.existsByIdMotoristaAndStatusIn(idMotorista, ATIVAS)) {
            throw new ConflitoException("O motorista já está em outra viagem ativa");
        }
        RegrasDeInicio.exigirAmbosAptos(veiculosAptos.avaliar(idVeiculo), motoristasAptos.avaliar(idMotorista));

        List<CargaDoPedido> cargas = pedidos.consolidar(pedido.pedidos()).stream().map(ViagemService::carga)
                .toList();
        Viagem viagem = Viagem.planejar(gerarCodigo(),
                new DadosViagem(idVeiculo, idMotorista, pedido.idCd(), usuarioAtual.exigir().id(),
                        pedido.dataSaidaPrevista()),
                cargas, centros.localizacaoDoCd(pedido.idCd()), capacidade(idVeiculo), relogio.instant());
        viagens.saveAndFlush(viagem);
        auditar(viagem, OperacaoAuditoria.CREATE, Map.of());
        return visao(viagem);
    }

    /** RF-10 / D8: o usuário define a ordem das paradas pendentes; a sugestão do sistema fica preservada. */
    public ViagemView reordenar(UUID id, List<Long> idsParadas) {
        Viagem viagem = buscar(id);
        var antes = viagem.snapshot();
        viagem.reordenar(idsParadas, cargasDe(viagem.idsPedidosAtivos()),
                centros.localizacaoDoCd(viagem.getIdCdOrigem()));
        viagens.flush();
        auditar(viagem, OperacaoAuditoria.UPDATE, antes);
        return visao(viagem);
    }

    /** RN-07 e RN-14: revalida veículo, motorista e documentos fiscais antes de pôr tudo em rota. */
    public ViagemView iniciar(UUID id) {
        Viagem viagem = buscar(id);
        var antes = viagem.snapshot();
        viagem.iniciar(relogio.instant());
        RegrasDeInicio.exigirAmbosAptos(veiculosAptos.avaliar(viagem.getIdVeiculo()),
                motoristasAptos.avaliar(viagem.getIdMotorista()));
        if (exigirFiscaisAntesDeIniciar) {
            RegrasDeInicio.exigirDocumentosFiscais(fiscais.pendenciasParaIniciar(viagem.getId()));
        }
        veiculos.iniciarViagem(viagem.getIdVeiculo());
        pedidos.iniciarRota(viagem.idsPedidosAtivos());
        viagens.flush();
        auditar(viagem, OperacaoAuditoria.UPDATE, antes);
        return visao(viagem);
    }

    /** RN-05 e RN-08: todas as cargas com ocorrência final e nenhuma avaria pendente. */
    public ViagemView finalizar(UUID id) {
        Viagem viagem = buscar(id);
        var antes = viagem.snapshot();
        var agora = relogio.instant();
        viagem.concluir(agora);

        Set<Long> ativos = viagem.idsPedidosAtivos();
        Map<Long, ResultadoFinal> finais = ocorrencias.finaisPorPedido(viagem.getId());
        Set<Long> comAvaria = avarias.pedidosComAvariaPendente(ativos);
        List<CargaParaFechamento> fechamento = new ArrayList<>();
        for (PedidoParaViagem p : pedidos.porIds(ativos)) {
            fechamento.add(new CargaParaFechamento(p.id(), p.numero(), finais.get(p.id()),
                    comAvaria.contains(p.id())));
        }
        FechamentoDeViagem.exigirFechavel(fechamento);

        veiculos.concluirViagem(viagem.getIdVeiculo(), viagem.kmPrevistoArredondado());
        viagens.flush();
        auditar(viagem, OperacaoAuditoria.UPDATE, antes);
        eventos.publishEvent(new ViagemConcluida(viagem.getId(), viagem.getIdVeiculo(), viagem.getIdMotorista(),
                ativos, agora));
        return visao(viagem);
    }

    /** Cancela a viagem PLANEJADA: pedidos voltam à fila de consolidação; veículo e motorista ficam livres. */
    public ViagemView cancelar(UUID id) {
        Viagem viagem = buscar(id);
        var antes = viagem.snapshot();
        Set<Long> ativos = viagem.idsPedidosAtivos();
        viagem.cancelar();
        pedidos.liberarConsolidacao(ativos);
        viagens.flush();
        auditar(viagem, OperacaoAuditoria.UPDATE, antes);
        eventos.publishEvent(new ViagemCancelada(viagem.getId()));
        return visao(viagem);
    }

    /** RN-09: pedido cancelado sai da viagem PLANEJADA e a capacidade utilizada é recalculada. */
    public void aoCancelarPedido(Long idPedido) {
        viagens.findDoPedido(idPedido).ifPresent(viagem -> {
            var antes = viagem.snapshot();
            viagem.removerPedido(idPedido);
            recalcular(viagem);
            viagens.flush();
            auditar(viagem, OperacaoAuditoria.UPDATE, antes);
        });
    }

    /** Pedido consolidado editado: peso, volume ou endereços mudaram; RN-04 e RN-06 valem de novo (422 se falhar). */
    public void aoAlterarPedido(Long idPedido) {
        viagens.findDoPedido(idPedido).ifPresent(viagem -> {
            var antes = viagem.snapshot();
            recalcular(viagem);
            viagens.flush();
            auditar(viagem, OperacaoAuditoria.UPDATE, antes);
        });
    }

    private void recalcular(Viagem viagem) {
        viagem.recalcular(cargasDe(viagem.idsPedidosAtivos()), centros.localizacaoDoCd(viagem.getIdCdOrigem()),
                capacidade(viagem.getIdVeiculo()));
    }

    private List<CargaDoPedido> cargasDe(Collection<Long> ids) {
        return pedidos.porIds(ids).stream().map(ViagemService::carga).toList();
    }

    private static CargaDoPedido carga(PedidoParaViagem p) {
        return new CargaDoPedido(p.id(), p.numero(), p.idCd(), p.tipoCarga(), p.pesoKg(), p.volumeM3(), p.origem(),
                p.destino());
    }

    private CapacidadeDoVeiculo capacidade(Long idVeiculo) {
        var capacidade = veiculos.capacidade(idVeiculo);
        return new CapacidadeDoVeiculo(capacidade.kg(), capacidade.m3());
    }

    private Viagem buscar(UUID id) {
        Viagem viagem = viagens.findByPublicId(id)
                .orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
        motoristaRestrito().ifPresent(proprio -> {
            if (!proprio.equals(viagem.getIdMotorista())) {
                throw new AcessoNegadoException("O motorista só acessa as próprias viagens");
            }
        });
        return viagem;
    }

    /** O perfil Motorista vê apenas as próprias viagens (sem vínculo com motorista, não vê nenhuma). */
    private Optional<Long> motoristaRestrito() {
        var usuario = usuarioAtual.exigir();
        if (!Perfis.MOTORISTA.equals(usuario.perfil())) {
            return Optional.empty();
        }
        return Optional.of(motoristas.idPorUsuario(usuario.id()).orElse(-1L));
    }

    private String gerarCodigo() {
        String codigo;
        do {
            String data = LocalDate.now(relogio.withZone(ZoneOffset.UTC)).toString().replace("-", "");
            String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            codigo = "VG-" + data + "-" + sufixo;
        } while (viagens.existsByCodigoViagem(codigo));
        return codigo;
    }

    private static <T> Specification<Viagem> igual(String campo, T valor) {
        return (raiz, q, cb) -> cb.equal(raiz.get(campo), valor);
    }

    private ViagemResumo resumir(Viagem v) {
        return new ViagemResumo(v.getPublicId(), v.getCodigoViagem(), v.getStatus(), veiculo(v), motorista(v),
                v.idsPedidosAtivos().size(), v.getCapacidadeUtilizadaPct(), v.getDistanciaPrevistaKm(),
                v.getDataSaidaPrevista(), v.getDataInicioReal(), v.getDataFimReal());
    }

    private ViagemView visao(Viagem v) {
        List<ParadaView> paradas = v.paradasEmOrdem().stream().map(ViagemService::parada).toList();
        Map<Long, Long> paradaPorPedido = new java.util.HashMap<>();
        v.getVinculos().stream().filter(x -> x.isAtivo() && x.getParadaEntrega() != null)
                .forEach(x -> paradaPorPedido.put(x.getIdPedido(), x.getParadaEntrega().getId()));
        List<PedidoDaViagem> itens = pedidos.porIds(v.idsPedidosAtivos()).stream()
                .sorted(Comparator.comparing(PedidoParaViagem::id))
                .map(p -> new PedidoDaViagem(p.publicId(), p.numero(), p.status(), p.tipoCarga(), p.pesoKg(),
                        p.volumeM3(), p.idCliente(), paradaPorPedido.get(p.id())))
                .toList();
        return new ViagemView(v.getPublicId(), v.getCodigoViagem(), v.getStatus(), veiculo(v), motorista(v),
                v.getIdCdOrigem(), v.getDistanciaPrevistaKm(), v.getPesoTotalKg(), v.getVolumeTotalM3(),
                v.getCapacidadeUtilizadaPct(), v.getDataSaidaPrevista(), v.getDataInicioReal(), v.getDataFimReal(),
                v.getDataCriacao(), paradas, itens, v.getVersion());
    }

    private static ParadaView parada(ParadaViagem p) {
        return new ParadaView(p.getId(), p.getSequencia(), p.getSequenciaSugerida(), p.getTipo(), p.getStatus(),
                p.getDataChegadaPrevista(), p.getDataChegadaReal(), p.getIdEndereco());
    }

    private VeiculoRef veiculo(Viagem v) {
        var r = veiculos.resumo(v.getIdVeiculo());
        return new VeiculoRef(r.publicId(), r.placa());
    }

    private MotoristaRef motorista(Viagem v) {
        var r = motoristas.resumo(v.getIdMotorista());
        return new MotoristaRef(r.publicId(), r.nome());
    }

    private void auditar(Viagem viagem, OperacaoAuditoria operacao, Map<String, Object> antes) {
        auditor.registrar(new RegistroAuditoria(ENTIDADE, viagem.getId(), operacao, antes, viagem.snapshot(), null));
    }
}
