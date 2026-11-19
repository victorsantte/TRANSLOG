package com.translog.rastreabilidade.domain;

import java.time.Instant;

import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Trilha do pedido: um registro por mudança de status (RF-19), com o usuário e a viagem, se houver. */
@Entity
@Table(name = "evento_rastreamento")
public class EventoRastreamento {

    public static final String STATUS_INICIAL = "NOVO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evento")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", nullable = false, updatable = false)
    private TipoEvento tipoEvento;

    @Column(name = "status_anterior", nullable = false, updatable = false)
    private String statusAnterior;

    @Column(name = "status_novo", nullable = false, updatable = false)
    private String statusNovo;

    @Column(name = "descricao", nullable = false, updatable = false)
    private String descricao;

    @Column(name = "origem", nullable = false, updatable = false)
    private String origem = "WEB";

    @Column(name = "data_evento", nullable = false, updatable = false)
    private Instant dataEvento;

    @Column(name = "id_pedido", nullable = false, updatable = false)
    private Long idPedido;

    @Column(name = "id_viagem", updatable = false)
    private Long idViagem;

    @Column(name = "id_usuario", nullable = false, updatable = false)
    private Long idUsuario;

    protected EventoRastreamento() {
    }

    private EventoRastreamento(String anterior, String novo, Long idPedido, Long idViagem, Long idUsuario,
            Instant agora) {
        this.tipoEvento = TipoEvento.MUDANCA_STATUS;
        this.statusNovo = Validacoes.texto(novo, "Status novo");
        this.statusAnterior = anterior == null ? STATUS_INICIAL : Validacoes.texto(anterior, "Status anterior");
        this.descricao = anterior == null ? "Pedido registrado como " + this.statusNovo
                : "Status alterado de " + this.statusAnterior + " para " + this.statusNovo;
        this.idPedido = Validacoes.obrigatorio(idPedido, "Pedido");
        this.idViagem = idViagem;
        this.idUsuario = Validacoes.obrigatorio(idUsuario, "Usuário");
        this.dataEvento = agora;
    }

    /** {@code anterior} nulo indica o registro do pedido (ainda não havia status). */
    public static EventoRastreamento mudancaDeStatus(String anterior, String novo, Long idPedido, Long idViagem,
            Long idUsuario, Instant agora) {
        return new EventoRastreamento(anterior, novo, idPedido, idViagem, idUsuario, agora);
    }

    public Long getId() {
        return id;
    }

    public TipoEvento getTipoEvento() {
        return tipoEvento;
    }

    public String getStatusAnterior() {
        return statusAnterior;
    }

    public String getStatusNovo() {
        return statusNovo;
    }

    public String getDescricao() {
        return descricao;
    }

    public String getOrigem() {
        return origem;
    }

    public Instant getDataEvento() {
        return dataEvento;
    }

    public Long getIdPedido() {
        return idPedido;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }
}
