package com.translog.wms.domain;

import java.util.LinkedHashMap;
import java.util.Map;

import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Centro de distribuição (armazém) de um estabelecimento (RF-07). */
@Entity
@Table(name = "centro_distribuicao")
public class CentroDistribuicao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cd")
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_endereco", nullable = false)
    private Endereco endereco;

    @Column(name = "id_estabelecimento", nullable = false)
    private Long idEstabelecimento;

    protected CentroDistribuicao() {
    }

    public CentroDistribuicao(String nome, Endereco endereco, Long idEstabelecimento) {
        atualizar(nome, true, endereco, idEstabelecimento);
    }

    public void atualizar(String nome, boolean ativo, Endereco endereco, Long idEstabelecimento) {
        this.nome = Validacoes.texto(nome, "Nome do centro de distribuição");
        this.ativo = ativo;
        this.endereco = Validacoes.obrigatorio(endereco, "Endereço do centro de distribuição");
        this.idEstabelecimento = Validacoes.obrigatorio(idEstabelecimento, "Estabelecimento");
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_cd", id);
        retrato.put("nome", nome);
        retrato.put("ativo", ativo);
        retrato.put("id_endereco", endereco.getId());
        retrato.put("id_estabelecimento", idEstabelecimento);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Endereco getEndereco() {
        return endereco;
    }

    public Long getIdEstabelecimento() {
        return idEstabelecimento;
    }
}
