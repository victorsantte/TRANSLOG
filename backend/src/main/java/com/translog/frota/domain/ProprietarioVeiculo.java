package com.translog.frota.domain;

import java.util.Locale;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Proprietário de veículo terceirizado (pessoa física ou jurídica). */
@Entity
@Table(name = "proprietario_veiculo")
public class ProprietarioVeiculo {

    public record DadosProprietario(String tipoPessoa, String documento, String nome, String rntrc) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_proprietario")
    private Long id;

    @Column(name = "tipo_pessoa", nullable = false)
    private String tipoPessoa;

    @Column(name = "documento", nullable = false)
    private String documento;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "rntrc")
    private String rntrc;

    protected ProprietarioVeiculo() {
    }

    public ProprietarioVeiculo(DadosProprietario dados) {
        String tipo = dados.tipoPessoa().trim().toUpperCase(Locale.ROOT);
        String doc = dados.documento().trim().toUpperCase(Locale.ROOT);
        boolean valido = ("F".equals(tipo) && doc.matches("[0-9]{11}"))
                || ("J".equals(tipo) && doc.matches("[0-9A-Z]{12}[0-9]{2}"));
        if (!valido) {
            throw new RegraDeNegocioException("Documento do proprietário inválido para o tipo de pessoa informado");
        }
        this.tipoPessoa = tipo;
        this.documento = doc;
        this.nome = dados.nome();
        this.rntrc = dados.rntrc();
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

    public void alterarRntrc(String valor) {
        rntrc = valor.isBlank() ? null : valor.strip();
    }

    public String getRntrc() {
        return rntrc;
    }
}
