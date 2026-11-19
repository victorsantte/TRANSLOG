package com.translog.motoristas.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Limites de jornada e descanso (RF-18, RN-12). O seed V7 traz um padrão editável (premissa): direção 10 h,
 * jornada 12 h e descanso 11 h.
 */
@Entity
@Table(name = "regra_jornada")
public class RegraJornada {

    public record DadosRegraJornada(String nome, BigDecimal limiteHorasDirecaoDia, BigDecimal limiteHorasJornadaDia,
            BigDecimal descansoMinimoHoras, LocalDate vigenciaInicio, boolean ativa) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_regra_jornada")
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "limite_horas_direcao_dia", nullable = false)
    private BigDecimal limiteHorasDirecaoDia;

    @Column(name = "limite_horas_jornada_dia", nullable = false)
    private BigDecimal limiteHorasJornadaDia;

    @Column(name = "descanso_minimo_horas", nullable = false)
    private BigDecimal descansoMinimoHoras;

    @Column(name = "vigencia_inicio", nullable = false)
    private LocalDate vigenciaInicio;

    @Column(name = "ativa", nullable = false)
    private boolean ativa;

    protected RegraJornada() {
    }

    public RegraJornada(DadosRegraJornada dados) {
        aplicar(dados);
    }

    public void atualizar(DadosRegraJornada dados) {
        aplicar(dados);
    }

    private void aplicar(DadosRegraJornada d) {
        if (d.limiteHorasDirecaoDia().signum() <= 0 || d.limiteHorasJornadaDia().signum() <= 0
                || d.descansoMinimoHoras().signum() <= 0) {
            throw new RegraDeNegocioException("Os limites de jornada e o descanso mínimo devem ser maiores que zero");
        }
        if (d.limiteHorasDirecaoDia().compareTo(d.limiteHorasJornadaDia()) > 0) {
            throw new RegraDeNegocioException("O limite de direção não pode exceder o limite de jornada");
        }
        this.nome = d.nome();
        this.limiteHorasDirecaoDia = d.limiteHorasDirecaoDia();
        this.limiteHorasJornadaDia = d.limiteHorasJornadaDia();
        this.descansoMinimoHoras = d.descansoMinimoHoras();
        this.vigenciaInicio = d.vigenciaInicio();
        this.ativa = d.ativa();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public BigDecimal getLimiteHorasDirecaoDia() {
        return limiteHorasDirecaoDia;
    }

    public BigDecimal getLimiteHorasJornadaDia() {
        return limiteHorasJornadaDia;
    }

    public BigDecimal getDescansoMinimoHoras() {
        return descansoMinimoHoras;
    }

    public LocalDate getVigenciaInicio() {
        return vigenciaInicio;
    }

    public boolean isAtiva() {
        return ativa;
    }
}
