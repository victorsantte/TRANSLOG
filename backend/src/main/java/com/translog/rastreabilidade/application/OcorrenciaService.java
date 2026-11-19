package com.translog.rastreabilidade.application;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.ArmazenamentoArquivos;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.application.UsuarioAtual;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ComprovanteView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.OcorrenciaView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoOcorrencia;
import com.translog.rastreabilidade.domain.ComprovanteEntrega;
import com.translog.rastreabilidade.domain.Ocorrencia;
import com.translog.rastreabilidade.domain.RegrasDeOcorrencia;
import com.translog.rastreabilidade.domain.RegrasDeOcorrencia.Coordenadas;
import com.translog.rastreabilidade.domain.TipoComprovante;
import com.translog.rastreabilidade.domain.TipoOcorrencia;
import com.translog.rastreabilidade.infrastructure.ComprovanteRepository;
import com.translog.rastreabilidade.infrastructure.OcorrenciaRepository;
import com.translog.viagens.application.ViagensParaRastreabilidade;
import com.translog.viagens.application.ViagensParaRastreabilidade.ViagemRef;
import com.translog.wms.application.PedidosParaRastreabilidade;
import com.translog.wms.application.PedidosParaRastreabilidade.PedidoRastreavel;

/**
 * Ocorrências de entrega (RF-19). O registro é idempotente por pedido, viagem e tipo: repetir devolve a ocorrência
 * já registrada, sem repetir o efeito sobre o pedido, o SLA ou o evento de desfecho.
 */
@Service
@Transactional
public class OcorrenciaService {

    private static final Set<String> TIPOS_DE_COMPROVANTE = Set.of("image/jpeg", "image/png", "application/pdf");

    /** Arquivo enviado pelo usuário. */
    public record ArquivoEnviado(InputStream conteudo, String nomeOriginal, String tipoMime) {
    }

    /** Comprovante a anexar: tipo, dados de quem recebeu e o arquivo (JPEG, PNG ou PDF). */
    public record NovoComprovante(TipoComprovante tipo, String nomeRecebedor, String documentoRecebedor,
            ArquivoEnviado arquivo) {
    }

    /** Comprovante já gravado, pronto para download. */
    public record ComprovanteArmazenado(InputStream conteudo, String nomeOriginal, String tipoMime) {
    }

