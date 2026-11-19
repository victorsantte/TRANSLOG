package com.translog.notificacoes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "regra_notificacao")
public class RegraNotificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_regra_notificacao")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_evento", nullable = false)
    private TipoEventoNotificacao tipoEvento;

    @Column(name = "antecedencia_dias", nullable = false)
    private int antecedenciaDias;

    @Column(name = "ativa", nullable = false)
    private boolean ativa = true;

    @Column(name = "id_perfil", nullable = false)
    private Long idPerfil;

    protected RegraNotificacao() {
    }

    public Long getId() {
        return id;
    }

    public TipoEventoNotificacao getTipoEvento() {
        return tipoEvento;
    }

    public int getAntecedenciaDias() {
        return antecedenciaDias;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public Long getIdPerfil() {
        return idPerfil;
    }
}
