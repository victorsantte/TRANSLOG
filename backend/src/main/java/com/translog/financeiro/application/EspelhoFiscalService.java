package com.translog.financeiro.application;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.application.ContratosParaFaturamento;
import com.translog.comercial.application.ContratosParaFaturamento.FreteCalculado;
import com.translog.comum.application.ArmazenamentoArquivos;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.application.FinanceiroViews.CiotDados;
import com.translog.financeiro.application.FinanceiroViews.ValeDados;
import com.translog.financeiro.application.FinanceiroViews.EspelhoDados;
import com.translog.financeiro.application.FinanceiroViews.EspelhoResumo;
import com.translog.financeiro.application.FinanceiroViews.EspelhoView;
import com.translog.financeiro.application.FinanceiroViews.ParteDados;
import com.translog.financeiro.application.FinanceiroViews.PedidoDados;
import com.translog.financeiro.domain.ChecklistDoEspelho;
import com.translog.financeiro.domain.ChecklistDoEspelho.DadosParaChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.ParteParaChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.PedidoParaChecklist;
import com.translog.financeiro.domain.ChecklistDoEspelho.Pendencia;
import com.translog.financeiro.domain.EspelhoFiscal;
import com.translog.financeiro.domain.PdfDoEspelho;
import com.translog.financeiro.domain.RetornoFiscal;
import com.translog.financeiro.domain.RetornoFiscal.DocumentoRegistrado;
import com.translog.financeiro.domain.RetornoFiscal.PedidoDaViagem;
import com.translog.financeiro.domain.StatusEspelho;
import com.translog.financeiro.infrastructure.CiotRepository;
import com.translog.financeiro.infrastructure.DocumentoFiscalRepository;
import com.translog.financeiro.infrastructure.EspelhoFiscalRepository;
import com.translog.financeiro.infrastructure.ValePedagioRepository;
import com.translog.iam.application.UsuarioAtual;
import com.translog.viagens.application.ViagensParaFinanceiro.ViagemFinanceira;
import com.translog.wms.application.PedidosParaFinanceiro;
import com.translog.wms.application.PedidosParaFinanceiro.ParteDoPedido;
import com.translog.wms.application.PedidosParaFinanceiro.PedidoFinanceiro;

import tools.jackson.databind.json.JsonMapper;

/** Espelho fiscal (RF-22, D10): geração para viagem PLANEJADA, versionamento e retorno fiscal. */
@Service
@Transactional
public class EspelhoFiscalService {

    private final EspelhoFiscalRepository espelhos;
    private final DocumentoFiscalRepository documentos;
    private final CiotRepository ciots;
    private final ValePedagioRepository vales;
    private final PedidosParaFinanceiro pedidos;
    private final ContratosParaFaturamento contratos;
    private final ViagemDoFinanceiro viagens;
    private final UsuarioAtual usuarioAtual;
    private final Auditor auditor;
    private final ArmazenamentoArquivos arquivos;
    private final JsonMapper json;
    private final Clock relogio;

    public EspelhoFiscalService(EspelhoFiscalRepository espelhos, DocumentoFiscalRepository documentos,
            CiotRepository ciots, ValePedagioRepository vales, PedidosParaFinanceiro pedidos,
            ContratosParaFaturamento contratos, ViagemDoFinanceiro viagens, UsuarioAtual usuarioAtual, Auditor auditor,
            ArmazenamentoArquivos arquivos, JsonMapper json, Clock relogio) {
        this.espelhos = espelhos;
        this.documentos = documentos;
        this.ciots = ciots;
        this.vales = vales;
        this.pedidos = pedidos;
        this.contratos = contratos;
        this.viagens = viagens;
        this.usuarioAtual = usuarioAtual;
        this.auditor = auditor;
        this.arquivos = arquivos;
        this.json = json;
        this.relogio = relogio;
    }

