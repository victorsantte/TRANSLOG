package com.translog.notificacoes.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.AcessoNegadoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.notificacoes.domain.GeracaoDeNotificacao.Regra;
import com.translog.testes.Reflexao;

class NotificacoesDomainTest {

    private static final List<Regra> REGRAS = List.of(
            new Regra(TipoEventoNotificacao.SLA_EM_RISCO, 1L, 0, true),
            new Regra(TipoEventoNotificacao.SLA_EM_RISCO, 2L, 0, false),
            new Regra(TipoEventoNotificacao.DOCUMENTO_VENCIDO, 3L, 30, true),
            new Regra(TipoEventoNotificacao.MANUTENCAO_PENDENTE, 4L, 0, true),
            new Regra(TipoEventoNotificacao.DESVIO_ROTA, 5L, 0, true));

    @Test
    void geraParaPerfisAtivosENaoDuplica() {
        var gerada = GeracaoDeNotificacao.gerar(TipoEventoNotificacao.SLA_EM_RISCO, REGRAS, false).orElseThrow();
        assertThat(gerada.idsPerfis()).containsExactly(1L);
        assertThat(gerada.severidade()).isEqualTo(Severidade.ALERTA);
        assertThat(GeracaoDeNotificacao.gerar(TipoEventoNotificacao.SLA_EM_RISCO, REGRAS, true)).isEmpty();
        assertThat(GeracaoDeNotificacao.gerar(TipoEventoNotificacao.SLA_EM_RISCO, List.of(), false)).isEmpty();
    }

    @Test
    void estoqueUsaRegraDeManutencaoESeveridades() {
        var estoque = GeracaoDeNotificacao.gerar(TipoEventoNotificacao.OUTRO, REGRAS, false).orElseThrow();
        assertThat(estoque.tipo()).isEqualTo(TipoEventoNotificacao.OUTRO);
        assertThat(estoque.idsPerfis()).containsExactly(4L);
        assertThat(estoque.severidade()).isEqualTo(Severidade.INFO);
        assertThat(GeracaoDeNotificacao.severidadeDe(TipoEventoNotificacao.DESVIO_ROTA)).isEqualTo(Severidade.CRITICO);
        assertThat(GeracaoDeNotificacao.severidadeDe(TipoEventoNotificacao.MANUTENCAO_PENDENTE))
                .isEqualTo(Severidade.ALERTA);
        assertThat(GeracaoDeNotificacao.severidadeDe(TipoEventoNotificacao.DOCUMENTO_VENCIDO))
                .isEqualTo(Severidade.ALERTA);
    }

    @Test
    void documentoEntraNoAvisoPelaAntecedencia() {
        LocalDate hoje = LocalDate.of(2026, 6, 1);
        assertThat(GeracaoDeNotificacao.documentoNoPrazoDeAviso(hoje.plusDays(30), hoje, REGRAS)).isTrue();
        assertThat(GeracaoDeNotificacao.documentoNoPrazoDeAviso(hoje.minusDays(1), hoje, REGRAS)).isTrue();
        assertThat(GeracaoDeNotificacao.documentoNoPrazoDeAviso(hoje.plusDays(31), hoje, REGRAS)).isFalse();
        assertThat(GeracaoDeNotificacao.documentoNoPrazoDeAviso(hoje, hoje,
                List.of(new Regra(TipoEventoNotificacao.DOCUMENTO_VENCIDO, 1L, 30, false)))).isFalse();
        assertThat(GeracaoDeNotificacao.documentoNoPrazoDeAviso(hoje, hoje, List.of())).isFalse();
        assertThat(GeracaoDeNotificacao.origemDoDocumento("documento_veiculo", LocalDate.of(2026, 12, 1)))
                .isEqualTo("documento_veiculo#2026-12-01");
        assertThat(GeracaoDeNotificacao.origemDoDocumento("documento_motorista", LocalDate.of(2027, 1, 2)))
                .isEqualTo("documento_motorista#2027-01-02");
    }

