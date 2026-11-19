package com.translog.viagens.application;

import java.time.Instant;
import java.util.Set;

/** Evento publicado ao finalizar a viagem (RN-05): outros contextos reagem sem que viagens os conheça. */
public record ViagemConcluida(Long idViagem, Long idVeiculo, Long idMotorista, Set<Long> idsPedidos,
        Instant dataFim) {
}
