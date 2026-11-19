package com.translog.viagens.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.hibernate.annotations.UpdateTimestamp;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;
import com.translog.viagens.domain.CapacidadeDaViagem.Utilizacao;
import com.translog.viagens.domain.GeradorDeRoteiro.PontoDoRoteiro;
import com.translog.viagens.domain.GeradorDeRoteiro.Roteiro;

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

/**
 * Viagem (RF-09, RF-10): reúne pedidos compatíveis num veículo com motorista e roteiro. As regras RN-04, RN-06 e o
 * ciclo PLANEJADA, EM_ROTA, CONCLUIDA ou CANCELADA ficam aqui, sem Spring e sem banco.
 */
@Entity
@Table(name = "viagem")
public class Viagem {

    public record DadosViagem(Long idVeiculo, Long idMotorista, Long idCdOrigem, Long idUsuarioCriacao,
            Instant dataSaidaPrevista) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_viagem")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "codigo_viagem", nullable = false, updatable = false)
    private String codigoViagem;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusViagem status = StatusViagem.PLANEJADA;

    @Column(name = "distancia_prevista_km", nullable = false)
    private BigDecimal distanciaPrevistaKm;

    @Column(name = "peso_total_kg", nullable = false)
    private BigDecimal pesoTotalKg;

    @Column(name = "volume_total_m3", nullable = false)
    private BigDecimal volumeTotalM3;

    @Column(name = "capacidade_utilizada_pct", nullable = false)
    private BigDecimal capacidadeUtilizadaPct;

    @Column(name = "data_saida_prevista", nullable = false)
    private Instant dataSaidaPrevista;

    @Column(name = "data_inicio_real")
    private Instant dataInicioReal;

    @Column(name = "data_fim_real")
    private Instant dataFimReal;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @Column(name = "id_veiculo", nullable = false, updatable = false)
    private Long idVeiculo;

    @Column(name = "id_motorista", nullable = false, updatable = false)
    private Long idMotorista;

    @Column(name = "id_cd_origem", nullable = false, updatable = false)
    private Long idCdOrigem;

    @Column(name = "id_usuario_criacao", nullable = false, updatable = false)
    private Long idUsuarioCriacao;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "viagem", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ParadaViagem> paradas = new ArrayList<>();

