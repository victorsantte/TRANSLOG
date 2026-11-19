package com.translog.financeiro.application;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.translog.comum.application.ArmazenamentoArquivos;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.application.FinanceiroViews.DocumentoFiscalView;
import com.translog.financeiro.domain.DocumentoFiscal;
import com.translog.financeiro.domain.DocumentoFiscal.DadosDocumento;
import com.translog.financeiro.domain.RetornoFiscal;
import com.translog.financeiro.domain.RetornoFiscal.DocumentoRegistrado;
import com.translog.financeiro.domain.RetornoFiscal.PedidoDaViagem;
import com.translog.financeiro.domain.StatusDocumentoFiscal;
import com.translog.financeiro.domain.TipoDocumentoFiscal;
import com.translog.financeiro.domain.VinculoComFatura;
import com.translog.financeiro.domain.VinculoComFatura.FaturaDaViagem;
import com.translog.financeiro.infrastructure.DocumentoFiscalRepository;
import com.translog.financeiro.infrastructure.EspelhoFiscalRepository;
import com.translog.financeiro.infrastructure.FaturamentoRepository;
import com.translog.iam.application.UsuarioAtual;
import com.translog.viagens.application.DocumentosFiscaisDaViagem;
import com.translog.viagens.application.ViagensParaFinanceiro;
import com.translog.viagens.application.ViagensParaFinanceiro.ViagemFinanceira;
import com.translog.wms.application.PedidosParaFinanceiro;
import com.translog.wms.application.PedidosParaFinanceiro.PedidoFinanceiro;

/** Registro manual de NF-e, CT-e e MDF-e (RF-23) e pendências para iniciar a viagem. */
@Service
@Transactional
public class DocumentoFiscalService implements DocumentosFiscaisDaViagem {

    public record RegistrarDocumento(TipoDocumentoFiscal tipo, String serie, Integer numero, String chaveAcesso,
            String protocolo, Instant dataEmissao, Instant dataAutorizacao, BigDecimal valorTotal, UUID viagemId,
            UUID pedidoId, UUID documentoPaiId) {
    }

    private final DocumentoFiscalRepository documentos;
    private final FaturamentoRepository faturamentos;
    private final EspelhoFiscalRepository espelhos;
    private final PedidosParaFinanceiro pedidos;
    private final ViagensParaFinanceiro viagens;
    private final EspelhoFiscalService espelhosFiscais;
    private final ArmazenamentoArquivos arquivos;
    private final UsuarioAtual usuarioAtual;
    private final Auditor auditor;

