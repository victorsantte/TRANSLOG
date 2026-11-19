package com.translog.comercial.domain;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "contato_cliente")
public class ContatoCliente {

    public record DadosContato(String nome, String cargo, String email, String telefone, boolean principal) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contato")
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "cargo", nullable = false)
    private String cargo;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "telefone", nullable = false)
    private String telefone;

    @Column(name = "principal", nullable = false)
    private boolean principal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cliente")
    private ClienteEmbarcador cliente;

    protected ContatoCliente() {
    }

    ContatoCliente(DadosContato dados, ClienteEmbarcador cliente) {
        this.nome = dados.nome();
        this.cargo = dados.cargo();
        this.email = dados.email();
        this.telefone = dados.telefone();
        this.principal = dados.principal();
        this.cliente = cliente;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("nome", nome);
        retrato.put("cargo", cargo);
        retrato.put("email", email);
        retrato.put("telefone", telefone);
        retrato.put("principal", principal);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCargo() {
        return cargo;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public boolean isPrincipal() {
        return principal;
    }
}
