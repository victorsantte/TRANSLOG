package com.translog.frota.domain;

import java.time.LocalDate;

/** Situação de um documento do veículo, calculada pelo vencimento (RF-12, RN-10). */
public enum SituacaoDocumento {
    REGULAR, PENDENTE, VENCIDO;

    /** Dias antes do vencimento a partir dos quais o documento fica PENDENTE (premissa, ver DECISOES.md). */
    public static final int DIAS_DE_AVISO = 30;

    public static SituacaoDocumento calcular(LocalDate vencimento, LocalDate hoje) {
        if (vencimento.isBefore(hoje)) {
            return VENCIDO;
        }
        if (!vencimento.isAfter(hoje.plusDays(DIAS_DE_AVISO))) {
            return PENDENTE;
        }
        return REGULAR;
    }
}