    public DocumentoFiscalService(DocumentoFiscalRepository documentos, FaturamentoRepository faturamentos,
            EspelhoFiscalRepository espelhos, PedidosParaFinanceiro pedidos, ViagensParaFinanceiro viagens,
            EspelhoFiscalService espelhosFiscais, ArmazenamentoArquivos arquivos, UsuarioAtual usuarioAtual,
            Auditor auditor) {
        this.documentos = documentos;
        this.faturamentos = faturamentos;
        this.espelhos = espelhos;
        this.pedidos = pedidos;
        this.viagens = viagens;
        this.espelhosFiscais = espelhosFiscais;
        this.arquivos = arquivos;
        this.usuarioAtual = usuarioAtual;
        this.auditor = auditor;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> pendenciasParaIniciar(Long idViagem) {
        List<DocumentoRegistrado> docs = documentos.findByIdViagemOrderByIdAsc(idViagem).stream()
                .map(d -> new DocumentoRegistrado(d.getTipo(), d.getIdPedido(), d.valido())).toList();
        List<PedidoDaViagem> pedidosViagem = viagens.porId(idViagem).map(v -> pedidos.porIds(v.idsPedidos()).stream()
                .map(p -> new PedidoDaViagem(p.id(), p.numero())).toList()).orElse(List.of());
        return RetornoFiscal.pendenciasParaIniciar(docs, pedidosViagem);
    }

    public DocumentoFiscalView registrar(RegistrarDocumento pedido, MultipartFile xml) {
        if (documentos.existsByChaveAcesso(pedido.chaveAcesso().trim())) {
            throw new ConflitoException("Chave de acesso já cadastrada");
        }
        ViagemFinanceira viagem = viagens.porPublicId(pedido.viagemId())
                .orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
        Long idPedido = pedido.pedidoId() == null ? null
                : pedidos.porPublicId(pedido.pedidoId()).orElseThrow(() -> new NaoEncontradoException(
                        "Pedido não encontrado")).id();
        Long idArquivoXml = armazenarXmlSeNecessario(pedido.tipo(), xml);
        Long idEspelho = espelhos.findFirstByIdViagemOrderByVersaoDesc(viagem.id()).filter(e -> e.vigente())
                .map(com.translog.financeiro.domain.EspelhoFiscal::getId).orElse(null);
        DadosDocumento dados = new DadosDocumento(pedido.tipo(), pedido.serie(), pedido.numero(),
                pedido.chaveAcesso(), pedido.protocolo(), pedido.dataEmissao(), pedido.dataAutorizacao(),
                pedido.valorTotal(), viagem.id(), idPedido, idArquivoXml);
        DocumentoFiscal salvo = documentos.saveAndFlush(new DocumentoFiscal(dados, idEspelho));
        vincularPaiSeInformado(pedido, salvo);
        aplicarFatura(salvo, faturasDa(viagem.id()));
        documentos.flush();
        Long idUsuario = usuarioAtual.exigir().id();
        auditor.registrar(new RegistroAuditoria("documento_fiscal", salvo.getId(), OperacaoAuditoria.CREATE, java.util.Map.of(),
                salvo.snapshot(), idUsuario));
        espelhosFiscais.atualizarRetornoDaViagem(viagem.id());
        return visao(salvo, viagem.publicId(), pedido.pedidoId());
    }

    @Transactional(readOnly = true)
    public List<DocumentoFiscalView> listarDaViagem(UUID viagemId) {
        ViagemFinanceira viagem = viagens.porPublicId(viagemId)
                .orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
        return documentos.findByIdViagemOrderByIdAsc(viagem.id()).stream()
                .map(d -> visao(d, viagem.publicId(), idPublicoPedido(d.getIdPedido()))).toList();
    }

    public DocumentoFiscalView cancelar(UUID publicId) {
        DocumentoFiscal doc = documentos.findByPublicId(publicId)
                .orElseThrow(() -> new NaoEncontradoException("Documento fiscal não encontrado"));
        var antes = doc.snapshot();
        doc.cancelar();
        documentos.flush();
        Long idUsuario = usuarioAtual.exigir().id();
        auditor.registrar(new RegistroAuditoria("documento_fiscal", doc.getId(), OperacaoAuditoria.UPDATE, antes,
                doc.snapshot(), idUsuario));
        if (doc.getIdViagem() != null) {
            espelhosFiscais.atualizarRetornoDaViagem(doc.getIdViagem());
        }
        ViagemFinanceira viagem = doc.getIdViagem() == null ? null
                : viagens.porId(doc.getIdViagem()).orElse(null);
        return visao(doc, viagem == null ? null : viagem.publicId(), idPublicoPedido(doc.getIdPedido()));
    }

    /** Liga documentos ainda sem fatura aos faturamentos da viagem (premissa: a fatura nasce na conclusão). */
    void vincularFaturasDaViagem(Long idViagem) {
        List<FaturaDaViagem> faturas = faturasDa(idViagem);
        for (DocumentoFiscal doc : documentos.findByIdViagemOrderByIdAsc(idViagem)) {
            aplicarFatura(doc, faturas);
        }
        documentos.flush();
    }

    void encerrarMdfeDaViagem(Long idViagem) {
        Long idUsuario = viagens.porId(idViagem).map(ViagemFinanceira::idUsuarioCriacao).orElse(null);
        documentos.findByIdViagemOrderByIdAsc(idViagem).stream()
                .filter(d -> d.getTipo() == TipoDocumentoFiscal.MDFE).filter(DocumentoFiscal::encerrar)
                .forEach(d -> {
                    documentos.flush();
                    if (idUsuario != null) {
                        auditor.registrar(new RegistroAuditoria("documento_fiscal", d.getId(), OperacaoAuditoria.UPDATE,
                                java.util.Map.of("status", StatusDocumentoFiscal.AUTORIZADO.name()), d.snapshot(),
                                idUsuario));
                    }
                });
    }

    private List<FaturaDaViagem> faturasDa(Long idViagem) {
        return faturamentos.findByIdViagemOrderByIdAsc(idViagem).stream()
                .map(f -> new FaturaDaViagem(f.getId(), f.getIdCliente())).toList();
    }

    private void aplicarFatura(DocumentoFiscal doc, List<FaturaDaViagem> faturas) {
        if (doc.getIdFaturamento() != null) {
            return;
        }
        Long cliente = null;
        if (doc.getIdPedido() != null) {
            cliente = pedidos.porIds(List.of(doc.getIdPedido())).stream().findFirst()
                    .map(PedidoFinanceiro::idCliente).orElse(null);
        }
        Long idFatura = VinculoComFatura.escolher(doc.getIdPedido(), cliente, faturas);
        if (idFatura != null) {
            doc.vincularFaturamento(idFatura);
        }
    }

    private void vincularPaiSeInformado(RegistrarDocumento pedido, DocumentoFiscal filho) {
        if (pedido.documentoPaiId() == null) {
            return;
        }
        DocumentoFiscal pai = documentos.findByPublicId(pedido.documentoPaiId())
                .orElseThrow(() -> new NaoEncontradoException("Documento pai não encontrado"));
        pai.vincularFilho(filho);
        documentos.flush();
    }

    private Long armazenarXmlSeNecessario(TipoDocumentoFiscal tipo, MultipartFile xml) {
        if (!tipo.exigeXml()) {
            return null;
        }
        if (xml == null || xml.isEmpty()) {
            throw new RegraDeNegocioException("O XML é obrigatório para " + tipo.rotulo());
        }
        try (InputStream conteudo = xml.getInputStream()) {
            Arquivo arquivo = arquivos.armazenar(conteudo, xml.getOriginalFilename(),
                    xml.getContentType() == null ? "application/xml" : xml.getContentType(),
                    usuarioAtual.exigir().id());
            return arquivo.getId();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private UUID idPublicoPedido(Long idPedido) {
        if (idPedido == null) {
            return null;
        }
        return pedidos.porIds(List.of(idPedido)).stream().findFirst().map(PedidoFinanceiro::publicId).orElse(null);
    }

    private DocumentoFiscalView visao(DocumentoFiscal d, UUID viagemPublicId, UUID pedidoPublicId) {
        List<UUID> vinculados = d.getFilhos().stream().map(DocumentoFiscal::getPublicId).toList();
        return new DocumentoFiscalView(d.getPublicId(), d.getTipo(), d.getModelo(), d.getSerie(), d.getNumero(),
                d.getChaveAcesso(), d.getStatus(), d.getProtocoloAutorizacao(), d.getDataEmissao(),
                d.getDataAutorizacao(), d.getValorTotal(), viagemPublicId, pedidoPublicId, d.getIdArquivoXml() != null,
                vinculados);
    }
}