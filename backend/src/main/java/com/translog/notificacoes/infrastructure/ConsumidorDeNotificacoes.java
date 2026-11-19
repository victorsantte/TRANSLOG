package com.translog.notificacoes.infrastructure;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.translog.notificacoes.application.MensagemDeEvento;
import com.translog.notificacoes.application.NotificacaoService;

import tools.jackson.databind.json.JsonMapper;

@Component
public class ConsumidorDeNotificacoes {

    private final NotificacaoService notificacoes;
    private final JsonMapper json;

    public ConsumidorDeNotificacoes(NotificacaoService notificacoes, JsonMapper json) {
        this.notificacoes = notificacoes;
        this.json = json;
    }

    @RabbitListener(queues = MensageriaConfig.FILA)
    public void consumir(String corpo) {
        notificacoes.registrar(json.readValue(corpo, MensagemDeEvento.class));
    }
}