    private final OcorrenciaRepository ocorrencias;
    private final ComprovanteRepository comprovantes;
    private final PedidosParaRastreabilidade pedidos;
    private final ViagensParaRastreabilidade viagens;
    private final AcessoDoMotorista acesso;
    private final SlaService sla;
    private final ArmazenamentoArquivos arquivos;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public OcorrenciaService(OcorrenciaRepository ocorrencias, ComprovanteRepository comprovantes,
            PedidosParaRastreabilidade pedidos, ViagensParaRastreabilidade viagens, AcessoDoMotorista acesso,
            SlaService sla, ArmazenamentoArquivos arquivos, Auditor auditor, UsuarioAtual usuarioAtual,
            ApplicationEventPublisher eventos, Clock relogio) {
        this.ocorrencias = ocorrencias;
        this.comprovantes = comprovantes;
        this.pedidos = pedidos;
        this.viagens = viagens;
        this.acesso = acesso;
        this.sla = sla;
        this.arquivos = arquivos;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<OcorrenciaView> listarDoPedido(UUID pedidoId) {
        PedidoRastreavel pedido = pedidos.obter(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        acesso.exigirViagemPropria(viagens.viagemDoPedido(pedido.id()));
        Map<Long, UUID> publicasDasViagens = new HashMap<>();
        return ocorrencias.findByIdPedidoOrderByIdAsc(pedido.id()).stream()
                .map(o -> OcorrenciaView.de(o, pedidoId, publicaDaViagem(publicasDasViagens, o.getIdViagem())))
                .toList();
    }

    /**
     * Registra a ocorrência do pedido na viagem em rota. O motorista só registra nas próprias viagens. O efeito
     * sobre o pedido (ENTREGUE, AVARIADO, DEVOLVIDO) e o evento de desfecho valem apenas na primeira vez.
     */
    public ResultadoOcorrencia registrar(UUID pedidoId, TipoOcorrencia tipo, String descricao, BigDecimal latitude,
            BigDecimal longitude, NovoComprovante comprovante) {
        PedidoRastreavel pedido = pedidos.bloquear(pedidoId)
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        var viagem = viagens.viagemDoPedido(pedido.id());
        acesso.exigirViagemPropria(viagem);
        ViagemRef daViagem = viagem.orElseThrow(
                () -> new RegraDeNegocioException("O pedido " + pedido.numero() + " não está em nenhuma viagem"));

        var repetida = RegrasDeOcorrencia.localizarDuplicada(ocorrencias.findByIdPedidoOrderByIdAsc(pedido.id()),
                tipo, pedido.id(), daViagem.id());
        if (repetida.isPresent()) {
            return new ResultadoOcorrencia(OcorrenciaView.de(repetida.get(), pedidoId, daViagem.publicId()), false);
        }
        RegrasDeOcorrencia.exigirEmRota(pedido.status(), pedido.numero(), daViagem.status());
        Coordenadas coordenadas = RegrasDeOcorrencia.coordenadas(latitude, longitude, pedido.destino());

        Long idUsuario = usuarioAtual.exigir().id();
        Instant agora = relogio.instant();
        Ocorrencia ocorrencia = new Ocorrencia(tipo, descricao, coordenadas.latitude(), coordenadas.longitude(),
                pedido.id(), daViagem.id(), daViagem.idMotorista(), idUsuario, agora);
        if (comprovante != null) {
            anexar(ocorrencia, comprovante, idUsuario, agora);
        }
        ocorrencias.saveAndFlush(ocorrencia);

        aplicarEfeito(tipo, pedido.id(), descricao, idUsuario);
        auditar(ocorrencia, OperacaoAuditoria.CREATE, Map.of());
        if (tipo.encerraCarga()) {
            eventos.publishEvent(new DesfechoDeCargaRegistrado(ocorrencia.getId(), pedido.id(), daViagem.id(),
                    pedido.idCliente(), tipo, agora));
        } else {
            sla.atualizarDoPedido(pedido.id());
            if (tipo == com.translog.rastreabilidade.domain.TipoOcorrencia.ATRASO) {
                eventos.publishEvent(new DesvioDeRota(ocorrencia.getId(), pedido.id(), descricao));
            }
        }
        return new ResultadoOcorrencia(OcorrenciaView.de(ocorrencia, pedidoId, daViagem.publicId()), true);
    }

    public ComprovanteView anexarComprovante(Long idOcorrencia, NovoComprovante novo) {
        Ocorrencia ocorrencia = ocorrencias.findById(idOcorrencia)
                .orElseThrow(() -> new NaoEncontradoException("Ocorrência não encontrada"));
        acesso.exigirViagemPropria(viagens.porId(ocorrencia.getIdViagem()));
        var antes = ocorrencia.snapshot();
        ComprovanteEntrega comprovante = anexar(ocorrencia, novo, usuarioAtual.exigir().id(), relogio.instant());
        ocorrencias.flush();
        auditar(ocorrencia, OperacaoAuditoria.UPDATE, antes);
        return ComprovanteView.de(comprovante);
    }

    @Transactional(readOnly = true)
    public ComprovanteArmazenado baixarComprovante(Long id) {
        ComprovanteEntrega comprovante = comprovantes.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Comprovante não encontrado"));
        acesso.exigirViagemPropria(viagens.porId(comprovante.getOcorrencia().getIdViagem()));
        Arquivo arquivo = comprovante.getArquivo();
        return new ComprovanteArmazenado(arquivos.abrir(arquivo.getPublicId()), arquivo.getNomeOriginal(),
                arquivo.getTipoMime());
    }

    private void aplicarEfeito(TipoOcorrencia tipo, Long idPedido, String descricao, Long idUsuario) {
        switch (tipo.efeito()) {
            case ENTREGAR -> pedidos.registrarEntrega(idPedido, idUsuario);
            case AVARIAR -> pedidos.registrarAvaria(idPedido, descricao, idUsuario);
            case DEVOLVER -> pedidos.registrarDevolucao(idPedido, idUsuario);
            case NENHUM -> {
            }
        }
    }

    private ComprovanteEntrega anexar(Ocorrencia ocorrencia, NovoComprovante novo, Long idUsuario, Instant agora) {
        ArquivoEnviado enviado = novo.arquivo();
        if (enviado == null || enviado.tipoMime() == null || !TIPOS_DE_COMPROVANTE.contains(enviado.tipoMime())) {
            throw new RegraDeNegocioException("Comprovante deve ser imagem JPEG, PNG ou PDF");
        }
        Arquivo arquivo = arquivos.armazenar(enviado.conteudo(), enviado.nomeOriginal(), enviado.tipoMime(),
                idUsuario);
        return ocorrencia.anexar(novo.tipo(), arquivo, novo.nomeRecebedor(), novo.documentoRecebedor(), agora);
    }

    private UUID publicaDaViagem(Map<Long, UUID> cache, Long idViagem) {
        return cache.computeIfAbsent(idViagem, id -> viagens.porId(id).map(ViagemRef::publicId).orElse(null));
    }

    private void auditar(Ocorrencia ocorrencia, OperacaoAuditoria operacao, Map<String, Object> antes) {
        auditor.registrar(new RegistroAuditoria("ocorrencia_entrega", ocorrencia.getId(), operacao, antes,
                ocorrencia.snapshot(), null));
    }
}
