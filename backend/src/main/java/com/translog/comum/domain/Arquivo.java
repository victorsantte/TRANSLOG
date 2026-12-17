package com.translog.comum.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Metadados de um arquivo guardado em disco (o binário fica fora do banco). */
@Entity
@Table(name = "arquivo")
public class Arquivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_arquivo")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "chave_armazenamento", nullable = false, updatable = false)
    private String chaveArmazenamento;

    @Column(name = "nome_original", nullable = false)
    private String nomeOriginal;

    @Column(name = "tipo_mime", nullable = false)
    private String tipoMime;

    @Column(name = "tamanho_bytes", nullable = false)
    private long tamanhoBytes;

    @Column(name = "sha256", nullable = false)
    private String sha256;

    @Column(name = "enviado_em", nullable = false)
    private Instant enviadoEm = Instant.now();

    @Column(name = "id_usuario_envio")
    private Long idUsuarioEnvio;

    @Column(name = "conteudo_fiscal", updatable = false)
    private byte[] conteudoFiscal;

    @Column(name = "id_viagem_pdf", updatable = false)
    private Long idViagemPdf;

    public void guardarFiscal(byte[] dados, Long viagemPdf) {
        this.conteudoFiscal = dados;
        this.idViagemPdf = viagemPdf;
    }

    public byte[] getConteudoFiscal() {
        return conteudoFiscal;
    }

    protected Arquivo() {
    }

    public Arquivo(String chaveArmazenamento, String nomeOriginal, String tipoMime, long tamanhoBytes, String sha256,
            Long idUsuarioEnvio) {
        this.chaveArmazenamento = chaveArmazenamento;
        this.nomeOriginal = nomeOriginal;
        this.tipoMime = tipoMime;
        this.tamanhoBytes = tamanhoBytes;
        this.sha256 = sha256;
        this.idUsuarioEnvio = idUsuarioEnvio;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getChaveArmazenamento() {
        return chaveArmazenamento;
    }

    public String getNomeOriginal() {
        return nomeOriginal;
    }

    public String getTipoMime() {
        return tipoMime;
    }

    public long getTamanhoBytes() {
        return tamanhoBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public Instant getEnviadoEm() {
        return enviadoEm;
    }

    public Long getIdUsuarioEnvio() {
        return idUsuarioEnvio;
    }
}
