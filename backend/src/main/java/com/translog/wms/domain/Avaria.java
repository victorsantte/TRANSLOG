package com.translog.wms.domain;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.translog.comum.domain.Arquivo;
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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Avaria de mercadoria (RF-08, RN-08). Nasce PENDENTE, sem justificativa; ao ser tratada (justificada ou
 * encerrada) exige justificativa e data de tratamento, como o CHECK do banco.
 */
@Entity
@Table(name = "avaria")
public class Avaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_avaria")
    private Long id;

    @Column(name = "descricao", nullable = false)
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_arquivo")
    private Arquivo evidencia;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusAvaria status = StatusAvaria.PENDENTE;

    @Column(name = "justificativa")
    private String justificativa;

    @Column(name = "data_registro", nullable = false, updatable = false)
    private Instant dataRegistro;

    @Column(name = "data_tratamento")
    private Instant dataTratamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false, updatable = false)
    private PedidoTransporte pedido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lote", nullable = false, updatable = false)
    private LoteCarga lote;

    @Column(name = "id_usuario_registro", nullable = false, updatable = false)
    private Long idUsuarioRegistro;

    protected Avaria() {
    }

    public Avaria(String descricao, Arquivo evidencia, LoteCarga lote, Long idUsuarioRegistro, Instant agora) {
        this.lote = Validacoes.obrigatorio(lote, "Lote");
        this.pedido = lote.getPedido();
        this.descricao = Validacoes.texto(descricao, "Descrição da avaria");
        this.evidencia = evidencia;
        this.idUsuarioRegistro = Validacoes.obrigatorio(idUsuarioRegistro, "Usuário");
        this.dataRegistro = agora;
    }

    /** O lote informado deve ser do pedido ao qual a avaria é vinculada. */
    public static void exigirLoteDoPedido(LoteCarga lote, PedidoTransporte pedido) {
        if (!Objects.equals(lote.getPedido().getId(), pedido.getId())) {
            throw new RegraDeNegocioException("O lote " + lote.getCodigoLote() + " não pertence ao pedido "
                    + pedido.getNumeroPedido());
        }
    }

    public void justificar(String texto, Instant agora) {
        if (status != StatusAvaria.PENDENTE) {
            throw new RegraDeNegocioException("A avaria já foi tratada (" + status + ")");
        }
        tratar(StatusAvaria.JUSTIFICADA, texto, agora);
    }

    public void encerrar(String texto, Instant agora) {
        if (status == StatusAvaria.ENCERRADA) {
            throw new RegraDeNegocioException("A avaria já está encerrada");
        }
        tratar(StatusAvaria.ENCERRADA, texto, agora);
    }

    private void tratar(StatusAvaria novo, String texto, Instant agora) {
        this.justificativa = Validacoes.texto(texto, "Justificativa");
        this.status = novo;
        this.dataTratamento = agora;
    }

    public boolean isPendente() {
        return status == StatusAvaria.PENDENTE;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_avaria", id);
        retrato.put("descricao", descricao);
        retrato.put("status", status.name());
        retrato.put("justificativa", justificativa);
        retrato.put("id_pedido", pedido.getId());
        retrato.put("id_lote", lote.getId());
        retrato.put("id_arquivo", evidencia == null ? null : evidencia.getId());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getDescricao() {
        return descricao;
    }

    public Arquivo getEvidencia() {
        return evidencia;
    }

    public StatusAvaria getStatus() {
        return status;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public Instant getDataRegistro() {
        return dataRegistro;
    }

    public Instant getDataTratamento() {
        return dataTratamento;
    }

    public PedidoTransporte getPedido() {
        return pedido;
    }

    public LoteCarga getLote() {
        return lote;
    }

    public Long getIdUsuarioRegistro() {
        return idUsuarioRegistro;
    }
}
