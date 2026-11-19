package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.financeiro.domain.VinculoComFatura.FaturaDaViagem;

class VinculoComFaturaTest {

    private static final FaturaDaViagem A = new FaturaDaViagem(10L, 1L);
    private static final FaturaDaViagem B = new FaturaDaViagem(20L, 2L);

    @Test
    void cteSegueOClienteDoPedido() {
        assertThat(VinculoComFatura.escolher(7L, 2L, List.of(A, B))).isEqualTo(20L);
        assertThat(VinculoComFatura.escolher(7L, 9L, List.of(A))).isNull();
        assertThat(VinculoComFatura.escolher(7L, null, List.of(A))).isNull();
        assertThat(VinculoComFatura.escolher(7L, 1L, List.of())).isNull();
    }

    @Test
    void mdfeSoQuandoHaUmaFatura() {
        assertThat(VinculoComFatura.escolher(null, null, List.of(A))).isEqualTo(10L);
        assertThat(VinculoComFatura.escolher(null, null, List.of())).isNull();
        assertThat(VinculoComFatura.escolher(null, null, List.of(A, B))).isNull();
    }
}
