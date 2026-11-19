package com.translog.iam.domain;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @Column(name = "nome", nullable = false)
    private String nome;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "telefone", nullable = false)
    private String telefone;

    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private Instant dataCriacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_perfil")
    private Perfil perfil;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_setor")
    private Setor setor;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "usuario_estabelecimento",
            joinColumns = @JoinColumn(name = "id_usuario"),
            inverseJoinColumns = @JoinColumn(name = "id_estabelecimento"))
    private Set<Estabelecimento> estabelecimentos = new HashSet<>();

    protected Usuario() {
    }

    public static Usuario novo(String nome, String email, String telefone, String senhaHash, Perfil perfil,
            Setor setor, Set<Estabelecimento> estabelecimentos, Instant agora) {
        Usuario usuario = new Usuario();
        usuario.nome = nome;
        usuario.email = normalizarEmail(email);
        usuario.telefone = telefone;
        usuario.senhaHash = senhaHash;
        usuario.ativo = true;
        usuario.dataCriacao = agora;
        usuario.perfil = perfil;
        usuario.setor = setor;
        usuario.estabelecimentos = new HashSet<>(estabelecimentos);
        return usuario;
    }

    public static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean podeAutenticar() {
        return ativo;
    }

    /** RN-01: contas são inativadas, nunca excluídas. */
    public void inativar() {
        if (!ativo) {
            throw new RegraDeNegocioException("Usuário já está inativo");
        }
        ativo = false;
    }

    public void atualizarCadastro(String nome, String email, String telefone, Perfil perfil, Setor setor,
            Set<Estabelecimento> estabelecimentos) {
        this.nome = nome;
        atualizarContato(email, telefone);
        this.perfil = perfil;
        this.setor = setor;
        this.estabelecimentos = new HashSet<>(estabelecimentos);
    }

    /** RF-02: o próprio usuário altera e-mail e telefone. */
    public void atualizarContato(String email, String telefone) {
        this.email = normalizarEmail(email);
        this.telefone = telefone;
    }

    public void trocarSenhaHash(String novoHash) {
        this.senhaHash = novoHash;
    }

    /** Retrato para a auditoria; o sanitizador mascara o senha_hash. */
    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_usuario", id);
        retrato.put("nome", nome);
        retrato.put("email", email);
        retrato.put("telefone", telefone);
        retrato.put("senha_hash", senhaHash);
        retrato.put("ativo", ativo);
        retrato.put("id_perfil", perfil.getId());
        retrato.put("id_setor", setor.getId());
        retrato.put("estabelecimentos", estabelecimentos.stream().map(Estabelecimento::getId)
                .sorted(Comparator.nullsFirst(Comparator.naturalOrder())).toList());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getDataCriacao() {
        return dataCriacao;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public Setor getSetor() {
        return setor;
    }

    public Set<Estabelecimento> getEstabelecimentos() {
        return estabelecimentos;
    }
}
