package com.translog.wms.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.UpdateTimestamp;

import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.TipoCarga;
import com.translog.comum.domain.Validacoes;
import com.translog.wms.domain.ItemCarga.DadosItem;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Pedido de transporte (RF-05, RF-06, RN-03): dados da carga, partes, janela de entrega e ciclo de status. */
@Entity
@Table(name = "pedido_transporte")
public class PedidoTransporte {

    /** Dados editáveis do pedido; cliente e centro de distribuição não mudam depois do cadastro. */
    public record DadosPedido(TipoCarga tipoCarga, Instant janelaEntregaInicio, Instant janelaEntregaFim,
            Tomador tomador, List<DadosItem> itens) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pedido")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "numero_pedido", nullable = false, updatable = false)
    private String numeroPedido;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_carga", nullable = false)
    private TipoCarga tipoCarga;

    @Column(name = "peso_total_kg", nullable = false)
    private BigDecimal pesoTotalKg;

    @Column(name = "volume_total_m3", nullable = false)
    private BigDecimal volumeTotalM3;

    @Column(name = "janela_entrega_inicio", nullable = false)
    private Instant janelaEntregaInicio;

    @Column(name = "janela_entrega_fim", nullable = false)
    private Instant janelaEntregaFim;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusPedido status = StatusPedido.AGUARDANDO_CONSOLIDACAO;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @Column(name = "id_cliente", nullable = false, updatable = false)
    private Long idCliente;

    @Column(name = "id_cd", nullable = false, updatable = false)
    private Long idCd;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_endereco_origem", nullable = false)
    private Endereco origem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_endereco_destino", nullable = false)
    private Endereco destino;

    @Column(name = "id_usuario_cadastro", nullable = false, updatable = false)
    private Long idUsuarioCadastro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_remetente", nullable = false)
    private Parte remetente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_destinatario", nullable = false)
    private Parte destinatario;

    @Enumerated(EnumType.STRING)
    @Column(name = "tomador", nullable = false)
    private Tomador tomador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tomador")
    private Parte parteTomadora;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ItemCarga> itens = new ArrayList<>();

    protected PedidoTransporte() {
    }

    public PedidoTransporte(String numeroPedido, Long idCliente, Long idCd, Long idUsuarioCadastro, DadosPedido dados,
            Endereco origem, Endereco destino, Parte remetente, Parte destinatario, Parte parteTomadora,
            Instant agora) {
        this.numeroPedido = Validacoes.texto(numeroPedido, "Número do pedido");
        this.idCliente = Validacoes.obrigatorio(idCliente, "Cliente");
        this.idCd = Validacoes.obrigatorio(idCd, "Centro de distribuição");
        this.idUsuarioCadastro = Validacoes.obrigatorio(idUsuarioCadastro, "Usuário de cadastro");
        this.dataCriacao = agora;
        aplicar(dados, origem, destino, remetente, destinatario, parteTomadora, agora);
    }

    /** RF-06 / RN-03: só antes de EM_ROTA; depois disso origem, destino e itens ficam bloqueados. */
    public void editar(DadosPedido dados, Endereco origem, Endereco destino, Parte remetente, Parte destinatario,
            Parte parteTomadora, Instant agora) {
        exigirAntesDeEmRota("editado");
        aplicar(dados, origem, destino, remetente, destinatario, parteTomadora, agora);
    }

