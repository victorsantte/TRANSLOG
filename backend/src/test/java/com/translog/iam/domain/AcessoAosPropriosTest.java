package com.translog.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.AcessoNegadoException;

class AcessoAosPropriosTest {

    private static final String AMPLA = "MOTORISTA_GERENCIAR";

    private final UsuarioAutenticado motorista = new UsuarioAutenticado(10L, "m@translog.com", Perfis.MOTORISTA,
            Set.of("OCORRENCIA_REGISTRAR"), Set.of(1L));
    private final UsuarioAutenticado coordenador = new UsuarioAutenticado(20L, "c@translog.com", Perfis.OPERACIONAL,
            Set.of(AMPLA), Set.of(1L, 2L));

    @Test
    void motoristaAcessaOsProprioDados() {
        assertThat(AcessoAosProprios.permitido(motorista, 10L, AMPLA)).isTrue();
        assertThatCode(() -> AcessoAosProprios.exigir(motorista, 10L, AMPLA)).doesNotThrowAnyException();
    }

    @Test
    void motoristaNaoAcessaDadosDeOutro() {
        assertThat(AcessoAosProprios.permitido(motorista, 11L, AMPLA)).isFalse();
        assertThatThrownBy(() -> AcessoAosProprios.exigir(motorista, 11L, AMPLA))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void quemTemAPermissaoAmplaAcessaDadosDeQualquerUm() {
        assertThat(AcessoAosProprios.permitido(coordenador, 10L, AMPLA)).isTrue();
    }

    @Test
    void usuarioAutenticadoConheceSuasPermissoesEEstabelecimentos() {
        assertThat(coordenador.possui(AMPLA)).isTrue();
        assertThat(motorista.possui(AMPLA)).isFalse();
        assertThat(coordenador.podeAcessarEstabelecimento(2L)).isTrue();
        assertThat(motorista.podeAcessarEstabelecimento(2L)).isFalse();
    }
}
