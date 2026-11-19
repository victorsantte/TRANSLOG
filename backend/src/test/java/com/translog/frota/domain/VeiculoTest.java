package com.translog.frota.domain;

import static com.translog.frota.domain.FixturesFrota.HOJE;
import static com.translog.frota.domain.FixturesFrota.dados;
import static com.translog.frota.domain.FixturesFrota.planoKm;
import static com.translog.frota.domain.FixturesFrota.veiculo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.frota.domain.ProprietarioVeiculo.DadosProprietario;
import com.translog.testes.Reflexao;

class VeiculoTest {

    private static DadosVeiculo comPlaca(String placa) {
        return dados(placa, OrigemFrota.PROPRIA, 100);
    }

    @Test
    void cadastraDisponivelComPlacaNormalizada() {
        Veiculo v = veiculo();
        assertThat(v.getPlaca()).isEqualTo("ABC1D23");
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
        Reflexao.invocarGetters(v);
        assertThat(v.snapshot()).containsEntry("placa", "ABC1D23").containsEntry("status", "DISPONIVEL")
                .containsEntry("id_proprietario", null);
    }

    @Test
    void validaDadosCadastrais() {
        assertThatThrownBy(() -> new Veiculo(comPlaca("1234567"), null, null))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("Placa");
        assertThatThrownBy(() -> new Veiculo(new DadosVeiculo("ABC1D23", "1", "C", "M", "M", 2020,
                TipoVeiculo.VAN, OrigemFrota.PROPRIA, BigDecimal.ZERO, BigDecimal.ONE, 0, null, null, null, null),
                null, null)).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("capacidades");
        assertThatThrownBy(() -> new Veiculo(new DadosVeiculo("ABC1D23", "1", "C", "M", "M", 2020,
                TipoVeiculo.VAN, OrigemFrota.PROPRIA, BigDecimal.ONE, BigDecimal.ZERO, 0, null, null, null, null),
                null, null)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new Veiculo(dados("ABC1D23", OrigemFrota.PROPRIA, -1), null, null))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("quilometragem");
        assertThatThrownBy(() -> new Veiculo(new DadosVeiculo("ABC1D23", "1", "C", "M", "M", 2020,
                TipoVeiculo.VAN, OrigemFrota.PROPRIA, BigDecimal.ONE, BigDecimal.ONE, 0, 0, null, null, null),
                null, null)).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("tara");
    }

    @Test
    void taraEOpcional() {
        Veiculo v = new Veiculo(new DadosVeiculo("ABC1D23", "1", "C", "M", "M", 2020, TipoVeiculo.VAN,
                OrigemFrota.PROPRIA, BigDecimal.ONE, BigDecimal.ONE, 0, null, null, null, null), null, null);
        assertThat(v.getTaraKg()).isNull();
    }

    @Test
    void terceirizadoExigeProprietario() {
        assertThatThrownBy(() -> new Veiculo(dados("ABC1D23", OrigemFrota.TERCEIRIZADA, 0), null, null))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("proprietário");
        ProprietarioVeiculo dono = new ProprietarioVeiculo(new DadosProprietario("F", "12345678901", "João", null));
        Veiculo v = new Veiculo(dados("ABC1D23", OrigemFrota.TERCEIRIZADA, 0), dono, null);
        assertThat(v.getProprietario()).isSameAs(dono);
        assertThat(v.snapshot()).containsEntry("id_proprietario", null);
    }

    @Test
    void naoPodeSerAcopladoASiMesmoMasPodeComOutro() {
        Veiculo cavalo = veiculo();
        Veiculo carreta = new Veiculo(dados("DEF2G34", OrigemFrota.PROPRIA, 0), null, cavalo);
        assertThat(carreta.getVeiculoAcoplado()).isSameAs(cavalo);
        assertThatThrownBy(() -> cavalo.atualizar(comPlaca("ABC1D23"), null, cavalo))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("si mesmo");
        cavalo.atualizar(comPlaca("GHI3J45"), null, carreta);
        assertThat(cavalo.getPlaca()).isEqualTo("GHI3J45");
    }

