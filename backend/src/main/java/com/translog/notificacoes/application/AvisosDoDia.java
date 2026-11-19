package com.translog.notificacoes.application;

import java.util.List;

public record AvisosDoDia(List<MensagemDeEvento> mensagens) {
}
