package com.translog.viagens.domain;

import java.math.BigDecimal;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.TipoCarga;

/** Retrato do pedido consolidado numa viagem, com o que as regras de consolidação e o roteiro precisam. */
public record CargaDoPedido(Long idPedido, String numero, Long idCd, TipoCarga tipo, BigDecimal pesoKg,
        BigDecimal volumeM3, Localizacao origem, Localizacao destino) {
}
