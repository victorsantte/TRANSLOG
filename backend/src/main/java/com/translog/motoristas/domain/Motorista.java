package com.translog.motoristas.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.hibernate.annotations.UpdateTimestamp;

import com.translog.comum.domain.RegraDeNegocioException;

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

/** Motorista próprio ou terceirizado (RF-16, RF-17), vinculado a um usuário do sistema. */
@Entity
@Table(name = "motorista")
public class Motorista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_motorista")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "cpf", nullable = false)
    private String cpf;

    @Column(name = "telefone", nullable = false)
    private String telefone;

    @Column(name = "email", nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_vinculo", nullable = false)
    private TipoVinculo tipoVinculo;

    @Column(name = "empresa_terceirizada")
    private String empresaTerceirizada;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusMotorista status;

    @Column(name = "motivo_inaptidao")
    private String motivoInaptidao;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private Instant dataCadastro;

    @Column(name = "id_usuario", nullable = false)
    private Long idUsuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_regra_jornada")
    private RegraJornada regraJornada;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "motorista", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DocumentoMotorista> documentos = new ArrayList<>();

    protected Motorista() {
    }

    public Motorista(DadosMotorista dados, Long idUsuario, RegraJornada regraJornada, Instant agora) {
        aplicar(dados);
        this.idUsuario = idUsuario;
        this.regraJornada = regraJornada;
        this.status = StatusMotorista.APTO;
        this.ativo = true;
        this.dataCadastro = agora;
    }

    public void atualizar(DadosMotorista dados, RegraJornada regraJornada) {
        aplicar(dados);
        this.regraJornada = regraJornada;
    }

    private void aplicar(DadosMotorista d) {
        if (!Cpf.valido(d.cpf())) {
            throw new RegraDeNegocioException("CPF inválido");
        }
        boolean terceirizado = d.tipoVinculo() == TipoVinculo.TERCEIRIZADO;
        if (terceirizado && (d.empresaTerceirizada() == null || d.empresaTerceirizada().isBlank())) {
            throw new RegraDeNegocioException("Motorista terceirizado exige a empresa terceirizada");
        }
        this.nome = d.nome();
        this.cpf = d.cpf();
        this.telefone = d.telefone();
        this.email = d.email();
        this.tipoVinculo = d.tipoVinculo();
        this.empresaTerceirizada = terceirizado ? d.empresaTerceirizada() : null;
    }

    public void marcarInapto(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new RegraDeNegocioException("A inaptidão exige um motivo");
        }
        this.status = StatusMotorista.INAPTO;
        this.motivoInaptidao = motivo.trim();
    }

    public void marcarApto() {
        this.status = StatusMotorista.APTO;
        this.motivoInaptidao = null;
    }

    public void inativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    public DocumentoMotorista adicionarDocumento(DadosDocumentoMotorista dados, LocalDate hoje) {
        DocumentoMotorista documento = new DocumentoMotorista(this, dados, hoje);
        documentos.add(documento);
        return documento;
    }

    /** Documento do tipo com a maior validade (renovações não apagam o histórico). */
    public Optional<DocumentoMotorista> documentoVigente(TipoDocumentoMotorista tipo) {
        return documentos.stream().filter(d -> d.getTipo() == tipo)
                .max(Comparator.comparing(DocumentoMotorista::getDataValidade));
    }

    /** Rotina diária: recalcula a situação dos documentos; devolve quantos mudaram. */
    public int recalcularDocumentos(LocalDate hoje) {
        return (int) documentos.stream().filter(d -> d.recalcular(hoje)).count();
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_motorista", id);
        retrato.put("nome", nome);
        retrato.put("cpf", cpf);
        retrato.put("telefone", telefone);
        retrato.put("email", email);
        retrato.put("tipo_vinculo", tipoVinculo.name());
        retrato.put("empresa_terceirizada", empresaTerceirizada);
        retrato.put("status", status.name());
        retrato.put("motivo_inaptidao", motivoInaptidao);
        retrato.put("ativo", ativo);
        retrato.put("id_usuario", idUsuario);
        retrato.put("id_regra_jornada", regraJornada.getId());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
    }

    public TipoVinculo getTipoVinculo() {
        return tipoVinculo;
    }

    public String getEmpresaTerceirizada() {
        return empresaTerceirizada;
    }

    public StatusMotorista getStatus() {
        return status;
    }

    public String getMotivoInaptidao() {
        return motivoInaptidao;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public RegraJornada getRegraJornada() {
        return regraJornada;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public long getVersion() {
        return version;
    }

    public List<DocumentoMotorista> getDocumentos() {
        return documentos;
    }
}
