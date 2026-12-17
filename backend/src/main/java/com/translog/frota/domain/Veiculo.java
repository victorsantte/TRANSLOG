package com.translog.frota.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.UpdateTimestamp;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.frota.domain.ApoliceSeguro.DadosApolice;
import com.translog.frota.domain.PlanoManutencao.DadosPlano;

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

/** Veículo da frota (RF-12, RF-13) e suas regras de status e bloqueio (RN-10, RN-11). */
@Entity
@Table(name = "veiculo")
public class Veiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_veiculo")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "placa", nullable = false)
    private String placa;

    @Column(name = "renavam", nullable = false)
    private String renavam;

    @Column(name = "chassi", nullable = false)
    private String chassi;

    @Column(name = "marca", nullable = false)
    private String marca;

    @Column(name = "modelo", nullable = false)
    private String modelo;

    @Column(name = "ano_fabricacao", nullable = false)
    private int anoFabricacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoVeiculo tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_frota", nullable = false)
    private OrigemFrota origemFrota;

    @Column(name = "capacidade_max_kg", nullable = false)
    private BigDecimal capacidadeMaxKg;

    @Column(name = "capacidade_max_m3", nullable = false)
    private BigDecimal capacidadeMaxM3;

    @Column(name = "km_atual", nullable = false)
    private int kmAtual;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusVeiculo status;

    @Column(name = "motivo_bloqueio")
    private String motivoBloqueio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_veiculo_acoplado")
    private Veiculo veiculoAcoplado;

    @Column(name = "tara_kg")
    private Integer taraKg;

    @Column(name = "uf_licenciamento")
    private String ufLicenciamento;

    @Column(name = "tipo_rodado")
    private String tipoRodado;

    @Column(name = "tipo_carroceria")
    private String tipoCarroceria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_proprietario")
    private ProprietarioVeiculo proprietario;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "veiculo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DocumentoVeiculo> documentos = new ArrayList<>();

    @OneToMany(mappedBy = "veiculo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ApoliceSeguro> apolices = new ArrayList<>();

    @OneToMany(mappedBy = "veiculo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<PlanoManutencao> planos = new ArrayList<>();

    protected Veiculo() {
    }

    public Veiculo(DadosVeiculo dados, ProprietarioVeiculo proprietario, Veiculo acoplado) {
        aplicar(dados, proprietario, acoplado);
        this.status = StatusVeiculo.DISPONIVEL;
    }

    public void atualizar(DadosVeiculo dados, ProprietarioVeiculo proprietario, Veiculo acoplado) {
        aplicar(dados, proprietario, acoplado);
    }

    public void editarFiscal(Integer tara, String rodado, String carroceria, String rntrc, long versao) {
        if (getVersion() != versao) throw new RegraDeNegocioException("Reabra o veículo para atualizar os dados.");
        if (tara != null && tara <= 0) throw new RegraDeNegocioException("Tara inválida");
        if (rntrc != null && proprietario == null) throw new RegraDeNegocioException("Veículo sem proprietário vinculado");
        if (rntrc != null) proprietario.alterarRntrc(rntrc);
        taraKg = tara;
        tipoRodado = rodado;
        tipoCarroceria = carroceria;
    }

    private void aplicar(DadosVeiculo d, ProprietarioVeiculo proprietario, Veiculo acoplado) {
        if (!d.placa().matches("[A-Z]{3}[0-9][A-Z0-9][0-9]{2}")) {
            throw new RegraDeNegocioException("Placa inválida (use o padrão antigo ou Mercosul)");
        }
        if (d.capacidadeMaxKg().signum() <= 0 || d.capacidadeMaxM3().signum() <= 0) {
            throw new RegraDeNegocioException("As capacidades máximas devem ser maiores que zero");
        }
        if (d.kmAtual() < 0) {
            throw new RegraDeNegocioException("A quilometragem não pode ser negativa");
        }
        if (d.taraKg() != null && d.taraKg() <= 0) {
            throw new RegraDeNegocioException("A tara deve ser maior que zero");
        }
        if (d.origemFrota() == OrigemFrota.TERCEIRIZADA && proprietario == null) {
            throw new RegraDeNegocioException("Veículo terceirizado exige o proprietário");
        }
        if (acoplado == this) {
            throw new RegraDeNegocioException("O veículo não pode ser acoplado a si mesmo");
        }
        this.placa = d.placa();
        this.renavam = d.renavam();
        this.chassi = d.chassi();
        this.marca = d.marca();
        this.modelo = d.modelo();
        this.anoFabricacao = d.anoFabricacao();
        this.tipo = d.tipo();
        this.origemFrota = d.origemFrota();
        this.capacidadeMaxKg = d.capacidadeMaxKg();
        this.capacidadeMaxM3 = d.capacidadeMaxM3();
        this.kmAtual = d.kmAtual();
        this.taraKg = d.taraKg();
        this.ufLicenciamento = d.ufLicenciamento();
        this.tipoRodado = d.tipoRodado();
        this.tipoCarroceria = d.tipoCarroceria();
        this.proprietario = proprietario;
        this.veiculoAcoplado = acoplado;
    }

    public void atualizarKm(int novoKm) {
        if (novoKm < kmAtual) {
            throw new RegraDeNegocioException("A quilometragem não pode diminuir (atual: " + kmAtual + ")");
        }
        this.kmAtual = novoKm;
    }

    /** Início da viagem: só um veículo DISPONIVEL sai para a estrada. */
    public void iniciarViagem() {
        if (status != StatusVeiculo.DISPONIVEL) {
            throw new RegraDeNegocioException("O veículo " + placa + " está " + status + " e não pode iniciar viagem");
        }
        this.status = StatusVeiculo.EM_VIAGEM;
    }

    /** Fim da viagem: o veículo volta a DISPONIVEL e o hodômetro soma os km percorridos. */
    public void concluirViagem(int kmPercorridos) {
        if (status != StatusVeiculo.EM_VIAGEM) {
            throw new RegraDeNegocioException("O veículo " + placa + " não está em viagem");
        }
        if (kmPercorridos < 0) {
            throw new RegraDeNegocioException("Os km percorridos não podem ser negativos");
        }
        this.kmAtual += kmPercorridos;
        this.status = StatusVeiculo.DISPONIVEL;
    }

    /** Bloqueio manual: exige motivo (RF-12). */
    public void bloquear(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new RegraDeNegocioException("O bloqueio do veículo exige um motivo");
        }
        if (status == StatusVeiculo.INATIVO) {
            throw new RegraDeNegocioException("Veículo inativo não pode ser bloqueado");
        }
        this.status = StatusVeiculo.BLOQUEADO;
        this.motivoBloqueio = motivo.trim();
    }

    /** Defeito crítico em OS bloqueia o veículo na hora (RF-12); veículo inativo permanece inativo. */
    public void registrarDefeitoCritico(String motivo) {
        if (status != StatusVeiculo.INATIVO) {
            bloquear(motivo);
        }
    }

    /** RN-11: o bloqueio não é removido enquanto houver OS aberta e não concluída. */
    public void liberar(boolean temOrdemServicoAberta) {
        if (status != StatusVeiculo.BLOQUEADO) {
            throw new RegraDeNegocioException("O veículo não está bloqueado");
        }
        if (temOrdemServicoAberta) {
            throw new RegraDeNegocioException("Há ordem de serviço aberta: o bloqueio não pode ser removido");
        }
        this.status = StatusVeiculo.DISPONIVEL;
        this.motivoBloqueio = null;
    }

    public void inativar() {
        if (status == StatusVeiculo.EM_VIAGEM) {
            throw new RegraDeNegocioException("Veículo em viagem não pode ser inativado");
        }
        this.status = StatusVeiculo.INATIVO;
        this.motivoBloqueio = null;
    }

    public void reativar() {
        if (status != StatusVeiculo.INATIVO) {
            throw new RegraDeNegocioException("O veículo não está inativo");
        }
        this.status = StatusVeiculo.DISPONIVEL;
    }

    /** Abertura de OS comum: veículo disponível vai para a oficina. */
    public void iniciarManutencao() {
        if (status == StatusVeiculo.DISPONIVEL) {
            this.status = StatusVeiculo.MANUTENCAO;
        }
    }

    /** Fim da OS: o veículo em manutenção volta a disponível se não restar outra OS aberta. */
    public void finalizarManutencao(boolean existeOutraOrdemAberta) {
        if (status == StatusVeiculo.MANUTENCAO && !existeOutraOrdemAberta) {
            this.status = StatusVeiculo.DISPONIVEL;
        }
    }

    /** Inclui o documento ou atualiza o vencimento se já existir o mesmo tipo e exercício. */
    public DocumentoVeiculo registrarDocumento(TipoDocumentoVeiculo tipo, int exercicio, LocalDate vencimento,
            LocalDate hoje) {
        for (DocumentoVeiculo existente : documentos) {
            if (existente.corresponde(tipo, exercicio)) {
                existente.atualizarVencimento(vencimento, hoje);
                return existente;
            }
        }
        DocumentoVeiculo novo = new DocumentoVeiculo(this, tipo, exercicio, vencimento, hoje);
        documentos.add(novo);
        return novo;
    }

    public ApoliceSeguro adicionarApolice(DadosApolice dados) {
        ApoliceSeguro apolice = new ApoliceSeguro(this, dados);
        apolices.add(apolice);
        return apolice;
    }

    public PlanoManutencao adicionarPlano(DadosPlano dados, LocalDate hoje) {
        PlanoManutencao plano = new PlanoManutencao(this, dados, hoje);
        planos.add(plano);
        return plano;
    }

    /** Rotina diária: recalcula a situação dos documentos; devolve quantos mudaram. */
    public int recalcularDocumentos(LocalDate hoje) {
        return (int) documentos.stream().filter(d -> d.recalcular(hoje)).count();
    }

    /** Rotina diária: recalcula o status dos planos; devolve quantos mudaram. */
    public int recalcularPlanos(LocalDate hoje) {
        return (int) planos.stream().filter(p -> p.recalcular(hoje)).count();
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_veiculo", id);
        retrato.put("placa", placa);
        retrato.put("renavam", renavam);
        retrato.put("chassi", chassi);
        retrato.put("marca", marca);
        retrato.put("modelo", modelo);
        retrato.put("ano_fabricacao", anoFabricacao);
        retrato.put("tipo", tipo.name());
        retrato.put("origem_frota", origemFrota.name());
        retrato.put("capacidade_max_kg", capacidadeMaxKg);
        retrato.put("capacidade_max_m3", capacidadeMaxM3);
        retrato.put("km_atual", kmAtual);
        retrato.put("status", status.name());
        retrato.put("motivo_bloqueio", motivoBloqueio);
        retrato.put("tara_kg", taraKg);
        retrato.put("tipo_rodado", tipoRodado);
        retrato.put("tipo_carroceria", tipoCarroceria);
        retrato.put("rntrc", proprietario == null ? null : proprietario.getRntrc());
        retrato.put("id_proprietario", proprietario == null ? null : proprietario.getId());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getPlaca() {
        return placa;
    }

    public String getRenavam() {
        return renavam;
    }

    public String getChassi() {
        return chassi;
    }

    public String getMarca() {
        return marca;
    }

    public String getModelo() {
        return modelo;
    }

    public int getAnoFabricacao() {
        return anoFabricacao;
    }

    public TipoVeiculo getTipo() {
        return tipo;
    }

    public OrigemFrota getOrigemFrota() {
        return origemFrota;
    }

    public BigDecimal getCapacidadeMaxKg() {
        return capacidadeMaxKg;
    }

    public BigDecimal getCapacidadeMaxM3() {
        return capacidadeMaxM3;
    }

    public int getKmAtual() {
        return kmAtual;
    }

    public StatusVeiculo getStatus() {
        return status;
    }

    public String getMotivoBloqueio() {
        return motivoBloqueio;
    }

    public Veiculo getVeiculoAcoplado() {
        return veiculoAcoplado;
    }

    public Integer getTaraKg() {
        return taraKg;
    }

    public String getUfLicenciamento() {
        return ufLicenciamento;
    }

    public String getTipoRodado() {
        return tipoRodado;
    }

    public String getTipoCarroceria() {
        return tipoCarroceria;
    }

    public ProprietarioVeiculo getProprietario() {
        return proprietario;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }

    public List<DocumentoVeiculo> getDocumentos() {
        return documentos;
    }

    public List<ApoliceSeguro> getApolices() {
        return apolices;
    }

    public List<PlanoManutencao> getPlanos() {
        return planos;
    }
}
