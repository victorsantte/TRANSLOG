package com.translog.frota.domain;

import java.time.LocalDate;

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

@Entity
@Table(name = "documento_veiculo")
public class DocumentoVeiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_documento")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoDocumentoVeiculo tipo;

    @Column(name = "exercicio", nullable = false)
    private int exercicio;

    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false)
    private SituacaoDocumento situacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_veiculo")
    private Veiculo veiculo;

    protected DocumentoVeiculo() {
    }

    DocumentoVeiculo(Veiculo veiculo, TipoDocumentoVeiculo tipo, int exercicio, LocalDate dataVencimento,
            LocalDate hoje) {
        this.veiculo = veiculo;
        this.tipo = tipo;
        this.exercicio = exercicio;
        atualizarVencimento(dataVencimento, hoje);
    }

    public void atualizarVencimento(LocalDate novoVencimento, LocalDate hoje) {
        this.dataVencimento = novoVencimento;
        this.situacao = SituacaoDocumento.calcular(novoVencimento, hoje);
    }

    /** Recalcula a situação pela data de hoje; devolve true se mudou. */
    public boolean recalcular(LocalDate hoje) {
        SituacaoDocumento nova = SituacaoDocumento.calcular(dataVencimento, hoje);
        boolean mudou = nova != situacao;
        situacao = nova;
        return mudou;
    }

    public boolean vencidoEm(LocalDate hoje) {
        return SituacaoDocumento.calcular(dataVencimento, hoje) == SituacaoDocumento.VENCIDO;
    }

    public boolean corresponde(TipoDocumentoVeiculo tipoProcurado, int exercicioProcurado) {
        return tipo == tipoProcurado && exercicio == exercicioProcurado;
    }

    public Long getId() {
        return id;
    }

    public TipoDocumentoVeiculo getTipo() {
        return tipo;
    }

    public int getExercicio() {
        return exercicio;
    }

    public LocalDate getDataVencimento() {
        return dataVencimento;
    }

    public SituacaoDocumento getSituacao() {
        return situacao;
    }
}
