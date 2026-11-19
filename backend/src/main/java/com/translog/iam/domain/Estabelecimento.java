package com.translog.iam.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Matriz ou filial da transportadora (somente leitura nesta etapa). */
@Entity
@Table(name = "estabelecimento")
public class Estabelecimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estabelecimento")
    private Long id;

    @Column(name = "id_transportadora", nullable = false)
    private Long idTransportadora;

    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "cnpj", nullable = false)
    private String cnpj;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    protected Estabelecimento() {
    }

    public Estabelecimento(Long idTransportadora, String tipo, String nome, String cnpj) {
        this.idTransportadora = idTransportadora;
        this.tipo = tipo;
        this.nome = nome;
        this.cnpj = cnpj;
        this.ativo = true;
    }

    public Long getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getNome() {
        return nome;
    }

    public String getCnpj() {
        return cnpj;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
