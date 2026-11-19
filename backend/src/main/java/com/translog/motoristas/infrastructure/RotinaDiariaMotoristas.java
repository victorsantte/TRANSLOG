package com.translog.motoristas.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.translog.motoristas.application.MotoristaService;
import com.translog.motoristas.application.MotoristaViews.ResultadoRotina;

/** Job diário simples (03:15 UTC): recalcula a situação (VALIDO/VENCIDO) dos documentos dos motoristas. */
@Component
public class RotinaDiariaMotoristas {

    private static final Logger LOG = LoggerFactory.getLogger(RotinaDiariaMotoristas.class);

    private final MotoristaService motoristas;

    public RotinaDiariaMotoristas(MotoristaService motoristas) {
        this.motoristas = motoristas;
    }

    @Scheduled(cron = "${translog.rotinas.recalculo-diario-motoristas-cron:0 15 3 * * *}", zone = "UTC")
    public ResultadoRotina executar() {
        ResultadoRotina resultado = motoristas.recalcularSituacoes();
        LOG.info("Rotina diária dos motoristas: {} documentos atualizados", resultado.documentosAtualizados());
        return resultado;
    }
}
