package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.ChavesFiscais;

class ChaveDeAcessoTest {

    @Test
    void aceitaChaveRealCalculadaAMaoERejeitaDigitoTrocado() {
        String valida = "35251112345678000195570010000000011123456780";
        String invalida = "35251112345678000195570010000000011123456781";

        assertThat(ChaveDeAcesso.validar(valida)).isEqualTo(valida);
        assertThat(ChaveDeAcesso.digitoVerificador(valida.substring(0, 43))).isZero();
        assertThatThrownBy(() -> ChaveDeAcesso.validar(invalida))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Dígito verificador");
    }

    @Test
    void validaChaveComDigitoVerificadorCorreto() {
        String chave = ChavesFiscais.proxima("57");

        assertThat(ChaveDeAcesso.validar(chave)).isEqualTo(chave);
        assertThat(ChaveDeAcesso.validar("  " + chave + "  ")).isEqualTo(chave);
    }

    @Test
    void rejeitaComprimentoIncorreto() {
        assertThatThrownBy(() -> ChaveDeAcesso.validar(null))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("44");
        assertThatThrownBy(() -> ChaveDeAcesso.validar("123"))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("44");
        assertThatThrownBy(() -> ChaveDeAcesso.validar("1".repeat(43)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> ChaveDeAcesso.validar("1".repeat(45)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> ChaveDeAcesso.validar("a".repeat(44)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void rejeitaDigitoVerificadorIncorreto() {
        String chave = ChavesFiscais.proxima("58");
        char ultimo = chave.charAt(43);
        char errado = ultimo == '9' ? '0' : (char) (ultimo + 1);
        String invalida = chave.substring(0, 43) + errado;

        assertThatThrownBy(() -> ChaveDeAcesso.validar(invalida))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Dígito verificador");
    }

    @Test
    void digitoVerificadorBateComChavesGeradasECobreRamosDoModulo11() {
        boolean viuDvZero = false;
        boolean viuDvPositivo = false;
        for (int i = 0; i < 500; i++) {
            String chave = ChavesFiscais.proxima("55");
            String base = chave.substring(0, ChaveDeAcesso.TAMANHO - 1);
            int dv = ChaveDeAcesso.digitoVerificador(base);
            assertThat(dv).isBetween(0, 9);
            assertThat(dv).isEqualTo(chave.charAt(ChaveDeAcesso.TAMANHO - 1) - '0');
            if (dv == 0) {
                viuDvZero = true;
            } else {
                viuDvPositivo = true;
            }
        }
        assertThat(viuDvZero).isTrue();
        assertThat(viuDvPositivo).isTrue();
    }
}