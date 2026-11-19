package com.translog.notificacoes.domain;

public enum TipoRelatorio {
    OPERACIONAL, FINANCEIRO, FROTA, SLA;

    public boolean financeiro() {
        return this == FINANCEIRO;
    }
}
