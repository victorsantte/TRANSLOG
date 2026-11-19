package com.translog.notificacoes.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.notificacoes.application.DadosDoDashboard.Numeros;
import com.translog.notificacoes.application.DadosDoDashboard.Periodo;
import com.translog.notificacoes.domain.AcessoAosRelatorios;
import com.translog.notificacoes.domain.FormulasDeKpi;
import com.translog.notificacoes.domain.IndicadorKpi;
import com.translog.notificacoes.infrastructure.IndicadorKpiRepository;

@Service
@Transactional
public class DashboardService {

    public record Painel(LocalDate inicio, LocalDate fim, Map<String, BigDecimal> indicadores,
            Map<String, Long> viagensPorStatus) {
    }

    private final DadosDoDashboard dados;
    private final IndicadorKpiRepository indicadores;
    private final Clock relogio;

    public DashboardService(DadosDoDashboard dados, IndicadorKpiRepository indicadores, Clock relogio) {
        this.dados = dados;
        this.indicadores = indicadores;
        this.relogio = relogio;
    }

    public Painel painel(boolean relatorioFinanceiro) {
        YearMonth mes = YearMonth.now(relogio.withZone(ZoneOffset.UTC));
        Periodo periodo = new Periodo(mes.atDay(1), mes.atEndOfMonth());
        Numeros n = dados.numeros(periodo);
        var agora = relogio.instant();
        Map<String, BigDecimal> valores = new LinkedHashMap<>();
        if (AcessoAosRelatorios.veRentabilidade(relatorioFinanceiro)) {
            BigDecimal rentabilidade = FormulasDeKpi.rentabilidade(n.receitaFrete(), n.custoViagens());
            indicadores.save(new IndicadorKpi(FormulasDeKpi.RENTABILIDADE, rentabilidade, periodo.inicio(),
                    periodo.fim(), agora));
            valores.put(FormulasDeKpi.RENTABILIDADE, rentabilidade);
        }
        BigDecimal ociosidade = FormulasDeKpi.ociosidade(n.veiculos(), n.veiculosDisponiveis());
        BigDecimal otif = FormulasDeKpi.otif(n.entregasConcluidas(), n.entregasNoPrazo());
        indicadores.save(new IndicadorKpi(FormulasDeKpi.OCIOSIDADE, ociosidade, periodo.inicio(), periodo.fim(), agora));
        indicadores.save(new IndicadorKpi(FormulasDeKpi.OTIF, otif, periodo.inicio(), periodo.fim(), agora));
        valores.put(FormulasDeKpi.OCIOSIDADE, ociosidade);
        valores.put(FormulasDeKpi.OTIF, otif);
        return new Painel(periodo.inicio(), periodo.fim(), valores, n.viagensPorStatus());
    }
}
