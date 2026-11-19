package com.translog.wms.domain;

import java.math.BigDecimal;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Endereço reutilizável (origem, destino, CD, partes). Latitude e longitude alimentam o roteiro (RF-10). */
@Entity
@Table(name = "endereco")
public class Endereco {

    public record DadosEndereco(String logradouro, String numero, String complemento, String bairro, String cidade,
            String uf, String cep, BigDecimal latitude, BigDecimal longitude, String codigoIbge) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_endereco")
    private Long id;

    @Column(name = "logradouro", nullable = false)
    private String logradouro;

    @Column(name = "numero", nullable = false)
    private String numero;

    @Column(name = "complemento", nullable = false)
    private String complemento;

    @Column(name = "bairro", nullable = false)
    private String bairro;

    @Column(name = "cidade", nullable = false)
    private String cidade;

    @Column(name = "uf", nullable = false, columnDefinition = "char(2)")
    private String uf;

    @Column(name = "cep", nullable = false)
    private String cep;

    @Column(name = "latitude", nullable = false)
    private BigDecimal latitude;

    @Column(name = "longitude", nullable = false)
    private BigDecimal longitude;

    @Column(name = "codigo_ibge", nullable = false, columnDefinition = "char(7)")
    private String codigoIbge;

    protected Endereco() {
    }

    public Endereco(DadosEndereco d) {
        this.logradouro = Validacoes.texto(d.logradouro(), "Logradouro");
        this.numero = Validacoes.texto(d.numero(), "Número");
        this.complemento = Validacoes.textoOuVazio(d.complemento());
        this.bairro = Validacoes.texto(d.bairro(), "Bairro");
        this.cidade = Validacoes.texto(d.cidade(), "Cidade");
        this.uf = Validacoes.padrao(d.uf(), "[A-Z]{2}", "UF inválida (2 letras maiúsculas)");
        this.cep = Validacoes.padrao(d.cep(), "[0-9]{8}", "CEP inválido (8 dígitos, sem hífen)");
        this.codigoIbge = Validacoes.padrao(d.codigoIbge(), "[0-9]{7}", "Código IBGE inválido (7 dígitos)");
        this.latitude = dentroDe(d.latitude(), 90, "Latitude");
        this.longitude = dentroDe(d.longitude(), 180, "Longitude");
    }

    private static BigDecimal dentroDe(BigDecimal valor, int limite, String campo) {
        if (Validacoes.obrigatorio(valor, campo).abs().compareTo(BigDecimal.valueOf(limite)) > 0) {
            throw new RegraDeNegocioException(campo + " fora do intervalo permitido");
        }
        return valor;
    }

    public Localizacao localizacao() {
        return new Localizacao(id, latitude.doubleValue(), longitude.doubleValue());
    }

    public Long getId() {
        return id;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public String getNumero() {
        return numero;
    }

    public String getComplemento() {
        return complemento;
    }

    public String getBairro() {
        return bairro;
    }

    public String getCidade() {
        return cidade;
    }

    public String getUf() {
        return uf;
    }

    public String getCep() {
        return cep;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public String getCodigoIbge() {
        return codigoIbge;
    }
}
