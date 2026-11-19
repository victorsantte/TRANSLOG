package com.translog.motoristas.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;

import com.translog.comum.domain.RegraDeNegocioException;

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

/** Horas de direção ou de jornada trabalhadas pelo motorista em uma viagem (RF-18). */
@Entity
@Table(name = "registro_jornada")
public class RegistroJornada {

    private static final BigDecimal MINUTOS_POR_HORA = BigDecimal.valueOf(60);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_jornada")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_registro", nullable = false)
    private TipoRegistroJornada tipoRegistro;

    @Column(name = "data_inicio", nullable = false)
    private Instant dataInicio;

    @Column(name = "data_fim")
    private Instant dataFim;

    @Column(name = "horas_dirigidas")
    private BigDecimal horasDirigidas;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_motorista")
    private Motorista motorista;

    @Column(name = "id_viagem", nullable = false)
    private Long idViagem;

    protected RegistroJornada() {
    }

    public RegistroJornada(Motorista motorista, TipoRegistroJornada tipo, Instant inicio, Instant fim,
            BigDecimal horasDirigidas, Long idViagem) {
        if (fim != null && fim.isBefore(inicio)) {
            throw new RegraDeNegocioException("O fim do registro não pode ser anterior ao início");
        }
        if (horasDirigidas != null && (horasDirigidas.signum() < 0 || horasDirigidas.compareTo(BigDecimal.valueOf(24)) > 0)) {
            throw new RegraDeNegocioException("As horas dirigidas devem estar entre 0 e 24");
        }
        this.motorista = motorista;
        this.tipoRegistro = tipo;
        this.dataInicio = inicio;
        this.dataFim = fim;
        this.horasDirigidas = horasDirigidas;
        this.idViagem = idViagem;
    }

    /** Horas de direção: o valor informado ou, na falta dele, o intervalo do registro. */
    public BigDecimal horasDirecao(Instant agora) {
        if (tipoRegistro != TipoRegistroJornada.DIRECAO) {
            return BigDecimal.ZERO;
        }
        return horasDirigidas != null ? horasDirigidas : horasEntre(dataInicio, dataFim == null ? agora : dataFim);
    }

    /** Horas de jornada: o intervalo do registro de jornada (em aberto vai até agora). */
    public BigDecimal horasJornada(Instant agora) {
        if (tipoRegistro != TipoRegistroJornada.JORNADA) {
            return BigDecimal.ZERO;
        }
        return horasEntre(dataInicio, dataFim == null ? agora : dataFim);
    }

    static BigDecimal horasEntre(Instant inicio, Instant fim) {
        return BigDecimal.valueOf(Duration.between(inicio, fim).toMinutes()).divide(MINUTOS_POR_HORA, 2,
                RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public TipoRegistroJornada getTipoRegistro() {
        return tipoRegistro;
    }

    public Instant getDataInicio() {
        return dataInicio;
    }

    public Instant getDataFim() {
        return dataFim;
    }

    public BigDecimal getHorasDirigidas() {
        return horasDirigidas;
    }

    public Long getIdViagem() {
        return idViagem;
    }
}
