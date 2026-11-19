package com.translog.comum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;


class ComumDomainTest {

    @Test
    void excecoesCarregamAMensagem() {
        assertThat(new AcessoNegadoException("a")).hasMessage("a");
        assertThat(new AutenticacaoException("b")).hasMessage("b");
        assertThat(new ConflitoException("c")).hasMessage("c");
        assertThat(new NaoEncontradoException("d")).hasMessage("d");
        assertThat(new RegraDeNegocioException("e")).hasMessage("e");
    }

    @Test
    void registroDeAuditoriaSubstituiMapasNulosPorVazios() {
        RegistroAuditoria registro = new RegistroAuditoria("usuario", 1L, OperacaoAuditoria.CREATE, null, null, null);

        assertThat(registro.valoresAnteriores()).isEmpty();
        assertThat(registro.valoresNovos()).isEmpty();
    }

    @Test
    void registroDeAuditoriaMantemOsMapasInformados() {
        Map<String, Object> novos = Map.of("nome", "x");

        RegistroAuditoria registro = new RegistroAuditoria("usuario", 1L, OperacaoAuditoria.UPDATE, Map.of(), novos, 5L);

        assertThat(registro.valoresNovos()).isSameAs(novos);
        assertThat(registro.idUsuario()).isEqualTo(5L);
    }

    @Test
    void arquivoGuardaOsMetadados() {
        Arquivo arquivo = new Arquivo("chave", "foto.png", "image/png", 10L, "abc", 3L);

        assertThat(arquivo.getChaveArmazenamento()).isEqualTo("chave");
        assertThat(arquivo.getNomeOriginal()).isEqualTo("foto.png");
        assertThat(arquivo.getTipoMime()).isEqualTo("image/png");
        assertThat(arquivo.getTamanhoBytes()).isEqualTo(10L);
        assertThat(arquivo.getSha256()).isEqualTo("abc");
        assertThat(arquivo.getIdUsuarioEnvio()).isEqualTo(3L);
        assertThat(arquivo.getPublicId()).isNotNull();
        assertThat(arquivo.getEnviadoEm()).isNotNull();
        assertThat(arquivo.getId()).isNull();
        assertThat(new Arquivo().getNomeOriginal()).isNull();
    }
}
