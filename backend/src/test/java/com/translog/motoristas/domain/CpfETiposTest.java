package com.translog.motoristas.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CpfETiposTest {

    @Test
    void validaDigitosVerificadores() {
        assertThat(Cpf.valido("52998224725")).isTrue();
        assertThat(Cpf.valido("11144477735")).isTrue();
        assertThat(Cpf.valido("52998224726")).isFalse();
        assertThat(Cpf.valido("52998224715")).isFalse();
    }

    @Test
    void rejeitaFormatoInvalidoEDigitosRepetidos() {
        assertThat(Cpf.valido("11111111111")).isFalse();
        assertThat(Cpf.valido("1234")).isFalse();
        assertThat(Cpf.valido("5299822472a")).isFalse();
    }

    @Test
    void tratamentoDoRestoDezComoDigitoZero() {
        assertThat(Cpf.valido("10000000108")).isTrue();
        assertThat(Cpf.valido("10000002810")).isTrue();
        assertThat(Cpf.valido("10000000100")).isFalse();
        assertThat(Cpf.valido("10000002818")).isFalse();
    }

    @Test
    void normalizaPontuacao() {
        assertThat(Cpf.normalizar("529.982.247-25")).isEqualTo("52998224725");
    }
}
