package com.translog.rastreabilidade.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.translog.rastreabilidade.domain.TipoOcorrencia.EfeitoNoPedido;

class TipoOcorrenciaTest {

    @Test
    void cadaTipoTemSeuEfeitoNoPedido() {
        assertThat(TipoOcorrencia.ENTREGUE.efeito()).isEqualTo(EfeitoNoPedido.ENTREGAR);
        assertThat(TipoOcorrencia.AVARIA.efeito()).isEqualTo(EfeitoNoPedido.AVARIAR);
        assertThat(TipoOcorrencia.DEVOLUCAO.efeito()).isEqualTo(EfeitoNoPedido.DEVOLVER);
        assertThat(TipoOcorrencia.ATRASO.efeito()).isEqualTo(EfeitoNoPedido.NENHUM);
    }

    @Test
    void soAtrasoNaoEncerraACarga() {
        assertThat(TipoOcorrencia.ENTREGUE.encerraCarga()).isTrue();
        assertThat(TipoOcorrencia.AVARIA.encerraCarga()).isTrue();
        assertThat(TipoOcorrencia.DEVOLUCAO.encerraCarga()).isTrue();
        assertThat(TipoOcorrencia.ATRASO.encerraCarga()).isFalse();
    }
}
