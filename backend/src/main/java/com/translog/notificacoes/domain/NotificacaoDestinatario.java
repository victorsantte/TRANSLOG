package com.translog.notificacoes.domain;

import java.time.Instant;

import com.translog.comum.domain.RegraDeNegocioException;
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

@Entity
@Table(name = "notificacao_destinatario")
public class NotificacaoDestinatario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_destinatario")
    private Long id;

    @Column(name = "lida", nullable = false)
    private boolean lida;

    @Column(name = "data_leitura")
    private Instant dataLeitura;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_notificacao", nullable = false, updatable = false)
    private Notificacao notificacao;

    @Column(name = "id_usuario", nullable = false, updatable = false)
    private Long idUsuario;

    protected NotificacaoDestinatario() {
    }

    NotificacaoDestinatario(Notificacao notificacao, Long idUsuario) {
        this.notificacao = notificacao;
        this.idUsuario = Validacoes.obrigatorio(idUsuario, "Usuário");
    }

    public void marcarLida(Instant agora) {
        if (lida) {
            throw new RegraDeNegocioException("A notificação já foi lida");
        }
        this.lida = true;
        this.dataLeitura = Validacoes.obrigatorio(agora, "Data de leitura");
    }

    public Long getId() {
        return id;
    }

    public boolean isLida() {
        return lida;
    }

    public Instant getDataLeitura() {
        return dataLeitura;
    }

    public Notificacao getNotificacao() {
        return notificacao;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }
}
