package com.translog.frota.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.testes.Reflexao;

class ConstrutoresJpaTest {

    @Test
    void construtoresVaziosDoJpaCriamInstancias() {
        List<Class<?>> entidades = List.of(
                Veiculo.class,
                ProprietarioVeiculo.class,
                Peca.class,
                OrdemServico.class,
                PlanoManutencao.class,
                ApoliceSeguro.class,
                ItemOrdemServico.class,
                DocumentoVeiculo.class);
        for (Class<?> tipo : entidades) {
            assertThat(Reflexao.instanciarVazio(tipo)).isInstanceOf(tipo);
        }
    }
}