    public EspelhoView gerar(UUID viagemId) {
        ViagemFinanceira viagem = viagens.obter(viagemId);
        if (!"PLANEJADA".equals(viagem.status())) {
            throw new RegraDeNegocioException("O espelho fiscal só pode ser gerado para viagem PLANEJADA (D10)");
        }
        EspelhoDados dados = montarDados(viagem);
        if (ChecklistDoEspelho.bloqueia(dados.pendencias())) {
            throw new RegraDeNegocioException("Espelho não gerado. Pendências bloqueantes: "
                    + ChecklistDoEspelho.textoBloqueio(dados.pendencias()));
        }
        espelhos.findFirstByIdViagemOrderByVersaoDesc(viagem.id()).filter(EspelhoFiscal::vigente)
                .ifPresent(EspelhoFiscal::substituir);
        long versao = espelhos.findFirstByIdViagemOrderByVersaoDesc(viagem.id()).map(e -> e.getVersao() + 1).orElse(1L);
        String jsonDados = json.writeValueAsString(dados);
        Long idUsuario = usuarioAtual.exigir().id();
        EspelhoFiscal espelho = espelhos
                .saveAndFlush(new EspelhoFiscal(viagem.id(), versao, jsonDados, idUsuario, relogio.instant()));
        byte[] pdf = PdfDoEspelho.gerar(versao, dados.viagem(),
                dados.pendencias().stream().map(Pendencia::descricao).toList());
        Arquivo arquivo = arquivos.armazenar(new ByteArrayInputStream(pdf), "espelho-v" + versao + ".pdf",
                "application/pdf", idUsuario);
        espelho.anexarPdf(arquivo.getId());
        espelhos.flush();
        auditor.registrar(new RegistroAuditoria("espelho_fiscal", espelho.getId(), OperacaoAuditoria.CREATE, Map.of(),
                espelho.snapshot(), idUsuario));
        vincularDocumentosSemEspelho(viagem.id(), espelho.getId());
        atualizarStatusRetorno(espelho, viagem);
        return visao(espelho, dados.pendencias());
    }

    @Transactional(readOnly = true)
    public java.io.InputStream abrirPdf(UUID publicId) {
        EspelhoFiscal espelho = espelhos.findByPublicId(publicId)
                .orElseThrow(() -> new NaoEncontradoException("Espelho fiscal não encontrado"));
        if (espelho.getIdArquivoPdf() == null) {
            throw new NaoEncontradoException("PDF do espelho não encontrado");
        }
        return arquivos.abrir(espelho.getIdArquivoPdf());
    }

    @Transactional(readOnly = true)
    public EspelhoView obter(UUID publicId) {
        EspelhoFiscal espelho = espelhos.findByPublicId(publicId)
                .orElseThrow(() -> new NaoEncontradoException("Espelho fiscal não encontrado"));
        EspelhoDados dados = json.readValue(espelho.getDados(), EspelhoDados.class);
        List<Pendencia> atuais = pendenciasAtuais(viagens.porId(espelho.getIdViagem()));
        return visao(espelho, atuais.isEmpty() ? dados.pendencias() : atuais);
    }

    @Transactional(readOnly = true)
    public List<EspelhoResumo> listarDaViagem(UUID viagemId) {
        ViagemFinanceira viagem = viagens.obter(viagemId);
        return espelhos.findByIdViagemOrderByVersaoDesc(viagem.id()).stream().map(this::resumo).toList();
    }

    void cancelarVigente(Long idViagem) {
        espelhos.findFirstByIdViagemOrderByVersaoDesc(idViagem).filter(EspelhoFiscal::vigente).ifPresent(espelho -> {
            espelho.cancelar();
            espelhos.flush();
        });
    }

    void atualizarRetornoDaViagem(Long idViagem) {
        espelhos.findFirstByIdViagemOrderByVersaoDesc(idViagem).filter(EspelhoFiscal::vigente)
                .ifPresent(espelho -> atualizarStatusRetorno(espelho, viagens.porId(idViagem)));
    }

    private void atualizarStatusRetorno(EspelhoFiscal espelho, ViagemFinanceira viagem) {
        List<DocumentoRegistrado> docs = documentos.findByIdViagemOrderByIdAsc(viagem.id()).stream()
                .map(d -> new DocumentoRegistrado(d.getTipo(), d.getIdPedido(), d.valido())).toList();
        List<PedidoDaViagem> pedidosViagem = pedidos.porIds(viagem.idsPedidos()).stream()
                .map(p -> new PedidoDaViagem(p.id(), p.numero())).toList();
        StatusEspelho apurado = RetornoFiscal.apurar(docs, pedidosViagem);
        espelho.aplicarRetorno(apurado);
        espelhos.flush();
    }

    private void vincularDocumentosSemEspelho(Long idViagem, Long idEspelho) {
        documentos.findByIdViagemOrderByIdAsc(idViagem).stream().filter(d -> d.getIdEspelhoFiscal() == null)
                .forEach(d -> {
                    d.vincularEspelho(idEspelho);
                    documentos.flush();
                });
    }

