package com.translog.viagens.domain;

import java.time.Instant;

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
 * Parada do roteiro. {@code sequenciaSugerida} é a ordem calculada pelo sistema; {@code sequencia} é a ordem
 * definida pelo usuário (D8: pode ser preenchida antes da conclusão), nula enquanto a sugestão não é aceita.
 */
@Entity
@Table(name = "parada_viagem")
public class ParadaViagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_parada")
    private Long id;

    @Column(name = "sequencia")
    private Integer sequencia;

    @Column(name = "sequencia_sugerida", nullable = false)
    private int sequenciaSugerida;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TipoParada tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusParada status = StatusParada.PENDENTE;

    @Column(name = "data_chegada_prevista", nullable = false)
    private Instant dataChegadaPrevista;

    @Column(name = "data_chegada_real")
    private Instant dataChegadaReal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_viagem", nullable = false, updatable = false)
    private Viagem viagem;

    @Column(name = "id_endereco", nullable = false, updatable = false)
    private Long idEndereco;

    protected ParadaViagem() {
    }

    ParadaViagem(Viagem viagem, TipoParada tipo, Long idEndereco, int sequenciaSugerida, Instant chegadaPrevista) {
        this.viagem = viagem;
        this.tipo = tipo;
        this.idEndereco = idEndereco;
        this.sequenciaSugerida = sequenciaSugerida;
        this.dataChegadaPrevista = chegadaPrevista;
    }

    boolean pendente() {
        return status == StatusParada.PENDENTE;
    }

    void definir(int novaSequencia, Instant chegadaPrevista) {
        this.sequencia = novaSequencia;
        this.dataChegadaPrevista = chegadaPrevista;
    }

    /** Ordem sugerida aceita: sem ordem manual, a sequência efetiva passa a ser a sugerida. */
    void aceitarSugestao() {
        if (sequencia == null) {
            this.sequencia = sequenciaSugerida;
        }
    }

    void cancelar() {
        if (pendente()) {
            this.status = StatusParada.CANCELADA;
        }
    }

    public int sequenciaEfetiva() {
        return sequencia == null ? sequenciaSugerida : sequencia;
    }

    public Long getId() {
        return id;
    }

    public Integer getSequencia() {
        return sequencia;
    }

    public int getSequenciaSugerida() {
        return sequenciaSugerida;
    }

    public TipoParada getTipo() {
        return tipo;
    }

    public StatusParada getStatus() {
        return status;
    }

    public Instant getDataChegadaPrevista() {
        return dataChegadaPrevista;
    }

    public Instant getDataChegadaReal() {
        return dataChegadaReal;
    }

    public Viagem getViagem() {
        return viagem;
    }

    public Long getIdEndereco() {
        return idEndereco;
    }
}
