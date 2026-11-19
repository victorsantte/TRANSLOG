package com.translog.notificacoes.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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
import jakarta.persistence.Table;

@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notificacao")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", nullable = false, updatable = false)
    private TipoEventoNotificacao tipoEvento;

    @Enumerated(EnumType.STRING)
    @Column(name = "severidade", nullable = false, updatable = false)
    private Severidade severidade;

    @Column(name = "titulo", nullable = false, updatable = false)
    private String titulo;

    @Column(name = "mensagem", nullable = false, updatable = false)
    private String mensagem;

    @Column(name = "entidade_origem", nullable = false, updatable = false)
    private String entidadeOrigem;

    @Column(name = "id_entidade_origem", nullable = false, updatable = false)
    private Long idEntidadeOrigem;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @OneToMany(mappedBy = "notificacao", cascade = CascadeType.ALL)
    private List<NotificacaoDestinatario> destinatarios = new ArrayList<>();

    protected Notificacao() {
    }

    public Notificacao(TipoEventoNotificacao tipo, Severidade severidade, String titulo, String mensagem,
            String entidadeOrigem, Long idEntidadeOrigem, Instant agora) {
        this.tipoEvento = Validacoes.obrigatorio(tipo, "Tipo do evento");
        this.severidade = Validacoes.obrigatorio(severidade, "Severidade");
        this.titulo = Validacoes.texto(titulo, "Título");
        if (this.titulo.length() > 120) {
            this.titulo = this.titulo.substring(0, 120);
        }
        this.mensagem = Validacoes.texto(mensagem, "Mensagem");
        this.entidadeOrigem = Validacoes.texto(entidadeOrigem, "Entidade de origem");
        this.idEntidadeOrigem = Validacoes.obrigatorio(idEntidadeOrigem, "Id da origem");
        this.dataCriacao = agora;
    }

    public void adicionarDestinatario(Long idUsuario) {
        destinatarios.add(new NotificacaoDestinatario(this, idUsuario));
    }

    public Long getId() {
        return id;
    }

    public TipoEventoNotificacao getTipoEvento() {
        return tipoEvento;
    }

    public Severidade getSeveridade() {
        return severidade;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getEntidadeOrigem() {
        return entidadeOrigem;
    }

    public Long getIdEntidadeOrigem() {
        return idEntidadeOrigem;
    }

    public Instant getDataCriacao() {
        return dataCriacao;
    }

    public List<NotificacaoDestinatario> getDestinatarios() {
        return destinatarios;
    }
}
