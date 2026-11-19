package com.translog.comercial.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.translog.comercial.domain.ContatoCliente.DadosContato;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "cliente_embarcador")
public class ClienteEmbarcador {

    public record DadosCliente(String razaoSocial, String nomeFantasia, String cnpj, String email, String telefone,
            boolean ativo) {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cliente")
    private Long id;

    @Column(name = "razao_social", nullable = false)
    private String razaoSocial;

    @Column(name = "nome_fantasia", nullable = false)
    private String nomeFantasia;

    @Column(name = "cnpj", nullable = false)
    private String cnpj;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "telefone", nullable = false)
    private String telefone;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    @Column(name = "data_cadastro", nullable = false, updatable = false)
    private Instant dataCadastro;

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ContatoCliente> contatos = new ArrayList<>();

    @OneToMany(mappedBy = "cliente", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ContratoCliente> contratos = new ArrayList<>();

    protected ClienteEmbarcador() {
    }

    public ClienteEmbarcador(DadosCliente dados, Instant agora) {
        aplicar(dados);
        this.dataCadastro = agora;
    }

    public void atualizar(DadosCliente dados) {
        aplicar(dados);
    }

    private void aplicar(DadosCliente d) {
        String cnpjNormalizado = d.cnpj().trim().toUpperCase(Locale.ROOT);
        if (!cnpjNormalizado.matches("[0-9A-Z]{12}[0-9]{2}")) {
            throw new RegraDeNegocioException("CNPJ inválido: use 12 caracteres alfanuméricos e 2 dígitos");
        }
        this.razaoSocial = d.razaoSocial();
        this.nomeFantasia = d.nomeFantasia();
        this.cnpj = cnpjNormalizado;
        this.email = d.email();
        this.telefone = d.telefone();
        this.ativo = d.ativo();
    }

    public void substituirContatos(List<DadosContato> novos) {
        contatos.clear();
        novos.forEach(dados -> contatos.add(new ContatoCliente(dados, this)));
    }

    public void adicionarContrato(ContratoCliente contrato) {
        contrato.vincular(this);
        contratos.add(contrato);
    }

    public ContratoCliente buscarContrato(Long idContrato) {
        return contratos.stream().filter(c -> idContrato.equals(c.getId())).findFirst()
                .orElseThrow(() -> new NaoEncontradoException("Contrato não encontrado para este cliente"));
    }

    /** RF-03: o cliente só é salvo com ao menos uma tabela de frete válida (ativa, com regras). */
    public void validarParaSalvar() {
        boolean temTabela = contratos.stream().flatMap(c -> c.getTabelas().stream()).anyMatch(TabelaFrete::isAtiva);
        if (!temTabela) {
            throw new RegraDeNegocioException("O cliente precisa de ao menos uma tabela de frete válida e ativa");
        }
    }

    /** Tabelas de frete em vigor na data: contrato ativo e dentro do prazo, tabela ativa e vigente. */
    public List<TabelaFrete> tabelasVigentes(LocalDate data) {
        return contratos.stream().filter(c -> c.vigenteEm(data)).flatMap(c -> c.getTabelas().stream())
                .filter(t -> t.vigenteEm(data)).toList();
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_cliente", id);
        retrato.put("razao_social", razaoSocial);
        retrato.put("nome_fantasia", nomeFantasia);
        retrato.put("cnpj", cnpj);
        retrato.put("email", email);
        retrato.put("telefone", telefone);
        retrato.put("ativo", ativo);
        retrato.put("contatos", contatos.stream().map(ContatoCliente::snapshot).toList());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getRazaoSocial() {
        return razaoSocial;
    }

    public String getNomeFantasia() {
        return nomeFantasia;
    }

    public String getCnpj() {
        return cnpj;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }

    public List<ContatoCliente> getContatos() {
        return contatos;
    }

    public List<ContratoCliente> getContratos() {
        return contratos;
    }
}
