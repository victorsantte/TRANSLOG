package com.translog.comum.application;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.infrastructure.ArquivoRepository;

/** Armazenamento simples em disco; os metadados (nome, MIME, tamanho, SHA-256) ficam na tabela arquivo. */
@Service
public class ArmazenamentoArquivos {

    private static final int TAMANHO_MAXIMO_NOME = 255;

    private final ArquivoRepository arquivos;
    private final Path diretorio;

    public ArmazenamentoArquivos(ArquivoRepository arquivos,
            @Value("${translog.armazenamento.diretorio:storage}") Path diretorio) {
        this.arquivos = arquivos;
        this.diretorio = diretorio.toAbsolutePath().normalize();
    }

    @Transactional
    public Arquivo armazenar(InputStream conteudo, String nomeOriginal, String tipoMime, Long idUsuarioEnvio) {
        String chave = UUID.randomUUID().toString();
        Path destino = diretorio.resolve(chave);
        try {
            Files.createDirectories(diretorio);
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            long tamanho;
            try (DigestInputStream lendo = new DigestInputStream(conteudo, sha256)) {
                tamanho = Files.copy(lendo, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            if (tamanho == 0) {
                throw new RegraDeNegocioException("Arquivo vazio");
            }
            Arquivo arquivo = new Arquivo(chave, limitar(nomeOriginal), tipoMime, tamanho,
                    HexFormat.of().formatHex(sha256.digest()), idUsuarioEnvio);
            return arquivos.save(arquivo);
        } catch (IOException e) {
            apagar(destino);
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        } catch (RuntimeException e) {
            apagar(destino);
            throw e;
        }
    }

    @Transactional
    public Arquivo guardarFiscal(byte[] dados, String nome, Long usuario, Long viagemPdf) {
        if (dados.length == 0 || dados.length > 10 * 1024 * 1024) {
            throw new RegraDeNegocioException("Envie um arquivo de até 10 MB e não vazio.");
        }
        try {
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
            String mime = viagemPdf == null ? "application/xml" : "application/pdf";
            Arquivo arquivo = new Arquivo(UUID.randomUUID().toString(), limitar(nome), mime, dados.length, hash, usuario);
            arquivo.guardarFiscal(dados, viagemPdf);
            return arquivos.save(arquivo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public InputStream abrir(UUID publicId) {
        Arquivo arquivo = arquivos.findByPublicId(publicId)
                .orElseThrow(() -> new NaoEncontradoException("Arquivo não encontrado"));
        return conteudo(arquivo);
    }

    public InputStream abrir(Long id) {
        Arquivo arquivo = arquivos.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Arquivo não encontrado"));
        return conteudo(arquivo);
    }

    private InputStream conteudo(Arquivo arquivo) {
        if (arquivo.getConteudoFiscal() != null) {
            return new java.io.ByteArrayInputStream(arquivo.getConteudoFiscal());
        }
        try {
            return Files.newInputStream(diretorio.resolve(arquivo.getChaveArmazenamento()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String limitar(String nome) {
        return nome.length() <= TAMANHO_MAXIMO_NOME ? nome : nome.substring(0, TAMANHO_MAXIMO_NOME);
    }

    private static void apagar(Path caminho) {
        try {
            Files.deleteIfExists(caminho);
        } catch (IOException ignorado) {
            // melhor esforço: o arquivo órfão não afeta o banco
        }
    }
}
