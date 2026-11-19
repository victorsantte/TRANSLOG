package com.translog.rastreabilidade.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoRotinaSla;
import com.translog.rastreabilidade.application.SlaService;

/** Job do SLA (RN-15, D11): a cada 5 minutos recalcula o tempo restante e dispara os alertas. */
@Component
public class RotinaSla {

    private static final Logger LOG = LoggerFactory.getLogger(RotinaSla.class);

    private final SlaService sla;

    public RotinaSla(SlaService sla) {
        this.sla = sla;
    }

    @Scheduled(cron = "${translog.rotinas.sla-cron:0 */5 * * * *}", zone = "UTC")
    public ResultadoRotinaSla executar() {
        ResultadoRotinaSla resultado = sla.recalcularAtivos();
        LOG.info("Rotina de SLA: {} acompanhamentos avaliados e {} alertas", resultado.avaliados(),
                resultado.alertas());
        return resultado;
    }
}