    private EspelhoDados montarDados(ViagemFinanceira viagem) {
        CiotDados ciot = ciotDe(viagem.id());
        List<ValeDados> pedagios = valesDe(viagem.id());
        LocalDate hoje = LocalDate.now(relogio.withZone(ZoneOffset.UTC));
        List<PedidoParaChecklist> pedidosCheck = new ArrayList<>();
        List<PedidoDados> pedidosEspelho = new ArrayList<>();
        for (PedidoFinanceiro p : pedidos.porIds(viagem.idsPedidos())) {
            BigDecimal frete = contratos
                    .simularFrete(p.idCliente(), p.ufOrigem(), p.ufDestino(), p.pesoKg(), p.distanciaKm(),
                            p.valorMercadoria(), hoje)
                    .map(FreteCalculado::valor).orElse(null);
            List<ParteDoPedido> partes = p.partes();
            pedidosCheck.add(new PedidoParaChecklist(p.numero(),
                    partes.stream().map(pr -> new ParteParaChecklist(pr.papel(), pr.documento(), pr.nome(),
                            pr.cidade(), pr.uf(), pr.cep())).toList(),
                    p.pesoKg(), p.valorMercadoria(), frete));
            pedidosEspelho.add(new PedidoDados(p.numero(),
                    partes.stream().map(pr -> new ParteDados(pr.papel(), pr.documento(), pr.nome(), pr.cidade(),
                            pr.uf(), pr.cep())).toList(),
                    p.pesoKg(), p.valorMercadoria(), p.distanciaKm(), frete));
        }
        List<Pendencia> pendencias = ChecklistDoEspelho.avaliar(new DadosParaChecklist(ciot != null, !pedagios.isEmpty(),
                viagem.placaVeiculo(), viagem.nomeMotorista(), pedidosCheck));
        return new EspelhoDados(viagem.codigo(), viagem.placaVeiculo(), viagem.nomeMotorista(),
                viagem.distanciaPrevistaKm(), relogio.instant().toString(), ciot, pedagios, pedidosEspelho, pendencias);
    }

    private List<Pendencia> pendenciasAtuais(ViagemFinanceira viagem) {
        boolean temCiot = ciots.findByIdViagem(viagem.id()).isPresent();
        boolean temVale = !vales.findByIdViagemOrderByIdAsc(viagem.id()).isEmpty();
        LocalDate hoje = LocalDate.now(relogio.withZone(ZoneOffset.UTC));
        List<PedidoParaChecklist> pedidosCheck = pedidos.porIds(viagem.idsPedidos()).stream().map(p -> {
            BigDecimal frete = contratos
                    .simularFrete(p.idCliente(), p.ufOrigem(), p.ufDestino(), p.pesoKg(), p.distanciaKm(),
                            p.valorMercadoria(), hoje)
                    .map(FreteCalculado::valor).orElse(null);
            return new PedidoParaChecklist(p.numero(),
                    p.partes().stream().map(pr -> new ParteParaChecklist(pr.papel(), pr.documento(), pr.nome(),
                            pr.cidade(), pr.uf(), pr.cep())).toList(),
                    p.pesoKg(), p.valorMercadoria(), frete);
        }).toList();
        return ChecklistDoEspelho.avaliar(new DadosParaChecklist(temCiot, temVale, viagem.placaVeiculo(),
                viagem.nomeMotorista(), pedidosCheck));
    }

    private CiotDados ciotDe(Long id) {
        return ciots.findByIdViagem(id).map(c -> new CiotDados(c.getNumero(), c.getValor())).orElse(null);
    }

    private List<ValeDados> valesDe(Long id) {
        return vales.findByIdViagemOrderByIdAsc(id).stream()
                .map(v -> new ValeDados(v.getNumero(), v.getValor())).toList();
    }

    private EspelhoView visao(EspelhoFiscal e, List<Pendencia> pendencias) {
        EspelhoDados dados = json.readValue(e.getDados(), EspelhoDados.class);
        // Versões antigas validavam CIOT e vales, mas não os copiavam para o JSON.
        if (dados.ciot() == null && (dados.valesPedagio() == null || dados.valesPedagio().isEmpty())) {
            dados = new EspelhoDados(dados.viagem(), dados.placaVeiculo(), dados.motorista(),
                    dados.distanciaPrevistaKm(), dados.geradoEm(), ciotDe(e.getIdViagem()),
                    valesDe(e.getIdViagem()), dados.pedidos(), dados.pendencias());
        }
        UUID viagemPublic = viagens.porId(e.getIdViagem()).publicId();
        return new EspelhoView(e.getPublicId(), viagemPublic, e.getVersao(), e.getStatus(), e.getDataGeracao(), dados,
                pendencias);
    }

    private EspelhoResumo resumo(EspelhoFiscal e) {
        UUID viagemPublic = viagens.porId(e.getIdViagem()).publicId();
        return new EspelhoResumo(e.getPublicId(), viagemPublic, e.getVersao(), e.getStatus(), e.getDataGeracao());
    }
}