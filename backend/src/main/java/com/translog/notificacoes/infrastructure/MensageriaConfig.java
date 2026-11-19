package com.translog.notificacoes.infrastructure;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Uma exchange, uma fila de notificações, uma retentativa (no listener) e uma fila de mensagens mortas. */
@Configuration
public class MensageriaConfig {

    public static final String EXCHANGE = "translog.eventos";
    public static final String FILA = "translog.notificacoes";
    public static final String FILA_MORTA = "translog.notificacoes.dlq";
    public static final String CHAVE = "notificacao";
    public static final String CHAVE_MORTA = "notificacao.morta";

    @Bean
    DirectExchange exchangeDeEventos() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    DirectExchange exchangeMorta() {
        return new DirectExchange(EXCHANGE + ".dlx");
    }

    @Bean
    Queue filaDeNotificacoes() {
        return QueueBuilder.durable(FILA).deadLetterExchange(EXCHANGE + ".dlx").deadLetterRoutingKey(CHAVE_MORTA)
                .build();
    }

    @Bean
    Queue filaMorta() {
        return QueueBuilder.durable(FILA_MORTA).build();
    }

    @Bean
    Binding ligacaoDaFila(Queue filaDeNotificacoes, DirectExchange exchangeDeEventos) {
        return BindingBuilder.bind(filaDeNotificacoes).to(exchangeDeEventos).with(CHAVE);
    }

    @Bean
    Binding ligacaoDaFilaMorta(Queue filaMorta, DirectExchange exchangeMorta) {
        return BindingBuilder.bind(filaMorta).to(exchangeMorta).with(CHAVE_MORTA);
    }
}
