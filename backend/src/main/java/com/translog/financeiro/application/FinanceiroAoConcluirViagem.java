package com.translog.financeiro.application;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.translog.viagens.application.ViagemConcluida;

/** Etapa 7: faturamento, encerramento de MDF-e e CIOT na mesma transação da finalização da viagem. */
@Component
public class FinanceiroAoConcluirViagem {

    private final FaturamentoService faturamentos;
    private final DocumentoFiscalService documentos;
    private final CiotEValeService ciotEVale;

    public FinanceiroAoConcluirViagem(FaturamentoService faturamentos, DocumentoFiscalService documentos,
            CiotEValeService ciotEVale) {
        this.faturamentos = faturamentos;
        this.documentos = documentos;
        this.ciotEVale = ciotEVale;
    }

    @EventListener
    public void aoConcluir(ViagemConcluida evento) {
        faturamentos.aoConcluirViagem(evento);
        documentos.encerrarMdfeDaViagem(evento.idViagem());
        ciotEVale.encerrarCiot(evento.idViagem());
    }
}