    @OneToMany(mappedBy = "viagem", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<VinculoPedido> vinculos = new ArrayList<>();

    protected Viagem() {
    }

    private Viagem(String codigoViagem, DadosViagem dados, Instant agora) {
        this.codigoViagem = Validacoes.texto(codigoViagem, "Código da viagem");
        this.idVeiculo = Validacoes.obrigatorio(dados.idVeiculo(), "Veículo");
        this.idMotorista = Validacoes.obrigatorio(dados.idMotorista(), "Motorista");
        this.idCdOrigem = Validacoes.obrigatorio(dados.idCdOrigem(), "Centro de distribuição");
        this.idUsuarioCriacao = Validacoes.obrigatorio(dados.idUsuarioCriacao(), "Usuário de criação");
        this.dataSaidaPrevista = Validacoes.obrigatorio(dados.dataSaidaPrevista(), "Data de saída prevista");
        this.dataCriacao = agora;
    }

    /**
     * Monta a viagem PLANEJADA (RF-09): ao menos um pedido, todos do CD de origem, cargas compatíveis (RN-06) e
     * dentro da capacidade do veículo (RN-04). Gera as paradas e a sequência sugerida (RF-10).
     */
    public static Viagem planejar(String codigoViagem, DadosViagem dados, List<CargaDoPedido> cargas, Localizacao cd,
            CapacidadeDoVeiculo capacidade, Instant agora) {
        if (cargas.isEmpty()) {
            throw new RegraDeNegocioException("A viagem exige ao menos um pedido");
        }
        for (CargaDoPedido carga : cargas) {
            if (!Objects.equals(carga.idCd(), dados.idCdOrigem())) {
                throw new RegraDeNegocioException("O pedido " + carga.numero()
                        + " pertence a outro centro de distribuição");
            }
        }
        Viagem viagem = new Viagem(codigoViagem, dados, agora);
        cargas.forEach(carga -> viagem.vinculos.add(new VinculoPedido(viagem, carga.idPedido(), agora)));
        viagem.recalcular(cargas, cd, capacidade);
        return viagem;
    }

    /**
     * Recalcula totais, capacidade utilizada e roteiro a partir dos pedidos ativos (RN-09 e edição de pedido
     * consolidado). A ordem manual é descartada: o roteiro volta a ser a sugestão do sistema.
     */
    public void recalcular(List<CargaDoPedido> cargas, Localizacao cd, CapacidadeDoVeiculo capacidade) {
        exigirStatus("recalculada", StatusViagem.PLANEJADA);
        CompatibilidadeDeCargas.verificar(cargas);
        Utilizacao uso = CapacidadeDaViagem.verificar(cargas, capacidade);
        Roteiro roteiro = GeradorDeRoteiro.sugerir(cd, cargas, dataSaidaPrevista);

        vinculos.forEach(vinculo -> vinculo.vincularParada(null));
        paradas.clear();
        roteiro.paradas().forEach(p -> paradas.add(new ParadaViagem(this, p.tipo(), p.local().idEndereco(),
                p.sequencia(), p.chegadaPrevista())));
        Map<Long, CargaDoPedido> porPedido = cargas.stream()
                .collect(Collectors.toMap(CargaDoPedido::idPedido, Function.identity()));
        for (VinculoPedido vinculo : vinculos) {
            if (vinculo.isAtivo()) {
                Long destino = porPedido.get(vinculo.getIdPedido()).destino().idEndereco();
                paradas.stream().filter(p -> p.getTipo() == TipoParada.ENTREGA && p.getIdEndereco().equals(destino))
                        .findFirst().ifPresent(vinculo::vincularParada);
            }
        }
        this.pesoTotalKg = uso.pesoKg();
        this.volumeTotalM3 = uso.volumeM3();
        this.capacidadeUtilizadaPct = uso.percentual();
        this.distanciaPrevistaKm = roteiro.distanciaKm();
    }

    /** RN-09: o pedido cancelado deixa a viagem; depois disso chame {@link #recalcular}. */
    public void removerPedido(Long idPedido) {
        exigirStatus("alterada", StatusViagem.PLANEJADA);
        VinculoPedido vinculo = vinculos.stream().filter(v -> v.isAtivo() && v.getIdPedido().equals(idPedido))
                .findFirst().orElseThrow(() -> new RegraDeNegocioException("O pedido não está nesta viagem"));
        vinculo.desativar();
    }

    /**
     * RF-10 / D8: o usuário reordena as paradas pendentes. A lista deve conter exatamente todas elas; a ordem fica
     * em {@code sequencia} (a sugerida é preservada) e distância e horários são recalculados.
     */
    public void reordenar(List<Long> idsNaOrdem, List<CargaDoPedido> cargas, Localizacao cd) {
        exigirStatus("reordenada", StatusViagem.PLANEJADA);
        Map<Long, ParadaViagem> pendentes = new LinkedHashMap<>();
        paradas.stream().filter(ParadaViagem::pendente).forEach(p -> pendentes.put(p.getId(), p));
        if (idsNaOrdem.size() != pendentes.size() || !pendentes.keySet().equals(new HashSet<>(idsNaOrdem))) {
            throw new RegraDeNegocioException("A nova ordem deve conter exatamente as paradas pendentes da viagem, "
                    + "sem repetição");
        }
        Map<Long, Localizacao> locais = new LinkedHashMap<>();
        cargas.forEach(c -> {
            locais.put(c.origem().idEndereco(), c.origem());
            locais.put(c.destino().idEndereco(), c.destino());
        });
        List<ParadaViagem> ordenadas = idsNaOrdem.stream().map(pendentes::get).toList();
        List<PontoDoRoteiro> pontos = ordenadas.stream()
                .map(p -> new PontoDoRoteiro(p.getTipo(), locais.get(p.getIdEndereco()))).toList();
        Roteiro roteiro = GeradorDeRoteiro.cronometrar(cd, pontos, dataSaidaPrevista);
        for (int i = 0; i < ordenadas.size(); i++) {
            ordenadas.get(i).definir(i + 1, roteiro.paradas().get(i).chegadaPrevista());
        }
        this.distanciaPrevistaKm = roteiro.distanciaKm();
    }

    /** RN-07 e RN-14 são verificadas antes, pelo serviço; aqui ficam o estado e a ordem final das paradas. */
    public void iniciar(Instant agora) {
        exigirStatus("iniciada", StatusViagem.PLANEJADA);
        if (idsPedidosAtivos().isEmpty()) {
            throw new RegraDeNegocioException("A viagem não tem pedidos ativos e não pode ser iniciada");
        }
        paradas.stream().filter(ParadaViagem::pendente).forEach(ParadaViagem::aceitarSugestao);
        this.status = StatusViagem.EM_ROTA;
        this.dataInicioReal = agora;
    }

    /** RN-05 e RN-08 são verificadas antes, pelo serviço (FechamentoDeViagem). */
    public void concluir(Instant agora) {
        exigirStatus("finalizada", StatusViagem.EM_ROTA);
        this.status = StatusViagem.CONCLUIDA;
        this.dataFimReal = agora;
    }

    /** Cancelamento só enquanto PLANEJADA: paradas e vínculos são encerrados e os pedidos voltam à fila. */
    public void cancelar() {
        exigirStatus("cancelada", StatusViagem.PLANEJADA);
        paradas.forEach(ParadaViagem::cancelar);
        vinculos.forEach(VinculoPedido::desativar);
        this.status = StatusViagem.CANCELADA;
    }

    public Set<Long> idsPedidosAtivos() {
        return vinculos.stream().filter(VinculoPedido::isAtivo).map(VinculoPedido::getIdPedido)
                .collect(Collectors.toSet());
    }

    /** Km a somar ao hodômetro do veículo ao concluir: a distância prevista arredondada. */
    public int kmPrevistoArredondado() {
        return distanciaPrevistaKm.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    public List<ParadaViagem> paradasEmOrdem() {
        return paradas.stream().sorted(Comparator.comparingInt(ParadaViagem::sequenciaEfetiva)).toList();
    }

    private void exigirStatus(String acao, StatusViagem esperado) {
        if (status != esperado) {
            throw new RegraDeNegocioException("A viagem " + codigoViagem + " está " + status
                    + " e não pode ser " + acao + " (exige " + esperado + ")");
        }
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_viagem", id);
        retrato.put("codigo_viagem", codigoViagem);
        retrato.put("status", status.name());
        retrato.put("id_veiculo", idVeiculo);
        retrato.put("id_motorista", idMotorista);
        retrato.put("id_cd_origem", idCdOrigem);
        retrato.put("peso_total_kg", pesoTotalKg);
        retrato.put("volume_total_m3", volumeTotalM3);
        retrato.put("capacidade_utilizada_pct", capacidadeUtilizadaPct);
        retrato.put("distancia_prevista_km", distanciaPrevistaKm);
        retrato.put("pedidos", idsPedidosAtivos().stream().sorted().toList());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getCodigoViagem() {
        return codigoViagem;
    }

    public StatusViagem getStatus() {
        return status;
    }

    public BigDecimal getDistanciaPrevistaKm() {
        return distanciaPrevistaKm;
    }

    public BigDecimal getPesoTotalKg() {
        return pesoTotalKg;
    }

    public BigDecimal getVolumeTotalM3() {
        return volumeTotalM3;
    }

    public BigDecimal getCapacidadeUtilizadaPct() {
        return capacidadeUtilizadaPct;
    }

    public Instant getDataSaidaPrevista() {
        return dataSaidaPrevista;
    }

    public Instant getDataInicioReal() {
        return dataInicioReal;
    }

    public Instant getDataFimReal() {
        return dataFimReal;
    }

    public Instant getDataCriacao() {
        return dataCriacao;
    }

    public Long getIdVeiculo() {
        return idVeiculo;
    }

    public Long getIdMotorista() {
        return idMotorista;
    }

    public Long getIdCdOrigem() {
        return idCdOrigem;
    }

    public Long getIdUsuarioCriacao() {
        return idUsuarioCriacao;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }

    public List<ParadaViagem> getParadas() {
        return paradas;
    }

    public List<VinculoPedido> getVinculos() {
        return vinculos;
    }
}
