package com.translog.comum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class AptidaoTest {

    @Test
    void semMotivosEstaApto() {
        Aptidao a = Aptidao.de(List.of());
        assertThat(a.apto()).isTrue();
        assertThat(a.mensagem()).isEmpty();
    }

    @Test
    void comMotivosEstaInaptoEJuntaAMensagem() {
        Aptidao a = Aptidao.de(List.of("A", "B"));
        assertThat(a.apto()).isFalse();
        assertThat(a.motivos()).containsExactly("A", "B");
        assertThat(a.mensagem()).isEqualTo("A; B");
    }
}
