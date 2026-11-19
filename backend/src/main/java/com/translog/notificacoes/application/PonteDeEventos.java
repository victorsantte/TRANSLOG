package com.translog.notificacoes.application;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.translog.notificacoes.infrastructure.PublicadorDeEventos;
import com.translog.rastreabilidade.application.AlertaDeSla;
import com.translog.rastreabilidade.application.DesvioDeRota;

/** Publica na fila só depois do commit, para a notificação não nascer de uma transação desfeita. */
@Component
public class PonteDeEventos {

    private final PublicadorDeEventos publicador;

    public PonteDeEventos(PublicadorDeEventos publicador) {
        this.publicador = publicador;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sla(AlertaDeSla evento) {
        publicador.publicar(new MensagemDeEvento("SLA_EM_RISCO", "sla_acompanhamento", evento.idSla(),
                "SLA em risco", "O pedido " + evento.idPedido() + " está " + evento.status()
                        + " (restam " + evento.tempoRestantePct() + "%)."));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void desvio(DesvioDeRota evento) {
        publicador.publicar(new MensagemDeEvento("DESVIO_ROTA", "ocorrencia", evento.idOcorrencia(),
                "Desvio de rota", "Atraso registrado no pedido " + evento.idPedido() + ": " + evento.descricao()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void avisos(AvisosDoDia evento) {
        for (MensagemDeEvento mensagem : evento.mensagens()) {
            publicador.publicar(mensagem);
        }
    }
}
