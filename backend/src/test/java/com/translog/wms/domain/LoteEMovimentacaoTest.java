package com.translog.wms.domain;

import static com.translog.wms.domain.FixturesWms.AGORA;
import static com.translog.wms.domain.FixturesWms.centro;
import static com.translog.wms.domain.FixturesWms.doca;
import static com.translog.wms.domain.FixturesWms.pedido;
import static com.translog.wms.domain.FixturesWms.pedidoEm;
import static com.translog.wms.domain.FixturesWms.posicao;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class LoteEMovimentacaoTest {

    private final CentroDistribuicao cd = centro(1L);
    private final Doca doca = doca(cd);
    private final PosicaoEstoque a1 = posicao(cd, "A1", "500");
    private final PosicaoEstoque a2 = posicao(cd, "A2", "500");

    private LoteCarga lote() {
        return new LoteCarga("L-1", pedido(100L, 1L), AGORA);
    }

    @Test
    void loteNasceRecebidoSemPosicao() {
        LoteCarga l = lote();

        assertThat(l.getStatus()).isEqualTo(StatusLote.RECEBIDO);
        assertThat(l.getPosicaoAtual()).isNull();
        assertThat(l.getDataRecebimento()).isEqualTo(AGORA);
        assertThat(l.snapshot()).containsEntry("codigo_lote", "L-1").containsEntry("status", "RECEBIDO")
                .containsEntry("id_posicao_atual", null).containsEntry("id_pedido", 100L);
        Reflexao.invocarGetters(l);
        assertThat(Reflexao.instanciarVazio(LoteCarga.class)).isInstanceOf(LoteCarga.class);
    }

    @Test
    void loteSoExisteParaPedidoAntesDeEmRota() {
        assertThat(new LoteCarga("L", pedidoEm(StatusPedido.CONSOLIDADO), AGORA)).isNotNull();
        assertThatThrownBy(() -> new LoteCarga("L", pedidoEm(StatusPedido.CANCELADO), AGORA))
                .hasMessageContaining("não recebe lotes");
        assertThatThrownBy(() -> new LoteCarga("L", pedidoEm(StatusPedido.EM_ROTA), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new LoteCarga(" ", pedido(), AGORA)).hasMessageContaining("Código");
        assertThatThrownBy(() -> new LoteCarga("L", null, AGORA)).hasMessageContaining("Pedido");
    }

    @Test
    void recebimentoArmazenaOLoteNaPosicaoSemOrigem() {
        LoteCarga l = lote();

        MovimentacaoInterna mov = l.armazenar(a1, doca, "  chegou  ", 7L, AGORA);

        assertThat(l.getStatus()).isEqualTo(StatusLote.ARMAZENADO);
        assertThat(l.getPosicaoAtual()).isSameAs(a1);
        assertThat(a1.isOcupada()).isTrue();
        assertThat(mov.getTipo()).isEqualTo(TipoMovimentacao.RECEBIMENTO);
        assertThat(mov.getOrigem()).isNull();
        assertThat(mov.getDestino()).isSameAs(a1);
        assertThat(mov.getObservacao()).isEqualTo("chegou");
        assertThat(l.snapshot()).containsEntry("status", "ARMAZENADO").containsEntry("id_posicao_atual", a1.getId());
        assertThat(mov.getDoca()).isSameAs(doca);
        assertThat(mov.getLote()).isSameAs(l);
        assertThat(mov.getIdUsuario()).isEqualTo(7L);
        assertThat(mov.getDataMovimentacao()).isEqualTo(AGORA);
        Reflexao.invocarGetters(mov);
        assertThat(Reflexao.instanciarVazio(MovimentacaoInterna.class)).isInstanceOf(MovimentacaoInterna.class);
    }

    @Test
    void observacaoAusenteOuEmBrancoViraPadrao() {
        assertThat(lote().armazenar(a1, doca, null, 7L, AGORA).getObservacao()).isEqualTo("Sem observação");
        assertThat(lote().armazenar(a2, doca, "  ", 7L, AGORA).getObservacao()).isEqualTo("Sem observação");
    }

    @Test
    void naoArmazenaDuasVezesNemEmPosicaoOcupadaOuPequena() {
        LoteCarga l = lote();
        l.armazenar(a1, doca, null, 7L, AGORA);

        assertThatThrownBy(() -> l.armazenar(a2, doca, null, 7L, AGORA)).hasMessageContaining("ARMAZENADO");
        assertThatThrownBy(() -> lote().armazenar(a1, doca, null, 7L, AGORA)).hasMessageContaining("já está ocupada");
        PosicaoEstoque pequena = posicao(cd, "P", "149.99");
        assertThatThrownBy(() -> lote().armazenar(pequena, doca, null, 7L, AGORA))
                .hasMessageContaining("excede a capacidade");
        PosicaoEstoque exata = posicao(cd, "E", "150");
        assertThat(lote().armazenar(exata, doca, null, 7L, AGORA).getDestino()).isSameAs(exata);
    }

    @Test
    void transferenciaTrocaDePosicaoELiberaAAnterior() {
        LoteCarga l = lote();
        l.armazenar(a1, doca, null, 7L, AGORA);

        MovimentacaoInterna mov = l.transferir(a2, doca, "reorganização", 7L, AGORA);

        assertThat(mov.getTipo()).isEqualTo(TipoMovimentacao.TRANSFERENCIA);
        assertThat(mov.getOrigem()).isSameAs(a1);
        assertThat(mov.getDestino()).isSameAs(a2);
        assertThat(a1.isOcupada()).isFalse();
        assertThat(a2.isOcupada()).isTrue();
        assertThat(l.getPosicaoAtual()).isSameAs(a2);
        assertThat(l.getStatus()).isEqualTo(StatusLote.ARMAZENADO);
    }

    @Test
    void transferenciaExigeLoteArmazenadoEPosicaoLivre() {
        assertThatThrownBy(() -> lote().transferir(a2, doca, null, 7L, AGORA)).hasMessageContaining("RECEBIDO");
        LoteCarga l = lote();
        l.armazenar(a1, doca, null, 7L, AGORA);
        a2.ocupar(java.math.BigDecimal.ONE);
        assertThatThrownBy(() -> l.transferir(a2, doca, null, 7L, AGORA)).hasMessageContaining("ocupada");
        assertThat(l.getPosicaoAtual()).isSameAs(a1);
    }

    @Test
    void separacaoSoParaLoteArmazenadoEExpedicaoLiberaAPosicao() {
        assertThatThrownBy(() -> lote().iniciarSeparacao()).hasMessageContaining("RECEBIDO");
        LoteCarga l = lote();
        l.armazenar(a1, doca, null, 7L, AGORA);
        l.iniciarSeparacao();
        assertThat(l.getStatus()).isEqualTo(StatusLote.EM_SEPARACAO);
        assertThatThrownBy(() -> l.transferir(a2, doca, null, 7L, AGORA)).hasMessageContaining("EM_SEPARACAO");

        MovimentacaoInterna mov = l.expedir(doca, null, 7L, AGORA);

        assertThat(mov.getTipo()).isEqualTo(TipoMovimentacao.EXPEDICAO);
        assertThat(mov.getOrigem()).isSameAs(a1);
        assertThat(mov.getDestino()).isNull();
        assertThat(l.getStatus()).isEqualTo(StatusLote.EXPEDIDO);
        assertThat(l.getPosicaoAtual()).isNull();
        assertThat(a1.isOcupada()).isFalse();
        assertThatThrownBy(() -> l.expedir(doca, null, 7L, AGORA)).hasMessageContaining("EXPEDIDO");
    }

    @Test
    void loteArmazenadoPodeSerExpedidoDireto() {
        LoteCarga l = lote();
        l.armazenar(a1, doca, null, 7L, AGORA);

        l.expedir(doca, null, 7L, AGORA);

        assertThat(l.getStatus()).isEqualTo(StatusLote.EXPEDIDO);
        assertThatThrownBy(() -> lote().expedir(doca, null, 7L, AGORA)).hasMessageContaining("RECEBIDO");
    }

    @Test
    void docaPosicaoEPedidoPrecisamSerDoMesmoCentro() {
        CentroDistribuicao outro = centro(2L);
        Doca docaOutro = doca(outro);
        PosicaoEstoque posOutro = posicao(outro, "X", "500");

        assertThatThrownBy(() -> lote().armazenar(a1, docaOutro, null, 7L, AGORA))
                .hasMessageContaining("mesmo centro");
        assertThatThrownBy(() -> lote().armazenar(posOutro, doca, null, 7L, AGORA))
                .hasMessageContaining("mesmo centro");
        LoteCarga deOutroCd = new LoteCarga("L-2", pedido(101L, 2L), AGORA);
        assertThatThrownBy(() -> deOutroCd.armazenar(a1, doca, null, 7L, AGORA))
                .hasMessageContaining("mesmo centro");
    }

    @Test
    void docaInterditadaImpedeMovimentar() {
        Doca interditada = doca(cd);
        interditada.atualizar("D9", TipoDoca.MISTA, StatusDoca.INTERDITADA);

        assertThatThrownBy(() -> lote().armazenar(a1, interditada, null, 7L, AGORA))
                .hasMessageContaining("interditada");
    }

    @Test
    void movimentacaoRespeitaOsChecksDeOrigemEDestino() {
        LoteCarga l = lote();

        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.RECEBIMENTO, l, a1, a2, doca, null, 7L, AGORA))
                .hasMessageContaining("incompatíveis");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.RECEBIMENTO, l, null, null, doca, null, 7L,
                AGORA)).hasMessageContaining("incompatíveis");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.TRANSFERENCIA, l, null, a2, doca, null, 7L,
                AGORA)).hasMessageContaining("incompatíveis");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.TRANSFERENCIA, l, a1, null, doca, null, 7L,
                AGORA)).hasMessageContaining("incompatíveis");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.EXPEDICAO, l, a1, a2, doca, null, 7L,
                AGORA)).hasMessageContaining("incompatíveis");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.EXPEDICAO, l, null, null, doca, null, 7L,
                AGORA)).hasMessageContaining("incompatíveis");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.EXPEDICAO, l, a1, null, null, null, 7L,
                AGORA)).hasMessageContaining("Doca");
        assertThatThrownBy(() -> new MovimentacaoInterna(TipoMovimentacao.EXPEDICAO, l, a1, null, doca, null, null,
                AGORA)).hasMessageContaining("Usuário");
    }

    @Test
    void avariaNasceNaoTratadaSemJustificativaEComEvidenciaOpcional() {
        LoteCarga l = lote();
        Arquivo evidencia = new Arquivo("chave", "foto.png", "image/png", 10L, "abc", 3L);

        Avaria comEvidencia = new Avaria("  caixa amassada ", evidencia, l, 7L, AGORA);
        Avaria semEvidencia = new Avaria("molhada", null, l, 7L, AGORA);

        assertThat(comEvidencia.isPendente()).isTrue();
        assertThat(comEvidencia.getDescricao()).isEqualTo("caixa amassada");
        assertThat(comEvidencia.getJustificativa()).isNull();
        assertThat(comEvidencia.getDataTratamento()).isNull();
        assertThat(comEvidencia.getPedido()).isSameAs(l.getPedido());
        assertThat(comEvidencia.snapshot()).containsEntry("status", "PENDENTE").containsEntry("id_pedido", 100L)
                .containsEntry("id_arquivo", null);
        assertThat(semEvidencia.snapshot()).containsEntry("id_arquivo", null);
        Reflexao.definir(evidencia, "id", 55L);
        assertThat(comEvidencia.snapshot()).containsEntry("id_arquivo", 55L);
        Reflexao.invocarGetters(comEvidencia);
        assertThat(Reflexao.instanciarVazio(Avaria.class)).isInstanceOf(Avaria.class);
    }

    @Test
    void avariaValidaDescricaoLoteEUsuario() {
        assertThatThrownBy(() -> new Avaria(" ", null, lote(), 7L, AGORA)).hasMessageContaining("Descrição");
        assertThatThrownBy(() -> new Avaria("x", null, null, 7L, AGORA)).hasMessageContaining("Lote");
        assertThatThrownBy(() -> new Avaria("x", null, lote(), null, AGORA)).hasMessageContaining("Usuário");
    }

    @Test
    void loteDaAvariaPrecisaSerDoPedido() {
        LoteCarga l = lote();

        Avaria.exigirLoteDoPedido(l, pedido(100L, 1L));
        assertThatThrownBy(() -> Avaria.exigirLoteDoPedido(l, pedido(999L, 1L)))
                .hasMessageContaining("não pertence ao pedido");
    }

    @Test
    void justificarExigeTextoEAvariaPendente() {
        Avaria a = new Avaria("x", null, lote(), 7L, AGORA);

        assertThatThrownBy(() -> a.justificar(" ", AGORA)).hasMessageContaining("Justificativa");
        assertThat(a.isPendente()).isTrue();
        a.justificar("  seguro acionado ", AGORA.plusSeconds(5));

        assertThat(a.getStatus()).isEqualTo(StatusAvaria.JUSTIFICADA);
        assertThat(a.getJustificativa()).isEqualTo("seguro acionado");
        assertThat(a.getDataTratamento()).isEqualTo(AGORA.plusSeconds(5));
        assertThat(a.isPendente()).isFalse();
        assertThatThrownBy(() -> a.justificar("outra", AGORA)).hasMessageContaining("já foi tratada");
    }

    @Test
    void encerrarExigeTextoENaoRepete() {
        Avaria pendente = new Avaria("x", null, lote(), 7L, AGORA);
        Avaria justificada = new Avaria("y", null, lote(), 7L, AGORA);
        justificada.justificar("ok", AGORA);

        assertThatThrownBy(() -> pendente.encerrar("", AGORA)).hasMessageContaining("Justificativa");
        pendente.encerrar("baixa do estoque", AGORA);
        justificada.encerrar("encerrada", AGORA);

        assertThat(pendente.getStatus()).isEqualTo(StatusAvaria.ENCERRADA);
        assertThat(justificada.getStatus()).isEqualTo(StatusAvaria.ENCERRADA);
        assertThatThrownBy(() -> pendente.encerrar("de novo", AGORA)).hasMessageContaining("já está encerrada");
        assertThatThrownBy(() -> pendente.justificar("tarde", AGORA)).hasMessageContaining("já foi tratada");
    }
}
