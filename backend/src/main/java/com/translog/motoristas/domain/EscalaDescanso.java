package com.translog.motoristas.domain;

import java.math.BigDecimal;
import java.time.Instant;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Período de descanso do motorista; fica liberado ao cumprir o descanso mínimo (RF-18). */
@Entity
@Table(name = "escala_descanso")
public class EscalaDescanso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_escala")
    private Long id;

    @Column(name = "data_inicio_descanso", nullable = false)
    private Instant dataInicioDescanso;

    @Column(name = "data_fim_descanso")
    private Instant dataFimDescanso;

    @Column(name = "horas_descanso_cumpridas")
    private BigDecimal horasDescansoCumpridas;

    @Column(name = "liberado", nullable = false)
    private boolean liberado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_motorista")
    private Motorista motorista;

    protected EscalaDescanso() {
    }

    public EscalaDescanso(Motorista motorista, Instant inicio) {
        this.motorista = motorista;
        this.dataInicioDescanso = inicio;
        this.liberado = false;
    }

    /** Encerra o descanso, calcula as horas cumpridas e libera se atingiu o mínimo. */
    public void encerrar(Instant fim, BigDecimal descansoMinimoHoras) {
        if (dataFimDescanso != null) {
            throw new RegraDeNegocioException("O descanso já foi encerrado");
        }
        if (fim.isBefore(dataInicioDescanso)) {
            throw new RegraDeNegocioException("O fim do descanso não pode ser anterior ao início");
        }
        this.dataFimDescanso = fim;
        this.horasDescansoCumpridas = RegistroJornada.horasEntre(dataInicioDescanso, fim);
        this.liberado = horasDescansoCumpridas.compareTo(descansoMinimoHoras) >= 0;
    }

    public boolean emAndamento() {
        return dataFimDescanso == null;
    }

    /** Descanso que ainda falta cumprir (zero se já atingiu o mínimo). */
    public BigDecimal restanteEm(BigDecimal descansoMinimoHoras, Instant agora) {
        BigDecimal cumpridas = emAndamento() ? RegistroJornada.horasEntre(dataInicioDescanso, agora)
                : horasDescansoCumpridas;
        return descansoMinimoHoras.subtract(cumpridas).max(BigDecimal.ZERO);
    }

    public Long getId() {
        return id;
    }

    public Instant getDataInicioDescanso() {
        return dataInicioDescanso;
    }

    public Instant getDataFimDescanso() {
        return dataFimDescanso;
    }

    public BigDecimal getHorasDescansoCumpridas() {
        return horasDescansoCumpridas;
    }

    public boolean isLiberado() {
        return liberado;
    }
}
