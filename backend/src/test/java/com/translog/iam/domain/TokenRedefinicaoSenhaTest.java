package com.translog.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;

class TokenRedefinicaoSenhaTest {

    private static final Instant AGORA = Instant.parse("2026-11-18T12:00:00Z");
    private static final Duration VALIDADE = Duration.ofMinutes(15);

    private final Usuario usuario = Usuario.novo("Ana", "ana@translog.com", "11", "hash",
            new Perfil("Motorista", "Motorista"), new Setor("Frota", "Frota"), Set.of(), AGORA);

    private TokenRedefinicaoSenha emitir() {
        return TokenRedefinicaoSenha.emitir(usuario, "hash-do-codigo", AGORA, VALIDADE);
    }

    @Test
    void emiteTokenValidoPorQuinzeMinutosSemGuardarOCodigoEmClaro() {
        TokenRedefinicaoSenha token = emitir();

        assertThat(token.getCodigoHash()).isEqualTo("hash-do-codigo");
        assertThat(token.getDataExpiracao()).isEqualTo(AGORA.plus(VALIDADE));
        assertThat(token.isUtilizado()).isFalse();
        assertThat(token.getUsuario()).isSameAs(usuario);
        assertThat(token.getId()).isNull();
    }

    @Test
    void expiraNoInstanteLimite() {
        TokenRedefinicaoSenha token = emitir();

        assertThat(token.expirado(AGORA.plus(VALIDADE).minusSeconds(1))).isFalse();
        assertThat(token.expirado(AGORA.plus(VALIDADE))).isTrue();
    }

    @Test
    void utilizarDentroDoPrazoMarcaComoUtilizado() {
        TokenRedefinicaoSenha token = emitir();

        token.utilizar(AGORA.plusSeconds(60));

        assertThat(token.isUtilizado()).isTrue();
    }

    @Test
    void codigoExpiradoNaoPodeSerUtilizado() {
        TokenRedefinicaoSenha token = emitir();

        assertThatThrownBy(() -> token.utilizar(AGORA.plus(VALIDADE).plusSeconds(1)))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Código expirado");
        assertThat(token.isUtilizado()).isFalse();
    }

    @Test
    void codigoSoPodeSerUtilizadoUmaVez() {
        TokenRedefinicaoSenha token = emitir();
        token.utilizar(AGORA);

        assertThatThrownBy(() -> token.utilizar(AGORA))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Código já utilizado");
    }

    @Test
    void construtorDoJpaCriaInstanciaVazia() {
        assertThat(new TokenRedefinicaoSenha().getId()).isNull();
    }
}
