package com.translog.financeiro.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.translog.financeiro.application.FinanceiroViews.ResultadoRotinaLancamentos;
import com.translog.financeiro.application.LancamentoService;

/** Job simples (RF-21): lançamentos PENDENTE com vencimento no passado passam a ATRASADO. */
@Component
public class RotinaLancamentos {

    private static final Logger LOG = LoggerFactory.getLogger(RotinaLancamentos.class);

    private final LancamentoService lancamentos;

    public RotinaLancamentos(LancamentoService lancamentos) {
        this.lancamentos = lancamentos;
    }

    @Scheduled(cron = "${translog.rotinas.lancamentos-cron:0 20 3 * * *}", zone = "UTC")
    public ResultadoRotinaLancamentos executar() {
        ResultadoRotinaLancamentos resultado = lancamentos.marcarAtrasados();
        LOG.info("Rotina de lançamentos: {} marcados como ATRASADO", resultado.marcadosComoAtrasados());
        return resultado;
    }
}