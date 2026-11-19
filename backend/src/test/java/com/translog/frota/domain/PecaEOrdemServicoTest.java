package com.translog.frota.domain;

import static com.translog.frota.domain.FixturesFrota.AGORA;
import static com.translog.frota.domain.FixturesFrota.HOJE;
import static com.translog.frota.domain.FixturesFrota.corretiva;
import static com.translog.frota.domain.FixturesFrota.planoKm;
import static com.translog.frota.domain.FixturesFrota.veiculo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.frota.domain.Peca.DadosPeca;
import com.translog.testes.Reflexao;

class PecaEOrdemServicoTest {

    private static Peca peca(int estoque) {
        return new Peca(new DadosPeca("P-1", "Filtro de óleo", CategoriaPeca.PECA, estoque, 2, new BigDecimal("45.90")));
    }

    @Test
    void baixaDecrementaOEstoque() {
        Peca p = peca(10);
        p.baixar(4);
        assertThat(p.getQuantidadeEstoque()).isEqualTo(6);
        p.baixar(6);
        assertThat(p.getQuantidadeEstoque()).isZero();
        Reflexao.invocarGetters(p);
        assertThat(p.snapshot()).containsEntry("quantidade_estoque", 0).containsEntry("codigo", "P-1");
    }

    @Test
    void baixaNaoDeixaOEstoqueNegativo() {
        Peca p = peca(3);
        assertThatThrownBy(() -> p.baixar(4)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Estoque insuficiente");
        assertThat(p.getQuantidadeEstoque()).isEqualTo(3);
        assertThatThrownBy(() -> p.baixar(0)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> p.baixar(-1)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void validaCadastroDePeca() {
        assertThatThrownBy(() -> peca(-1)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Peca(new DadosPeca("P", "d", CategoriaPeca.PNEU, 1, -1, BigDecimal.ONE)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Peca(new DadosPeca("P", "d", CategoriaPeca.PNEU, 1, 1, new BigDecimal("-1"))))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("custo");
        Peca p = peca(1);
        p.atualizar(new DadosPeca("P-2", "Pneu", CategoriaPeca.PNEU, 8, 1, BigDecimal.TEN));
        assertThat(p.getCategoria()).isEqualTo(CategoriaPeca.PNEU);
    }

    @Test
    void osCorretivaComumLevaOVeiculoParaAOficina() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, false);
        assertThat(os.getStatus()).isEqualTo(StatusOrdemServico.ABERTA);
        assertThat(os.estaAberta()).isTrue();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.MANUTENCAO);
        Reflexao.invocarGetters(os);
        assertThat(os.snapshot()).containsEntry("numero_os", "OS-1").containsEntry("itens", 0)
                .containsEntry("id_plano", null);
    }

    @Test
    void defeitoCriticoBloqueiaOVeiculo() {
        Veiculo v = veiculo();
        corretiva(v, true);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.BLOQUEADO);
        assertThat(v.getMotivoBloqueio()).contains("OS-1");
    }

    @Test
    void preventivaExigePlanoECorretivaNaoPodeTer() {
        Veiculo v = veiculo();
        PlanoManutencao plano = v.adicionarPlano(planoKm(5000), HOJE);
        assertThatThrownBy(() -> new OrdemServico("OS-2", TipoOrdemServico.PREVENTIVA, "d", false, v, null, 1L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("preventiva");
        assertThatThrownBy(() -> new OrdemServico("OS-2", TipoOrdemServico.CORRETIVA, "d", false, v, plano, 1L, AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("corretiva");
    }

    @Test
    void registrarItemBaixaOEstoqueEGuardaOCustoAtual() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, false);
        Peca p = peca(5);
        ItemOrdemServico item = os.registrarItem(p, 2);
        assertThat(p.getQuantidadeEstoque()).isEqualTo(3);
        assertThat(item.getQuantidade()).isEqualTo(2);
        assertThat(item.getCustoUnitario()).isEqualByComparingTo("45.90");
        assertThat(item.getPeca()).isSameAs(p);
        Reflexao.invocarGetters(item);
        assertThat(os.getItens()).hasSize(1);
        assertThatThrownBy(() -> os.registrarItem(p, 4)).isInstanceOf(RegraDeNegocioException.class);
        assertThat(p.getQuantidadeEstoque()).isEqualTo(3);
        assertThat(os.getItens()).hasSize(1);
    }

    @Test
    void iniciarSoAPartirDeAberta() {
        OrdemServico os = corretiva(veiculo(), false);
        os.iniciar();
        assertThat(os.getStatus()).isEqualTo(StatusOrdemServico.EM_ANDAMENTO);
        assertThat(os.estaAberta()).isTrue();
        assertThatThrownBy(os::iniciar).isInstanceOf(RegraDeNegocioException.class);
        os.registrarItem(peca(1), 1);
    }

    @Test
    void concluirCorretivaVoltaOVeiculoDisponivelSeNaoHaOutraOs() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, false);
        os.concluir(AGORA.plusSeconds(60), HOJE, false);
        assertThat(os.getStatus()).isEqualTo(StatusOrdemServico.CONCLUIDA);
        assertThat(os.getDataConclusao()).isEqualTo(AGORA.plusSeconds(60));
        assertThat(os.estaAberta()).isFalse();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
    }

    @Test
    void concluirComOutraOsAbertaMantemOVeiculoNaOficina() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, false);
        os.concluir(AGORA, HOJE, true);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.MANUTENCAO);
    }

    @Test
    void concluirNaoRemoveBloqueioPorDefeitoCritico() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, true);
        os.concluir(AGORA, HOJE, false);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.BLOQUEADO);
    }

    @Test
    void concluirPreventivaAtualizaOPlano() {
        Veiculo v = veiculo(1000);
        PlanoManutencao plano = v.adicionarPlano(planoKm(5000), HOJE);
        OrdemServico os = new OrdemServico("OS-9", TipoOrdemServico.PREVENTIVA, "Revisão", false, v, plano, 1L, AGORA);
        v.atualizarKm(5800);
        assertThat(plano.statusEm(HOJE)).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
        os.concluir(AGORA, HOJE, false);
        assertThat(plano.getKmUltimaManutencao()).isEqualTo(5800);
        assertThat(plano.getKmProxima()).isEqualTo(10800);
        assertThat(plano.getStatus()).isEqualTo(StatusPlano.EM_DIA);
        assertThat(os.snapshot()).containsEntry("tipo", "PREVENTIVA");
    }

    @Test
    void cancelarFinalizaAManutencaoSemDataDeConclusao() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, false);
        os.cancelar(false);
        assertThat(os.getStatus()).isEqualTo(StatusOrdemServico.CANCELADA);
        assertThat(os.getDataConclusao()).isNull();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
    }

    @Test
    void osFechadaNaoAceitaMaisOperacoes() {
        OrdemServico os = corretiva(veiculo(), false);
        os.cancelar(false);
        assertThatThrownBy(() -> os.cancelar(false)).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("não está aberta");
        assertThatThrownBy(() -> os.concluir(AGORA, HOJE, false)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> os.registrarItem(peca(5), 1)).isInstanceOf(RegraDeNegocioException.class);
    }
}
