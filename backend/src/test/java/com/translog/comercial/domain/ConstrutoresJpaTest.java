package com.translog.comercial.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.testes.Reflexao;

class ConstrutoresJpaTest {

    @Test
    void construtoresVaziosDoJpaCriamInstancias() {
        List<Class<?>> entidades = List.of(
                RegraPrecificacao.class,
                TabelaFrete.class,
                ContratoCliente.class,
                ContatoCliente.class,
                ClienteEmbarcador.class);
        for (Class<?> tipo : entidades) {
            assertThat(Reflexao.instanciarVazio(tipo)).isInstanceOf(tipo);
        }
    }
}
