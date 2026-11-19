package com.translog.wms.application;

import java.io.InputStream;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Collection;
import java.util.HashSet;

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
import com.translog.wms.application.WmsViews.AvariaView;
import com.translog.wms.domain.Avaria;
import com.translog.wms.domain.LoteCarga;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.infrastructure.AvariaRepository;
import com.translog.wms.infrastructure.LoteRepository;
import com.translog.wms.infrastructure.PedidoRepository;

/** Registro e tratamento de avarias (RF-08, RN-08), com evidência enviada por upload. */
@Service
@Transactional
public class AvariaService implements AvariasDosPedidos {

    static final Set<String> TIPOS_DE_EVIDENCIA = Set.of("image/jpeg", "image/png", "application/pdf");

    /** Arquivo de evidência enviado pelo usuário. */
    public record Evidencia(InputStream conteudo, String nomeOriginal, String tipoMime) {
    }

    /** Evidência já gravada, pronta para download. */
    public record EvidenciaArmazenada(InputStream conteudo, String nomeOriginal, String tipoMime) {
    }

    private final AvariaRepository avarias;
    private final PedidoRepository pedidos;
    private final LoteRepository lotes;
    private final ArmazenamentoArquivos arquivos;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final Clock relogio;

    public AvariaService(AvariaRepository avarias, PedidoRepository pedidos, LoteRepository lotes,
            ArmazenamentoArquivos arquivos, Auditor auditor, UsuarioAtual usuarioAtual, Clock relogio) {
        this.avarias = avarias;
        this.pedidos = pedidos;
        this.lotes = lotes;
        this.arquivos = arquivos;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public List<AvariaView> listarDoPedido(UUID idPedido) {
        return avarias.findByPedidoIdOrderByIdAsc(buscarPedido(idPedido).getId()).stream().map(AvariaView::de)
                .toList();
    }

    /** A avaria nasce PENDENTE e fica vinculada ao pedido; a evidência (foto ou PDF) é opcional. */
    public AvariaView registrar(UUID idPedido, Long idLote, String descricao, Evidencia evidencia) {
        PedidoTransporte pedido = buscarPedido(idPedido);
        LoteCarga lote = lotes.findById(idLote).orElseThrow(() -> new NaoEncontradoException("Lote não encontrado"));
        Avaria.exigirLoteDoPedido(lote, pedido);
        Long idUsuario = usuarioAtual.exigir().id();
        Arquivo arquivo = evidencia == null ? null : guardar(evidencia, idUsuario);
        Avaria avaria = avarias.saveAndFlush(new Avaria(descricao, arquivo, lote, idUsuario, relogio.instant()));
        auditar(avaria, OperacaoAuditoria.CREATE, Map.of());
        return AvariaView.de(avaria);
    }

    public AvariaView justificar(Long id, String justificativa) {
        return tratar(id, avaria -> avaria.justificar(justificativa, relogio.instant()));
    }

    public AvariaView encerrar(Long id, String justificativa) {
        return tratar(id, avaria -> avaria.encerrar(justificativa, relogio.instant()));
    }

    @Transactional(readOnly = true)
    public EvidenciaArmazenada evidencia(Long id) {
        Arquivo arquivo = buscar(id).getEvidencia();
        if (arquivo == null) {
            throw new NaoEncontradoException("A avaria não tem evidência");
        }
        return new EvidenciaArmazenada(arquivos.abrir(arquivo.getPublicId()), arquivo.getNomeOriginal(),
                arquivo.getTipoMime());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> pedidosComAvariaPendente(Collection<Long> idsPedidos) {
        return new HashSet<>(avarias.pedidosComAvariaPendente(idsPedidos));
    }

    private AvariaView tratar(Long id, java.util.function.Consumer<Avaria> tratamento) {
        Avaria avaria = buscar(id);
        var antes = avaria.snapshot();
        tratamento.accept(avaria);
        avarias.flush();
        auditar(avaria, OperacaoAuditoria.UPDATE, antes);
        return AvariaView.de(avaria);
    }

    private Arquivo guardar(Evidencia evidencia, Long idUsuario) {
        if (evidencia.tipoMime() == null || !TIPOS_DE_EVIDENCIA.contains(evidencia.tipoMime())) {
            throw new RegraDeNegocioException("Evidência deve ser imagem JPEG, PNG ou PDF");
        }
        return arquivos.armazenar(evidencia.conteudo(), evidencia.nomeOriginal(), evidencia.tipoMime(), idUsuario);
    }

    private PedidoTransporte buscarPedido(UUID id) {
        return pedidos.findByPublicId(id).orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
    }

    private Avaria buscar(Long id) {
        return avarias.findById(id).orElseThrow(() -> new NaoEncontradoException("Avaria não encontrada"));
    }

    private void auditar(Avaria avaria, OperacaoAuditoria operacao, Map<String, Object> antes) {
        auditor.registrar(new RegistroAuditoria("avaria", avaria.getId(), operacao, antes, avaria.snapshot(), null));
    }
}
