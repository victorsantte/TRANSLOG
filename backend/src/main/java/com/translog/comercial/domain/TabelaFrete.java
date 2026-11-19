package com.translog.comercial.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "tabela_frete")
public class TabelaFrete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tabela_frete")
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "vigencia_inicio", nullable = false)
    private LocalDate vigenciaInicio;

    @Column(name = "vigencia_fim")
    private LocalDate vigenciaFim;

    @Column(name = "ativa", nullable = false)
    private boolean ativa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_contrato")
    private ContratoCliente contrato;

    @OneToMany(mappedBy = "tabela", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<RegraPrecificacao> regras = new ArrayList<>();

    protected TabelaFrete() {
    }

    /** Uma tabela de frete válida tem vigência coerente e ao menos uma regra de precificação. */
    public TabelaFrete(String nome, LocalDate vigenciaInicio, LocalDate vigenciaFim, boolean ativa,
            List<DadosRegra> regras) {
        aplicar(nome, vigenciaInicio, vigenciaFim, ativa);
        trocarRegras(regras);
    }

    public void atualizar(String nome, LocalDate vigenciaInicio, LocalDate vigenciaFim, boolean ativa) {
        aplicar(nome, vigenciaInicio, vigenciaFim, ativa);
    }

    public void substituirRegras(List<DadosRegra> novas) {
        trocarRegras(novas);
    }

    private void aplicar(String nome, LocalDate vigenciaInicio, LocalDate vigenciaFim, boolean ativa) {
        if (vigenciaFim != null && vigenciaFim.isBefore(vigenciaInicio)) {
            throw new RegraDeNegocioException("O fim da vigência não pode ser anterior ao início");
        }
        this.nome = nome;
        this.vigenciaInicio = vigenciaInicio;
        this.vigenciaFim = vigenciaFim;
        this.ativa = ativa;
    }

    private void trocarRegras(List<DadosRegra> novas) {
        if (novas.isEmpty()) {
            throw new RegraDeNegocioException("A tabela de frete precisa de ao menos uma regra de precificação");
        }
        List<RegraPrecificacao> criadas = novas.stream().map(RegraPrecificacao::new).toList();
        regras.clear();
        criadas.forEach(regra -> {
            regra.vincular(this);
            regras.add(regra);
        });
    }

    void vincular(ContratoCliente contrato) {
        this.contrato = contrato;
    }

    public boolean vigenteEm(LocalDate data) {
        return ativa && !data.isBefore(vigenciaInicio) && (vigenciaFim == null || !data.isAfter(vigenciaFim));
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_tabela_frete", id);
        retrato.put("nome", nome);
        retrato.put("vigencia_inicio", vigenciaInicio.toString());
        retrato.put("vigencia_fim", vigenciaFim == null ? null : vigenciaFim.toString());
        retrato.put("ativa", ativa);
        retrato.put("regras", regras.stream().map(RegraPrecificacao::snapshot).toList());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public LocalDate getVigenciaInicio() {
        return vigenciaInicio;
    }

    public LocalDate getVigenciaFim() {
        return vigenciaFim;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public ContratoCliente getContrato() {
        return contrato;
    }

    public List<RegraPrecificacao> getRegras() {
        return regras;
    }
}
