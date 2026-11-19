package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

/**
 * NF-e, CT-e ou MDF-e emitido manualmente fora do sistema e apenas registrado aqui (RF-23). O sistema não fala com a
 * SEFAZ: valida a chave de acesso (44 dígitos, módulo 11, modelo coerente com o tipo) e exige o XML do CT-e e do MDF-e.
 */
@Entity
@Table(name = "documento_fiscal")
public class DocumentoFiscal {

    public record DadosDocumento(TipoDocumentoFiscal tipo, String serie, Integer numero, String chaveAcesso,
            String protocolo, Instant dataEmissao, Instant dataAutorizacao, BigDecimal valorTotal, Long idViagem,
            Long idPedido, Long idArquivoXml) {
    }

    private static final int POSICAO_DO_MODELO = 20;
    private static final int NUMERO_MAXIMO = 999_999_999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_documento_fiscal")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TipoDocumentoFiscal tipo;

    @Column(name = "modelo", nullable = false, updatable = false, columnDefinition = "char(2)")
    private String modelo;

    @Column(name = "serie", nullable = false, updatable = false)
    private String serie;

    @Column(name = "numero", nullable = false, updatable = false)
    private int numero;

    @Column(name = "chave_acesso", nullable = false, updatable = false, columnDefinition = "char(44)")
    private String chaveAcesso;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusDocumentoFiscal status = StatusDocumentoFiscal.AUTORIZADO;

    @Column(name = "protocolo_autorizacao", updatable = false)
    private String protocoloAutorizacao;

    @Column(name = "data_emissao", nullable = false, updatable = false)
    private Instant dataEmissao;

    @Column(name = "data_autorizacao", updatable = false)
    private Instant dataAutorizacao;

    @Column(name = "valor_total", nullable = false, updatable = false)
    private BigDecimal valorTotal;

    @Column(name = "id_viagem", updatable = false)
    private Long idViagem;

    @Column(name = "id_pedido", updatable = false)
    private Long idPedido;

    @Column(name = "id_espelho_fiscal")
    private Long idEspelhoFiscal;

    @Column(name = "id_arquivo_xml", updatable = false)
    private Long idArquivoXml;

