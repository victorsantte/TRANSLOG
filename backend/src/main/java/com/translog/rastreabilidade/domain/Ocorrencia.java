package com.translog.rastreabilidade.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Ocorrência de entrega de um pedido numa viagem (RF-19), com seus comprovantes. */
@Entity
@Table(name = "ocorrencia_entrega")
public class Ocorrencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ocorrencia")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TipoOcorrencia tipo;

    @Column(name = "descricao", nullable = false, updatable = false)
    private String descricao;

    @Column(name = "latitude", nullable = false, updatable = false)
    private BigDecimal latitude;

    @Column(name = "longitude", nullable = false, updatable = false)
    private BigDecimal longitude;

    @Column(name = "data_ocorrencia", nullable = false, updatable = false)
    private Instant dataOcorrencia;

    @Column(name = "id_pedido", nullable = false, updatable = false)
    private Long idPedido;

    @Column(name = "id_viagem", nullable = false, updatable = false)
    private Long idViagem;

    @Column(name = "id_motorista", nullable = false, updatable = false)
    private Long idMotorista;

    @Column(name = "id_usuario_registro", nullable = false, updatable = false)
    private Long idUsuarioRegistro;

    @OneToMany(mappedBy = "ocorrencia", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<ComprovanteEntrega> comprovantes = new ArrayList<>();

    protected Ocorrencia() {
    }

    public Ocorrencia(TipoOcorrencia tipo, String descricao, BigDecimal latitude, BigDecimal longitude,
            Long idPedido, Long idViagem, Long idMotorista, Long idUsuarioRegistro, Instant agora) {
        this.tipo = Validacoes.obrigatorio(tipo, "Tipo da ocorrência");
        this.descricao = Validacoes.texto(descricao, "Descrição da ocorrência");
        this.latitude = limitada(latitude, 90, "Latitude");
        this.longitude = limitada(longitude, 180, "Longitude");
        this.idPedido = Validacoes.obrigatorio(idPedido, "Pedido");
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        this.idMotorista = Validacoes.obrigatorio(idMotorista, "Motorista");
        this.idUsuarioRegistro = Validacoes.obrigatorio(idUsuarioRegistro, "Usuário");
        this.dataOcorrencia = agora;
    }

    private static BigDecimal limitada(BigDecimal valor, int limite, String campo) {
        if (Validacoes.obrigatorio(valor, campo).abs().compareTo(BigDecimal.valueOf(limite)) > 0) {
            throw new RegraDeNegocioException(campo + " fora do intervalo permitido");
        }
        return valor;
    }

    public ComprovanteEntrega anexar(TipoComprovante tipoComprovante, Arquivo arquivo, String nomeRecebedor,
            String documentoRecebedor, Instant agora) {
        ComprovanteEntrega comprovante = new ComprovanteEntrega(this, tipoComprovante, arquivo, nomeRecebedor,
                documentoRecebedor, agora);
        comprovantes.add(comprovante);
        return comprovante;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_ocorrencia", id);
        retrato.put("tipo", tipo.name());
        retrato.put("id_pedido", idPedido);
        retrato.put("id_viagem", idViagem);
        retrato.put("id_motorista", idMotorista);
        retrato.put("comprovantes", comprovantes.size());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public TipoOcorrencia getTipo() {
        return tipo;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public Instant getDataOcorrencia() {
        return dataOcorrencia;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public Long getIdMotorista() {
        return idMotorista;
    }

    public Long getIdUsuarioRegistro() {
        return idUsuarioRegistro;
    }

    public List<ComprovanteEntrega> getComprovantes() {
        return comprovantes;
    }
}
