package com.translog.frota.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.translog.frota.application.FrotaViews.ResultadoRotina;
import com.translog.frota.application.VeiculoService;

/** Job diário simples (03:10 UTC): recalcula a situação dos documentos e o status dos planos de manutenção. */
@Component
public class RotinaDiariaFrota {

    private static final Logger LOG = LoggerFactory.getLogger(RotinaDiariaFrota.class);

    private final VeiculoService veiculos;

    public RotinaDiariaFrota(VeiculoService veiculos) {
        this.veiculos = veiculos;
    }

    @Scheduled(cron = "${translog.rotinas.recalculo-diario-cron:0 10 3 * * *}", zone = "UTC")
    public ResultadoRotina executar() {
        ResultadoRotina resultado = veiculos.recalcularSituacoes();
        LOG.info("Rotina diária da frota: {} documentos e {} planos atualizados", resultado.documentosAtualizados(),
                resultado.planosAtualizados());
        return resultado;
    }
}
