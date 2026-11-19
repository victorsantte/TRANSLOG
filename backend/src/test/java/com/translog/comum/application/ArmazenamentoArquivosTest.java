package com.translog.comum.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.infrastructure.ArquivoRepository;

class ArmazenamentoArquivosTest {

    private final ArquivoRepository repositorio = mock(ArquivoRepository.class);

    @TempDir
    Path diretorio;

    private ArmazenamentoArquivos armazenamento;

    @BeforeEach
    void preparar() {
        armazenamento = new ArmazenamentoArquivos(repositorio, diretorio);
        when(repositorio.save(any(Arquivo.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static ByteArrayInputStream bytes(String texto) {
        return new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void gravaEmDiscoERegistraNomeMimeTamanhoESha256() throws IOException {
        Arquivo arquivo = armazenamento.armazenar(bytes("abc"), "texto.txt", "text/plain", 7L);

        assertThat(arquivo.getNomeOriginal()).isEqualTo("texto.txt");
        assertThat(arquivo.getTipoMime()).isEqualTo("text/plain");
        assertThat(arquivo.getTamanhoBytes()).isEqualTo(3);
        assertThat(arquivo.getSha256()).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(arquivo.getIdUsuarioEnvio()).isEqualTo(7L);
        assertThat(Files.readString(diretorio.resolve(arquivo.getChaveArmazenamento()))).isEqualTo("abc");
    }

    @Test
    void recusaArquivoVazioENaoDeixaResiduo() throws IOException {
        assertThatThrownBy(() -> armazenamento.armazenar(bytes(""), "vazio.txt", "text/plain", null))
                .isInstanceOf(RegraDeNegocioException.class);

        try (Stream<Path> restos = Files.list(diretorio)) {
            assertThat(restos).isEmpty();
        }
    }

    @Test
    void limitaONomeOriginalA255Caracteres() {
        Arquivo arquivo = armazenamento.armazenar(bytes("x"), "n".repeat(300), "text/plain", null);

        assertThat(arquivo.getNomeOriginal()).hasSize(255);
    }

    @Test
    void abreOConteudoPeloPublicId() throws IOException {
        Arquivo arquivo = armazenamento.armazenar(bytes("conteudo"), "a.txt", "text/plain", null);
        when(repositorio.findByPublicId(arquivo.getPublicId())).thenReturn(Optional.of(arquivo));

        try (var conteudo = armazenamento.abrir(arquivo.getPublicId())) {
            assertThat(new String(conteudo.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("conteudo");
        }
    }

    @Test
    void arquivoDesconhecidoNaoEEncontrado() {
        UUID desconhecido = UUID.randomUUID();
        when(repositorio.findByPublicId(desconhecido)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> armazenamento.abrir(desconhecido)).isInstanceOf(NaoEncontradoException.class);
    }
}