    private void aplicar(DadosPedido d, Endereco origem, Endereco destino, Parte remetente, Parte destinatario,
            Parte parteTomadora, Instant agora) {
        Validacoes.obrigatorio(d.tipoCarga(), "Tipo de carga");
        Tomador papel = Validacoes.obrigatorio(d.tomador(), "Tomador");
        Validacoes.obrigatorio(d.janelaEntregaInicio(), "Início da janela de entrega");
        Validacoes.obrigatorio(d.janelaEntregaFim(), "Fim da janela de entrega");
        if (!d.janelaEntregaInicio().isBefore(d.janelaEntregaFim())) {
            throw new RegraDeNegocioException("A janela de entrega deve começar antes de terminar");
        }
        if (!d.janelaEntregaFim().isAfter(agora)) {
            throw new RegraDeNegocioException("A janela de entrega deve terminar no futuro");
        }
        boolean exigeParte = papel != Tomador.REMETENTE && papel != Tomador.DESTINATARIO;
        if (exigeParte && parteTomadora == null) {
            throw new RegraDeNegocioException("O tomador " + papel + " exige a parte tomadora");
        }
        if (d.itens() == null || d.itens().isEmpty()) {
            throw new RegraDeNegocioException("O pedido deve ter ao menos um item");
        }
        List<ItemCarga> novos = new ArrayList<>();
        d.itens().forEach(item -> novos.add(new ItemCarga(this, item)));

        this.tipoCarga = d.tipoCarga();
        this.janelaEntregaInicio = d.janelaEntregaInicio();
        this.janelaEntregaFim = d.janelaEntregaFim();
        this.origem = Validacoes.obrigatorio(origem, "Endereço de origem");
        this.destino = Validacoes.obrigatorio(destino, "Endereço de destino");
        this.remetente = Validacoes.obrigatorio(remetente, "Remetente");
        this.destinatario = Validacoes.obrigatorio(destinatario, "Destinatário");
        this.tomador = papel;
        this.parteTomadora = exigeParte ? parteTomadora : null;
        this.itens.clear();
        this.itens.addAll(novos);
        this.pesoTotalKg = novos.stream().map(ItemCarga::getPesoKg).reduce(BigDecimal.ZERO, BigDecimal::add);
        this.volumeTotalM3 = novos.stream().map(ItemCarga::getVolumeM3).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Vincula o pedido a uma viagem. Quem chega depois de outra consolidação recebe conflito (409). */
    public void consolidar() {
        if (status == StatusPedido.CONSOLIDADO || status == StatusPedido.EM_ROTA) {
            throw new ConflitoException("O pedido " + numeroPedido + " já está consolidado em uma viagem");
        }
        transitar(StatusPedido.CONSOLIDADO);
    }

    /** Viagem cancelada antes de iniciar: o pedido volta à fila de consolidação. */
    public void liberarConsolidacao() {
        transitar(StatusPedido.AGUARDANDO_CONSOLIDACAO);
    }

    public void iniciarRota() {
        transitar(StatusPedido.EM_ROTA);
    }

    public void registrarEntrega() {
        transitar(StatusPedido.ENTREGUE);
    }

    public void registrarAvaria() {
        transitar(StatusPedido.AVARIADO);
    }

    public void registrarDevolucao() {
        transitar(StatusPedido.DEVOLVIDO);
    }

    /** RF-06 / RN-09: cancelamento permitido até antes de EM_ROTA. */
    public void cancelar() {
        exigirAntesDeEmRota("cancelado");
        transitar(StatusPedido.CANCELADO);
    }

    private void exigirAntesDeEmRota(String acao) {
        if (status == StatusPedido.EM_ROTA) {
            throw new RegraDeNegocioException("O pedido " + numeroPedido + " está em rota e não pode ser " + acao
                    + ": origem, destino e itens estão bloqueados (RN-03)");
        }
        if (!status.antesDeEmRota()) {
            throw new RegraDeNegocioException("O pedido " + numeroPedido + " está " + status + " e não pode ser "
                    + acao);
        }
    }

    private void transitar(StatusPedido destinoStatus) {
        if (!status.podeIrPara(destinoStatus)) {
            throw new RegraDeNegocioException("Transição de status inválida no pedido " + numeroPedido + ": "
                    + status + " para " + destinoStatus);
        }
        this.status = destinoStatus;
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_pedido", id);
        retrato.put("numero_pedido", numeroPedido);
        retrato.put("tipo_carga", tipoCarga.name());
        retrato.put("peso_total_kg", pesoTotalKg);
        retrato.put("volume_total_m3", volumeTotalM3);
        retrato.put("janela_entrega_inicio", janelaEntregaInicio.toString());
        retrato.put("janela_entrega_fim", janelaEntregaFim.toString());
        retrato.put("status", status.name());
        retrato.put("id_cliente", idCliente);
        retrato.put("id_cd", idCd);
        retrato.put("id_endereco_origem", origem.getId());
        retrato.put("id_endereco_destino", destino.getId());
        retrato.put("itens", itens.size());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getNumeroPedido() {
        return numeroPedido;
    }

    public TipoCarga getTipoCarga() {
        return tipoCarga;
    }

    public BigDecimal getPesoTotalKg() {
        return pesoTotalKg;
    }

    public BigDecimal getVolumeTotalM3() {
        return volumeTotalM3;
    }

    public Instant getJanelaEntregaInicio() {
        return janelaEntregaInicio;
    }

    public Instant getJanelaEntregaFim() {
        return janelaEntregaFim;
    }

    public StatusPedido getStatus() {
        return status;
    }

    public Instant getDataCriacao() {
        return dataCriacao;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public Long getIdCd() {
        return idCd;
    }

    public Endereco getOrigem() {
        return origem;
    }

    public Endereco getDestino() {
        return destino;
    }

    public Long getIdUsuarioCadastro() {
        return idUsuarioCadastro;
    }

    public Parte getRemetente() {
        return remetente;
    }

    public Parte getDestinatario() {
        return destinatario;
    }

    public Tomador getTomador() {
        return tomador;
    }

    public Parte getParteTomadora() {
        return parteTomadora;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }

    public List<ItemCarga> getItens() {
        return itens;
    }
}
