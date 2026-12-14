package com.translog.notificacoes.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.translog.notificacoes.application.MensagemDeEvento;

import tools.jackson.databind.json.JsonMapper;

@Component
public class PublicadorDeEventos {

    private static final Logger log = LoggerFactory.getLogger(PublicadorDeEventos.class);

    private final RabbitTemplate rabbit;
    private final JsonMapper json;

    public PublicadorDeEventos(RabbitTemplate rabbit, JsonMapper json) {
        this.rabbit = rabbit;
        this.json = json;
    }

    public void publicar(MensagemDeEvento mensagem) {
        try {
            rabbit.convertAndSend(MensageriaConfig.EXCHANGE, MensageriaConfig.CHAVE, json.writeValueAsString(mensagem));
        } catch (RuntimeException e) {
            log.error("Falha ao publicar evento {} de {}#{} na fila {}: {}", mensagem.tipo(), mensagem.entidade(),
                    mensagem.id(), MensageriaConfig.FILA, e.getMessage(), e);
        }
    }
}
