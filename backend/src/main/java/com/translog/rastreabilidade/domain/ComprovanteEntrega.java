package com.translog.rastreabilidade.domain;

import java.time.Instant;

import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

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
import jakarta.persistence.Table;

/** Comprovante (foto, assinatura ou documento) de uma ocorrência; o arquivo fica no armazenamento de arquivos. */
@Entity
@Table(name = "comprovante_entrega")
public class ComprovanteEntrega {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_comprovante")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TipoComprovante tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_arquivo", nullable = false, updatable = false)
    private Arquivo arquivo;

    @Column(name = "nome_recebedor", nullable = false, updatable = false)
    private String nomeRecebedor;

    @Column(name = "documento_recebedor", nullable = false, updatable = false)
    private String documentoRecebedor;

    @Column(name = "data_registro", nullable = false, updatable = false)
    private Instant dataRegistro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ocorrencia", nullable = false, updatable = false)
    private Ocorrencia ocorrencia;

    protected ComprovanteEntrega() {
    }

    ComprovanteEntrega(Ocorrencia ocorrencia, TipoComprovante tipo, Arquivo arquivo, String nomeRecebedor,
            String documentoRecebedor, Instant agora) {
        this.ocorrencia = ocorrencia;
        this.tipo = Validacoes.obrigatorio(tipo, "Tipo do comprovante");
        this.arquivo = Validacoes.obrigatorio(arquivo, "Arquivo do comprovante");
        this.nomeRecebedor = limitado(Validacoes.texto(nomeRecebedor, "Nome do recebedor"), 100, "Nome do recebedor");
        this.documentoRecebedor = limitado(Validacoes.texto(documentoRecebedor, "Documento do recebedor"), 20,
                "Documento do recebedor");
        this.dataRegistro = agora;
    }

    private static String limitado(String valor, int maximo, String campo) {
        if (valor.length() > maximo) {
            throw new RegraDeNegocioException(campo + " excede " + maximo + " caracteres");
        }
        return valor;
    }

    public Long getId() {
        return id;
    }

    public TipoComprovante getTipo() {
        return tipo;
    }

    public Arquivo getArquivo() {
        return arquivo;
    }

    public String getNomeRecebedor() {
        return nomeRecebedor;
    }

    public String getDocumentoRecebedor() {
        return documentoRecebedor;
    }

    public Instant getDataRegistro() {
        return dataRegistro;
    }

    public Ocorrencia getOcorrencia() {
        return ocorrencia;
    }
}
