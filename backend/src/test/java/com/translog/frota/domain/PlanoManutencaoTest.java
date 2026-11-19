package com.translog.frota.domain;

import static com.translog.frota.domain.FixturesFrota.HOJE;
import static com.translog.frota.domain.FixturesFrota.planoKm;
import static com.translog.frota.domain.FixturesFrota.planoTempo;
import static com.translog.frota.domain.FixturesFrota.veiculo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.frota.domain.PlanoManutencao.DadosPlano;
import com.translog.testes.Reflexao;

class PlanoManutencaoTest {

    private static DadosPlano misto(Integer km, Integer dias, Integer kmUltima, LocalDate dataUltima) {
        return new DadosPlano("Misto", CriterioManutencao.KM_OU_TEMPO, km, dias, kmUltima, dataUltima);
    }

    @Test
    void planoPorKmCalculaProximoKmEIgnoraTempo() {
        Veiculo v = veiculo(10000);
        PlanoManutencao p = v.adicionarPlano(planoKm(10000), HOJE);
        assertThat(p.getKmProxima()).isEqualTo(20000);
        assertThat(p.getDataProxima()).isEqualTo(PlanoManutencao.DATA_SEM_CRITERIO);
        assertThat(p.getIntervaloDias()).isNull();
        assertThat(p.usaKm()).isTrue();
        assertThat(p.usaTempo()).isFalse();
        assertThat(p.getStatus()).isEqualTo(StatusPlano.EM_DIA);
        Reflexao.invocarGetters(p);
    }

    @Test
    void planoPorTempoCalculaProximaDataEIgnoraKm() {
        PlanoManutencao p = veiculo().adicionarPlano(planoTempo(90), HOJE);
        assertThat(p.getDataProxima()).isEqualTo(HOJE.plusDays(90));
        assertThat(p.getKmProxima()).isEqualTo(PlanoManutencao.KM_SEM_CRITERIO);
        assertThat(p.getIntervaloKm()).isNull();
        assertThat(p.usaTempo()).isTrue();
        assertThat(p.getStatus()).isEqualTo(StatusPlano.EM_DIA);
    }

    @Test
    void planoMistoUsaUltimaManutencaoComoBase() {
        PlanoManutencao p = veiculo(50000).adicionarPlano(misto(10000, 180, 45000, HOJE.minusDays(100)), HOJE);
        assertThat(p.getKmProxima()).isEqualTo(55000);
        assertThat(p.getDataProxima()).isEqualTo(HOJE.minusDays(100).plusDays(180));
        assertThat(p.getKmUltimaManutencao()).isEqualTo(45000);
        assertThat(p.getDataUltimaManutencao()).isEqualTo(HOJE.minusDays(100));
    }

    @Test
    void validaIntervalosEUltimaManutencao() {
        Veiculo v = veiculo();
        assertThatThrownBy(() -> v.adicionarPlano(new DadosPlano("x", CriterioManutencao.KM, null, null, null, null), HOJE))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("km");
        assertThatThrownBy(() -> v.adicionarPlano(new DadosPlano("x", CriterioManutencao.KM, 0, null, null, null), HOJE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> v.adicionarPlano(new DadosPlano("x", CriterioManutencao.TEMPO, null, null, null, null), HOJE))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("dias");
        assertThatThrownBy(() -> v.adicionarPlano(new DadosPlano("x", CriterioManutencao.TEMPO, null, -1, null, null), HOJE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> v.adicionarPlano(misto(1000, 30, 500, null), HOJE))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("em conjunto");
        assertThatThrownBy(() -> v.adicionarPlano(misto(1000, 30, null, HOJE), HOJE))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> v.adicionarPlano(misto(1000, 30, -1, HOJE), HOJE))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("negativo");
        assertThatThrownBy(() -> v.adicionarPlano(misto(1000, 30, 0, HOJE.plusDays(1)), HOJE))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("futura");
    }

    @Test
    void statusPorKm() {
        Veiculo v = veiculo(10000);
        PlanoManutencao p = v.adicionarPlano(planoKm(5000), HOJE);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.EM_DIA);
        v.atualizarKm(13999);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.EM_DIA);
        v.atualizarKm(14000);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
        v.atualizarKm(15000);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
        v.atualizarKm(15001);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.VENCIDO);
    }

    @Test
    void statusPorTempo() {
        PlanoManutencao p = veiculo().adicionarPlano(planoTempo(100), HOJE);
        assertThat(p.statusEm(HOJE.plusDays(69))).isEqualTo(StatusPlano.EM_DIA);
        assertThat(p.statusEm(HOJE.plusDays(70))).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
        assertThat(p.statusEm(HOJE.plusDays(100))).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
        assertThat(p.statusEm(HOJE.plusDays(101))).isEqualTo(StatusPlano.VENCIDO);
    }

    @Test
    void statusMistoVenceQuandoQualquerCriterioVence() {
        Veiculo v = veiculo(0);
        PlanoManutencao p = v.adicionarPlano(misto(10000, 100, null, null), HOJE);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.EM_DIA);
        assertThat(p.statusEm(HOJE.plusDays(101))).isEqualTo(StatusPlano.VENCIDO);
        v.atualizarKm(10001);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.VENCIDO);
        Veiculo v2 = veiculo(9500);
        PlanoManutencao q = v2.adicionarPlano(misto(1000, 365, 9000, HOJE.minusDays(10)), HOJE);
        assertThat(q.statusEm(HOJE)).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
    }

    @Test
    void recalcularInformaSeMudou() {
        Veiculo v = veiculo(0);
        PlanoManutencao p = v.adicionarPlano(planoKm(5000), HOJE);
        assertThat(p.recalcular(HOJE)).isFalse();
        v.atualizarKm(4500);
        assertThat(p.recalcular(HOJE)).isTrue();
        assertThat(p.getStatus()).isEqualTo(StatusPlano.PROXIMO_VENCIMENTO);
    }

    @Test
    void concluirManutencaoReiniciaOPlanoAPartirDoKmEDataAtuais() {
        Veiculo v = veiculo(0);
        PlanoManutencao p = v.adicionarPlano(misto(5000, 100, null, null), HOJE);
        v.atualizarKm(5200);
        assertThat(p.statusEm(HOJE)).isEqualTo(StatusPlano.VENCIDO);
        LocalDate hoje = HOJE.plusDays(10);
        p.concluirManutencao(hoje);
        assertThat(p.getKmUltimaManutencao()).isEqualTo(5200);
        assertThat(p.getDataUltimaManutencao()).isEqualTo(hoje);
        assertThat(p.getKmProxima()).isEqualTo(10200);
        assertThat(p.getDataProxima()).isEqualTo(hoje.plusDays(100));
        assertThat(p.getStatus()).isEqualTo(StatusPlano.EM_DIA);
    }
}
