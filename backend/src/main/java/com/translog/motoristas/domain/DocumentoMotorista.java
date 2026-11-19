package com.translog.motoristas.domain;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** CNH ou exame toxicológico com validade (RF-17). O número é dado sensível e nunca vai à auditoria. */
@Entity
@Table(name = "documento_motorista")
public class DocumentoMotorista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_documento")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoDocumentoMotorista tipo;

    @Column(name = "numero", nullable = false)
    private String numero;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria")
    private CategoriaCnh categoria;

    @Column(name = "data_emissao", nullable = false)
    private LocalDate dataEmissao;

    @Column(name = "data_validade", nullable = false)
    private LocalDate dataValidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false)
    private SituacaoDocumentoMotorista situacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_motorista")
    private Motorista motorista;

    protected DocumentoMotorista() {
    }

    DocumentoMotorista(Motorista motorista, DadosDocumentoMotorista d, LocalDate hoje) {
        LocalDate emissao = d.dataEmissao() == null ? hoje : d.dataEmissao();
        if (d.tipo() == TipoDocumentoMotorista.CNH && d.categoria() == null) {
            throw new RegraDeNegocioException("A categoria é obrigatória para a CNH");
        }
        if (d.dataValidade().isBefore(emissao)) {
            throw new RegraDeNegocioException("A validade não pode ser anterior à emissão");
        }
        this.motorista = motorista;
        this.tipo = d.tipo();
        this.numero = d.numero();
        this.categoria = d.categoria();
        this.dataEmissao = emissao;
        this.dataValidade = d.dataValidade();
        this.situacao = situacaoEm(hoje);
    }

    public boolean vencidoEm(LocalDate hoje) {
        return dataValidade.isBefore(hoje);
    }

    private SituacaoDocumentoMotorista situacaoEm(LocalDate hoje) {
        return vencidoEm(hoje) ? SituacaoDocumentoMotorista.VENCIDO : SituacaoDocumentoMotorista.VALIDO;
    }

    /** Recalcula a situação pela data de hoje; devolve true se mudou. */
    public boolean recalcular(LocalDate hoje) {
        SituacaoDocumentoMotorista nova = situacaoEm(hoje);
        boolean mudou = nova != situacao;
        situacao = nova;
        return mudou;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_documento", id);
        retrato.put("tipo", tipo.name());
        retrato.put("numero", numero);
        retrato.put("categoria", categoria == null ? null : categoria.name());
        retrato.put("data_emissao", dataEmissao.toString());
        retrato.put("data_validade", dataValidade.toString());
        retrato.put("situacao", situacao.name());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public TipoDocumentoMotorista getTipo() {
        return tipo;
    }

    public String getNumero() {
        return numero;
    }

    public CategoriaCnh getCategoria() {
        return categoria;
    }

    public LocalDate getDataEmissao() {
        return dataEmissao;
    }

    public LocalDate getDataValidade() {
        return dataValidade;
    }

    public SituacaoDocumentoMotorista getSituacao() {
        return situacao;
    }
}
