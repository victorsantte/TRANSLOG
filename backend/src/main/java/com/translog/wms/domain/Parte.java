package com.translog.wms.domain;

import com.translog.comum.domain.Validacoes;
import com.translog.wms.domain.Endereco.DadosEndereco;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Remetente, destinatário ou tomador de um pedido: pessoa física (CPF) ou jurídica (CNPJ alfanumérico). */
@Entity
@Table(name = "parte")
public class Parte {

    public record DadosParte(String tipoPessoa, String documento, String nome, String inscricaoEstadual, String email,
            String telefone, DadosEndereco endereco) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_parte")
    private Long id;

    @Column(name = "tipo_pessoa", nullable = false, columnDefinition = "char(1)")
    private String tipoPessoa;

    @Column(name = "documento", nullable = false)
    private String documento;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "inscricao_estadual")
    private String inscricaoEstadual;

    @Column(name = "email")
    private String email;

    @Column(name = "telefone")
    private String telefone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_endereco", nullable = false)
    private Endereco endereco;

    protected Parte() {
    }

    public Parte(DadosParte d, Endereco endereco) {
        this.tipoPessoa = Validacoes.padrao(d.tipoPessoa(), "[FJ]", "Tipo de pessoa deve ser F ou J");
        this.documento = documentoValido(tipoPessoa, d.documento());
        this.nome = Validacoes.texto(d.nome(), "Nome da parte");
        this.inscricaoEstadual = d.inscricaoEstadual();
        this.email = d.email();
        this.telefone = d.telefone();
        this.endereco = Validacoes.obrigatorio(endereco, "Endereço da parte");
    }

    /** Remove a máscara e confere o formato: CPF = 11 dígitos; CNPJ = 12 alfanuméricos + 2 dígitos (D7). */
    public static String documentoValido(String tipoPessoa, String documento) {
        String limpo = Validacoes.texto(documento, "Documento da parte").replaceAll("[^0-9A-Za-z]", "")
                .toUpperCase(java.util.Locale.ROOT);
        if ("F".equals(tipoPessoa)) {
            return Validacoes.padrao(limpo, "[0-9]{11}", "CPF inválido (11 dígitos)");
        }
        return Validacoes.padrao(limpo, "[0-9A-Z]{12}[0-9]{2}", "CNPJ inválido (12 alfanuméricos e 2 dígitos)");
    }

    public Long getId() {
        return id;
    }

    public String getTipoPessoa() {
        return tipoPessoa;
    }

    public String getDocumento() {
        return documento;
    }

    public String getNome() {
        return nome;
    }

    public void atualizarContatos(DadosParte d) {
        if (d.inscricaoEstadual() != null) inscricaoEstadual = d.inscricaoEstadual().strip();
        if (d.telefone() != null) telefone = d.telefone().strip();
        if (d.email() != null) email = d.email().strip();
    }

    public String getInscricaoEstadual() {
        return inscricaoEstadual;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public Endereco getEndereco() {
        return endereco;
    }
}
