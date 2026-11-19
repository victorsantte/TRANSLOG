package com.translog.viagens.application;

/** Viagem PLANEJADA cancelada. O espelho vigente, se houver, passa a CANCELADO. */
public record ViagemCancelada(Long idViagem) {
}
