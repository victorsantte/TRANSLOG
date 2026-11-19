package com.translog.comercial.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/** Interface do comercial para a rastreabilidade: prazo e alerta de SLA do contrato (RN-15). */
public interface ContratosParaSla {

    record ContratoDeSla(Long idContrato, int prazoSlaHoras, BigDecimal percentualAlerta) {
    }

    /** Contrato vigente do cliente na data; havendo mais de um, o de início mais recente. */
    Optional<ContratoDeSla> vigenteDoCliente(Long idCliente, LocalDate data);

    Optional<ContratoDeSla> porId(Long idContrato);
}