    @Test
    void formulasDeKpi() {
        assertThat(FormulasDeKpi.rentabilidade(new BigDecimal("1000"), new BigDecimal("250")))
                .isEqualByComparingTo("75.0000");
        assertThat(FormulasDeKpi.rentabilidade(BigDecimal.ZERO, BigDecimal.TEN)).isEqualByComparingTo("0.0000");
        assertThat(FormulasDeKpi.rentabilidade(null, BigDecimal.ONE)).isEqualByComparingTo("0.0000");
        assertThat(FormulasDeKpi.rentabilidade(new BigDecimal("100"), null)).isEqualByComparingTo("100.0000");
        assertThat(FormulasDeKpi.ociosidade(4, 1)).isEqualByComparingTo("25.0000");
        assertThat(FormulasDeKpi.ociosidade(0, 1)).isEqualByComparingTo("0.0000");
        assertThat(FormulasDeKpi.otif(10, 8)).isEqualByComparingTo("80.0000");
        assertThat(FormulasDeKpi.otif(0, 0)).isEqualByComparingTo("0.0000");
    }

    @Test
    void permissaoDeRelatorioEIndicadorFinanceiro() {
        assertThat(AcessoAosRelatorios.veRentabilidade(true)).isTrue();
        assertThat(AcessoAosRelatorios.veRentabilidade(false)).isFalse();
        AcessoAosRelatorios.exigir(TipoRelatorio.OPERACIONAL, true, false);
        AcessoAosRelatorios.exigir(TipoRelatorio.FROTA, true, false);
        AcessoAosRelatorios.exigir(TipoRelatorio.SLA, true, false);
        AcessoAosRelatorios.exigir(TipoRelatorio.FINANCEIRO, false, true);
        assertThat(TipoRelatorio.FINANCEIRO.financeiro()).isTrue();
        assertThat(TipoRelatorio.SLA.financeiro()).isFalse();
        assertThatThrownBy(() -> AcessoAosRelatorios.exigir(TipoRelatorio.FINANCEIRO, true, false))
                .isInstanceOf(AcessoNegadoException.class);
        assertThatThrownBy(() -> AcessoAosRelatorios.exigir(TipoRelatorio.OPERACIONAL, false, true))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void entidadesDeNotificacao() {
        Instant agora = Instant.parse("2026-06-01T12:00:00Z");
        Notificacao n = new Notificacao(TipoEventoNotificacao.DESVIO_ROTA, Severidade.CRITICO, "t".repeat(130),
                "mensagem", "ocorrencia", 9L, agora);
        assertThat(n.getTitulo()).hasSize(120);
        Notificacao curta = new Notificacao(TipoEventoNotificacao.SLA_EM_RISCO, Severidade.ALERTA, "titulo",
                "mensagem", "sla_acompanhamento", 1L, agora);
        assertThat(curta.getTitulo()).isEqualTo("titulo");
        n.adicionarDestinatario(7L);
        NotificacaoDestinatario d = n.getDestinatarios().get(0);
        d.marcarLida(agora);
        assertThat(d.isLida()).isTrue();
        assertThat(d.getDataLeitura()).isEqualTo(agora);
        assertThatThrownBy(() -> d.marcarLida(agora)).isInstanceOf(RegraDeNegocioException.class);
        Reflexao.invocarGetters(n);
        Reflexao.invocarGetters(d);

        IndicadorKpi kpi = new IndicadorKpi(FormulasDeKpi.OTIF, new BigDecimal("1.0000"),
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30), agora);
        Reflexao.invocarGetters(kpi);
        assertThatThrownBy(() -> new IndicadorKpi("x", BigDecimal.ONE, LocalDate.of(2026, 6, 2),
                LocalDate.of(2026, 6, 1), agora)).isInstanceOf(RegraDeNegocioException.class);

        RelatorioGerado relatorio = new RelatorioGerado(TipoRelatorio.SLA, FormatoRelatorio.PDF, "{}", 1L, 2L, agora);
        Reflexao.invocarGetters(relatorio);
        Reflexao.invocarGetters(Reflexao.instanciarVazio(RegraNotificacao.class));
        Reflexao.instanciarVazio(Notificacao.class);
        Reflexao.instanciarVazio(NotificacaoDestinatario.class);
        Reflexao.instanciarVazio(IndicadorKpi.class);
        Reflexao.instanciarVazio(RelatorioGerado.class);
        assertThat(FormatoRelatorio.values()).contains(FormatoRelatorio.XLSX);
        assertThatThrownBy(() -> new Notificacao(null, Severidade.INFO, "t", "m", "e", 1L, agora))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