    @Test
    void quilometragemNaoDiminui() {
        Veiculo v = veiculo(500);
        v.atualizarKm(500);
        v.atualizarKm(900);
        assertThat(v.getKmAtual()).isEqualTo(900);
        assertThatThrownBy(() -> v.atualizarKm(899)).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void bloqueioExigeMotivo() {
        Veiculo v = veiculo();
        assertThatThrownBy(() -> v.bloquear(null)).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("motivo");
        assertThatThrownBy(() -> v.bloquear("   ")).isInstanceOf(RegraDeNegocioException.class);
        v.bloquear("  Documento pendente  ");
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.BLOQUEADO);
        assertThat(v.getMotivoBloqueio()).isEqualTo("Documento pendente");
    }

    @Test
    void veiculoInativoNaoPodeSerBloqueado() {
        Veiculo v = veiculo();
        v.inativar();
        assertThatThrownBy(() -> v.bloquear("x")).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("inativo");
        v.registrarDefeitoCritico("defeito");
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.INATIVO);
    }

    @Test
    void defeitoCriticoBloqueiaImediatamente() {
        Veiculo v = veiculo();
        v.registrarDefeitoCritico("Defeito crítico - OS 1");
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.BLOQUEADO);
        assertThat(v.getMotivoBloqueio()).contains("OS 1");
    }

    @Test
    void liberarRespeitaARn11() {
        Veiculo v = veiculo();
        assertThatThrownBy(() -> v.liberar(false)).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("não está bloqueado");
        v.bloquear("Defeito");
        assertThatThrownBy(() -> v.liberar(true)).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("ordem de serviço aberta");
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.BLOQUEADO);
        v.liberar(false);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
        assertThat(v.getMotivoBloqueio()).isNull();
    }

    @Test
    void inativarEReativar() {
        Veiculo v = veiculo();
        assertThatThrownBy(v::reativar).isInstanceOf(RegraDeNegocioException.class);
        v.bloquear("x");
        v.inativar();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.INATIVO);
        assertThat(v.getMotivoBloqueio()).isNull();
        v.reativar();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
        Reflexao.definir(v, "status", StatusVeiculo.EM_VIAGEM);
        assertThatThrownBy(v::inativar).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("em viagem");
    }

    @Test
    void manutencaoSoMovimentaVeiculoDisponivelEMantemSeHaOutraOs() {
        Veiculo v = veiculo();
        v.iniciarManutencao();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.MANUTENCAO);
        v.finalizarManutencao(true);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.MANUTENCAO);
        v.finalizarManutencao(false);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
        v.bloquear("x");
        v.iniciarManutencao();
        v.finalizarManutencao(false);
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.BLOQUEADO);
    }

    @Test
    void rotinaDiariaRecalculaPlanos() {
        Veiculo v = veiculo(1000);
        v.adicionarPlano(planoKm(5000), HOJE);
        assertThat(v.recalcularPlanos(HOJE)).isZero();
        v.atualizarKm(6500);
        assertThat(v.recalcularPlanos(HOJE)).isEqualTo(1);
        assertThat(v.getPlanos()).hasSize(1);
    }

    @Test
    void viagemSoComecaComVeiculoDisponivelEAoFimSomaOsKm() {
        Veiculo v = veiculo(1000);

        v.iniciarViagem();
        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.EM_VIAGEM);
        assertThatThrownBy(v::iniciarViagem).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("EM_VIAGEM");
        v.concluirViagem(250);

        assertThat(v.getStatus()).isEqualTo(StatusVeiculo.DISPONIVEL);
        assertThat(v.getKmAtual()).isEqualTo(1250);
    }

    @Test
    void naoIniciaViagemBloqueadoENaoConcluiViagemQueNaoComecou() {
        Veiculo bloqueado = veiculo();
        bloqueado.bloquear("manutenção");
        Veiculo disponivel = veiculo();

        assertThatThrownBy(bloqueado::iniciarViagem).hasMessageContaining("BLOQUEADO");
        assertThatThrownBy(() -> disponivel.concluirViagem(10)).hasMessageContaining("não está em viagem");
        disponivel.iniciarViagem();
        assertThatThrownBy(() -> disponivel.concluirViagem(-1)).hasMessageContaining("negativos");
        disponivel.concluirViagem(0);
        assertThat(disponivel.getKmAtual()).isEqualTo(10000);
    }
}
