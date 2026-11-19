package com.translog.iam.domain;

import java.time.Duration;
import java.time.Instant;

import com.translog.comum.domain.RegraDeNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Código de uso único e com expiração para redefinir a senha; só o hash do código é guardado. */
@Entity
@Table(name = "token_redefinicao_senha")
public class TokenRedefinicaoSenha {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_token")
    private Long id;

    @Column(name = "codigo_hash", nullable = false)
    private String codigoHash;

    @Column(name = "data_expiracao", nullable = false)
    private Instant dataExpiracao;

    @Column(name = "utilizado", nullable = false)
    private boolean utilizado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    protected TokenRedefinicaoSenha() {
    }

    public static TokenRedefinicaoSenha emitir(Usuario usuario, String codigoHash, Instant agora, Duration validade) {
        TokenRedefinicaoSenha token = new TokenRedefinicaoSenha();
        token.usuario = usuario;
        token.codigoHash = codigoHash;
        token.dataExpiracao = agora.plus(validade);
        return token;
    }

    public boolean expirado(Instant agora) {
        return !agora.isBefore(dataExpiracao);
    }

    public void utilizar(Instant agora) {
        if (utilizado) {
            throw new RegraDeNegocioException("Código já utilizado");
        }
        if (expirado(agora)) {
            throw new RegraDeNegocioException("Código expirado");
        }
        utilizado = true;
    }

    public Long getId() {
        return id;
    }

    public String getCodigoHash() {
        return codigoHash;
    }

    public Instant getDataExpiracao() {
        return dataExpiracao;
    }

    public boolean isUtilizado() {
        return utilizado;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