    @Column(name = "id_faturamento")
    private Long idFaturamento;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "documento_fiscal_vinculo", joinColumns = @JoinColumn(name = "id_documento_pai"),
            inverseJoinColumns = @JoinColumn(name = "id_documento_filho"))
    private Set<DocumentoFiscal> filhos = new HashSet<>();

    protected DocumentoFiscal() {
    }

    public DocumentoFiscal(DadosDocumento d, Long idEspelhoFiscal) {
        this.tipo = Validacoes.obrigatorio(d.tipo(), "Tipo do documento fiscal");
        this.modelo = tipo.modelo();
        this.serie = serieValida(d.serie());
        this.numero = Validacoes.inteiroPositivo(d.numero(), "Número do documento");
        if (numero > NUMERO_MAXIMO) {
            throw new RegraDeNegocioException("Número do documento acima de " + NUMERO_MAXIMO);
        }
        this.chaveAcesso = ChaveDeAcesso.validar(d.chaveAcesso());
        if (!chaveAcesso.startsWith(modelo, POSICAO_DO_MODELO)) {
            throw new RegraDeNegocioException("A chave de acesso não é de " + tipo.rotulo() + " (modelo " + modelo
                    + ")");
        }
        this.protocoloAutorizacao = protocoloValido(d.protocolo());
        this.dataEmissao = Validacoes.obrigatorio(d.dataEmissao(), "Data de emissão");
        this.dataAutorizacao = d.dataAutorizacao() == null ? d.dataEmissao() : d.dataAutorizacao();
        this.valorTotal = Validacoes.naoNegativo(d.valorTotal(), "Valor total").setScale(2, RoundingMode.HALF_UP);
        this.idViagem = Validacoes.obrigatorio(d.idViagem(), "Viagem");
        exigirPedidoConformeOTipo(d.idPedido());
        this.idPedido = d.idPedido();
        if (tipo.exigeXml() && d.idArquivoXml() == null) {
            throw new RegraDeNegocioException("O XML é obrigatório para " + tipo.rotulo());
        }
        this.idArquivoXml = d.idArquivoXml();
        this.idEspelhoFiscal = idEspelhoFiscal;
    }

    private void exigirPedidoConformeOTipo(Long pedido) {
        if (tipo == TipoDocumentoFiscal.MDFE && pedido != null) {
            throw new RegraDeNegocioException("O MDF-e pertence à viagem e não a um pedido");
        }
        if (tipo != TipoDocumentoFiscal.MDFE && pedido == null) {
            throw new RegraDeNegocioException("O " + tipo.rotulo() + " deve indicar o pedido");
        }
    }

    private static String serieValida(String serie) {
        String texto = Validacoes.texto(serie, "Série");
        if (!texto.matches("\\d{1,3}")) {
            throw new RegraDeNegocioException("Série deve ter de 1 a 3 dígitos");
        }
        return texto;
    }

    private static String protocoloValido(String protocolo) {
        String texto = Validacoes.texto(protocolo, "Protocolo de autorização");
        if (texto.length() > 20) {
            throw new RegraDeNegocioException("Protocolo de autorização excede 20 caracteres");
        }
        return texto;
    }

    /** Preenche {@code id_faturamento} uma vez. Se já houver fatura, a chamada seguinte não troca. */
    public void vincularFaturamento(Long idFaturamento) {
        if (this.idFaturamento != null) {
            return;
        }
        this.idFaturamento = Validacoes.obrigatorio(idFaturamento, "Faturamento");
    }

    /** RF-23: na tabela de vínculos o pai é o referenciado (NF-e ou CT-e) e o filho quem referencia (CT-e ou MDF-e). */
    public void vincularFilho(DocumentoFiscal filho) {
        boolean nfeComCte = tipo == TipoDocumentoFiscal.NFE && filho.tipo == TipoDocumentoFiscal.CTE;
        boolean cteComMdfe = tipo == TipoDocumentoFiscal.CTE && filho.tipo == TipoDocumentoFiscal.MDFE;
        if (!nfeComCte && !cteComMdfe) {
            throw new RegraDeNegocioException("Vínculo inválido: NF-e com CT-e ou CT-e com MDF-e (tentativa "
                    + tipo.rotulo() + " com " + filho.tipo.rotulo() + ")");
        }
        if (status == StatusDocumentoFiscal.CANCELADO || filho.status == StatusDocumentoFiscal.CANCELADO) {
            throw new RegraDeNegocioException("Documento cancelado não pode ser vinculado");
        }
        if (!filhos.add(filho)) {
            throw new RegraDeNegocioException("Os documentos já estão vinculados");
        }
    }

    public void cancelar() {
        if (status != StatusDocumentoFiscal.AUTORIZADO) {
            throw new RegraDeNegocioException("Só documento AUTORIZADO pode ser cancelado (está " + status + ")");
        }
        this.status = StatusDocumentoFiscal.CANCELADO;
    }

    /** Fim da viagem: o MDF-e AUTORIZADO passa a ENCERRADO; devolve se mudou. */
    public boolean encerrar() {
        if (tipo != TipoDocumentoFiscal.MDFE || status != StatusDocumentoFiscal.AUTORIZADO) {
            return false;
        }
        this.status = StatusDocumentoFiscal.ENCERRADO;
        return true;
    }

    public void vincularEspelho(Long idEspelho) {
        this.idEspelhoFiscal = idEspelho;
    }

    public boolean valido() {
        return status != StatusDocumentoFiscal.CANCELADO;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_documento_fiscal", id);
        retrato.put("tipo", tipo.name());
        retrato.put("serie", serie);
        retrato.put("numero", numero);
        retrato.put("chave_acesso", chaveAcesso);
        retrato.put("status", status.name());
        retrato.put("valor_total", valorTotal);
        retrato.put("id_viagem", idViagem);
        retrato.put("id_pedido", idPedido);
        retrato.put("id_faturamento", idFaturamento);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public TipoDocumentoFiscal getTipo() {
        return tipo;
    }

    public String getModelo() {
        return modelo;
    }

    public String getSerie() {
        return serie;
    }

    public int getNumero() {
        return numero;
    }

    public String getChaveAcesso() {
        return chaveAcesso;
    }

    public StatusDocumentoFiscal getStatus() {
        return status;
    }

    public String getProtocoloAutorizacao() {
        return protocoloAutorizacao;
    }

    public Instant getDataEmissao() {
        return dataEmissao;
    }

    public Instant getDataAutorizacao() {
        return dataAutorizacao;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public Long getIdFaturamento() {
        return idFaturamento;
    }

    public Long getIdEspelhoFiscal() {
        return idEspelhoFiscal;
    }

    public Long getIdArquivoXml() {
        return idArquivoXml;
    }

    public Set<DocumentoFiscal> getFilhos() {
        return filhos;
    }
}
