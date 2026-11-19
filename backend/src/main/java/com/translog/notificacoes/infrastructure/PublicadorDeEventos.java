package com.translog.notificacoes.infrastructure;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.translog.notificacoes.application.MensagemDeEvento;

import tools.jackson.databind.json.JsonMapper;

@Component
public class PublicadorDeEventos {

    private final RabbitTemplate rabbit;
    private final JsonMapper json;

    public PublicadorDeEventos(RabbitTemplate rabbit, JsonMapper json) {
        this.rabbit = rabbit;
        this.json = json;
    }

    public void publicar(MensagemDeEvento mensagem) {
        rabbit.convertAndSend(MensageriaConfig.EXCHANGE, MensageriaConfig.CHAVE, json.writeValueAsString(mensagem));
    }
}
