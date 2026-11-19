package com.translog.frota.domain;

import static com.translog.frota.domain.FixturesFrota.HOJE;
import static com.translog.frota.domain.FixturesFrota.corretiva;
import static com.translog.frota.domain.FixturesFrota.planoKm;
import static com.translog.frota.domain.FixturesFrota.veiculo;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.Aptidao;
import com.translog.testes.Reflexao;

class AptidaoDoVeiculoTest {

    private static Aptidao avaliar(Veiculo v, OrdemServico... abertas) {
        return AptidaoDoVeiculo.avaliar(v, List.of(abertas), HOJE);
    }

    @Test
    void veiculoDisponivelSemPendenciasEstaApto() {
        Veiculo v = veiculo();
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.plusDays(100), HOJE);
        v.registrarDocumento(TipoDocumentoVeiculo.LICENCIAMENTO, 2026, HOJE, HOJE);
        v.adicionarPlano(planoKm(10000), HOJE);
        Aptidao a = avaliar(v);
        assertThat(a.apto()).isTrue();
        assertThat(a.motivos()).isEmpty();
        assertThat(a.mensagem()).isEmpty();
    }

    @Test
    void statusBloqueadoImpedeComOMotivo() {
        Veiculo v = veiculo();
        v.bloquear("Sinistro");
        Aptidao a = avaliar(v);
        assertThat(a.apto()).isFalse();
        assertThat(a.motivos()).containsExactly("Veículo bloqueado: Sinistro");
    }

    @Test
    void statusManutencaoImpede() {
        Veiculo v = veiculo();
        v.iniciarManutencao();
        assertThat(avaliar(v).motivos()).containsExactly("Veículo em manutenção");
    }

    @Test
    void statusInativoImpede() {
        Veiculo v = veiculo();
        v.inativar();
        assertThat(avaliar(v).motivos()).containsExactly("Veículo inativo");
    }

    @Test
    void documentoVencidoImpede() {
        Veiculo v = veiculo();
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.minusDays(1), HOJE);
        Aptidao a = avaliar(v);
        assertThat(a.apto()).isFalse();
        assertThat(a.motivos()).singleElement().asString().contains("IPVA 2026 vencido");
    }

    @Test
    void valeODocumentoDoExercicioMaisRecentePorTipo() {
        Veiculo v = veiculo();
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2025, HOJE.minusDays(200), HOJE);
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.plusDays(100), HOJE);
        assertThat(avaliar(v).apto()).isTrue();

        Veiculo w = veiculo();
        w.registrarDocumento(TipoDocumentoVeiculo.LICENCIAMENTO, 2026, HOJE.minusDays(1), HOJE);
        w.registrarDocumento(TipoDocumentoVeiculo.LICENCIAMENTO, 2025, HOJE.plusDays(100), HOJE);
        assertThat(avaliar(w).motivos()).singleElement().asString().contains("LICENCIAMENTO 2026");
    }

    @Test
    void ordemDeServicoAbertaImpede() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, false);
        Aptidao a = avaliar(v, os);
        assertThat(a.motivos()).contains("Ordem de serviço OS-1 aberta");
        assertThat(a.motivos()).noneMatch(m -> m.startsWith("Defeito crítico"));
    }

    @Test
    void defeitoCriticoImpedeEAcrescentaOMotivo() {
        Veiculo v = veiculo();
        OrdemServico os = corretiva(v, true);
        Aptidao a = avaliar(v, os);
        assertThat(a.motivos()).containsExactly("Veículo bloqueado: Defeito crítico - OS OS-1",
                "Ordem de serviço OS-1 aberta", "Defeito crítico registrado na OS OS-1");
    }

    @Test
    void manutencaoPreventivaVencidaImpede() {
        Veiculo v = veiculo(1000);
        v.adicionarPlano(planoKm(2000), HOJE);
        v.atualizarKm(3500);
        Aptidao a = avaliar(v);
        assertThat(a.apto()).isFalse();
        assertThat(a.motivos()).containsExactly("Manutenção preventiva vencida: Troca de óleo");
    }

    @Test
    void acumulaTodosOsMotivos() {
        Veiculo v = veiculo(1000);
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.minusDays(3), HOJE);
        v.adicionarPlano(planoKm(1000), HOJE);
        v.atualizarKm(9000);
        v.inativar();
        Aptidao a = avaliar(v);
        assertThat(a.motivos()).hasSize(3);
        assertThat(a.mensagem()).contains("Veículo inativo").contains("IPVA").contains("preventiva");
        Reflexao.invocarGetters(a);
    }
}
