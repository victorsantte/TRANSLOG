package com.translog.financeiro.application;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.translog.viagens.application.ViagemCancelada;
import com.translog.viagens.application.ViagemConcluida;

/** Etapa 7: faturamento e encerramentos na mesma transação da viagem. */
@Component
public class FinanceiroAoConcluirViagem {

    private final FaturamentoService faturamentos;
    private final DocumentoFiscalService documentos;
    private final CiotEValeService ciotEVale;
    private final EspelhoFiscalService espelhos;

    public FinanceiroAoConcluirViagem(FaturamentoService faturamentos, DocumentoFiscalService documentos,
            CiotEValeService ciotEVale, EspelhoFiscalService espelhos) {
        this.faturamentos = faturamentos;
        this.documentos = documentos;
        this.ciotEVale = ciotEVale;
        this.espelhos = espelhos;
    }

    @EventListener
    public void aoConcluir(ViagemConcluida evento) {
        faturamentos.aoConcluirViagem(evento);
        documentos.vincularFaturasDaViagem(evento.idViagem());
        documentos.encerrarMdfeDaViagem(evento.idViagem());
        ciotEVale.encerrarCiot(evento.idViagem());
    }

    @EventListener
    public void aoCancelar(ViagemCancelada evento) {
        espelhos.cancelarVigente(evento.idViagem());
    }
}