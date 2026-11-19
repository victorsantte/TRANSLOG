package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;
import com.translog.financeiro.domain.CalculoDeFaturamento.ItemDeFrete;
import com.translog.financeiro.domain.CalculoDeFaturamento.Totais;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Faturamento de um cliente em uma viagem (RF-20, RN-13): emitido já calculado; só pode ser cancelado. */
@Entity
@Table(name = "faturamento")
public class Faturamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_faturamento")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "numero_faturamento", nullable = false, updatable = false)
    private String numeroFaturamento;

    @Column(name = "valor_frete", nullable = false, updatable = false)
    private BigDecimal valorFrete;

    @Column(name = "valor_multa_sla", nullable = false, updatable = false)
    private BigDecimal valorMultaSla;

    @Column(name = "valor_total", nullable = false, updatable = false)
    private BigDecimal valorTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusFaturamento status;

    @Column(name = "data_emissao", nullable = false, updatable = false)
    private Instant dataEmissao;

    @Column(name = "id_viagem", nullable = false, updatable = false)
    private Long idViagem;

    @Column(name = "id_cliente", nullable = false, updatable = false)
    private Long idCliente;

    @Column(name = "id_tabela_frete", nullable = false, updatable = false)
    private Long idTabelaFrete;

    @Column(name = "id_usuario_emissao", nullable = false, updatable = false)
    private Long idUsuarioEmissao;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "faturamento", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<ItemFaturamento> itens = new ArrayList<>();

    protected Faturamento() {
    }

    private Faturamento(String numero, Long idViagem, Long idCliente, Long idTabelaFrete, Long idUsuario,
            Totais totais, Instant agora) {
        this.numeroFaturamento = Validacoes.texto(numero, "Número do faturamento");
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        this.idCliente = Validacoes.obrigatorio(idCliente, "Cliente");
        this.idTabelaFrete = Validacoes.obrigatorio(idTabelaFrete, "Tabela de frete");
        this.idUsuarioEmissao = Validacoes.obrigatorio(idUsuario, "Usuário");
        this.valorFrete = totais.valorFrete();
        this.valorMultaSla = totais.valorMultaSla();
        this.valorTotal = totais.valorTotal();
        this.status = StatusFaturamento.EMITIDO;
        this.dataEmissao = agora;
        this.atualizadoEm = agora;
    }

    /** Emite o faturamento com um item por pedido; os totais vêm do {@link CalculoDeFaturamento}. */
    public static Faturamento emitir(String numero, Long idViagem, Long idCliente, Long idTabelaFrete,
            Long idUsuario, Totais totais, List<ItemDeFrete> itens, Instant agora) {
        Faturamento faturamento = new Faturamento(numero, idViagem, idCliente, idTabelaFrete, idUsuario, totais,
                agora);
        for (ItemDeFrete item : itens) {
            faturamento.itens.add(new ItemFaturamento(faturamento, item.idPedido(), item.descricao(),
                    item.valorFrete()));
        }
        return faturamento;
    }

    public void cancelar(Instant agora) {
        if (status != StatusFaturamento.EMITIDO) {
            throw new RegraDeNegocioException("O faturamento " + numeroFaturamento + " está " + status
                    + " e não pode ser cancelado");
        }
        this.status = StatusFaturamento.CANCELADO;
        this.atualizadoEm = agora;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_faturamento", id);
        retrato.put("numero_faturamento", numeroFaturamento);
        retrato.put("status", status.name());
        retrato.put("id_viagem", idViagem);
        retrato.put("id_cliente", idCliente);
        retrato.put("valor_frete", valorFrete);
        retrato.put("valor_multa_sla", valorMultaSla);
        retrato.put("valor_total", valorTotal);
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getNumeroFaturamento() {
        return numeroFaturamento;
    }

    public BigDecimal getValorFrete() {
        return valorFrete;
    }

    public BigDecimal getValorMultaSla() {
        return valorMultaSla;
    }

    public BigDecimal getValorTotal() {
        return valorTotal;
    }

    public StatusFaturamento getStatus() {
        return status;
    }

    public Instant getDataEmissao() {
        return dataEmissao;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public Long getIdTabelaFrete() {
        return idTabelaFrete;
    }

    public Long getIdUsuarioEmissao() {
        return idUsuarioEmissao;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }

    public List<ItemFaturamento> getItens() {
        return itens;
    }
}
