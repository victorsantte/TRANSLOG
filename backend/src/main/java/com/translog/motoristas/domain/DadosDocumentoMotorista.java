package com.translog.motoristas.domain;

import java.time.LocalDate;

/** Dados de CNH ou exame toxicológico. A emissão ausente vale a data de hoje. */
public record DadosDocumentoMotorista(TipoDocumentoMotorista tipo, String numero, CategoriaCnh categoria,
        LocalDate dataEmissao, LocalDate dataValidade) {
}
