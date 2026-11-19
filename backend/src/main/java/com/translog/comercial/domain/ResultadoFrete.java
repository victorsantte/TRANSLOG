package com.translog.comercial.domain;

import java.math.BigDecimal;

/** Frete calculado: valor do tipo de cálculo, ad valorem e total (todos com duas casas). */
public record ResultadoFrete(Long idRegra, TipoCalculo tipoCalculo, BigDecimal valorFrete, BigDecimal adValorem,
        BigDecimal total) {
}
