package com.translog.viagens.domain;

import java.util.Collection;
import java.util.stream.Collectors;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.TipoCarga;

/**
 * RN-06 (premissa): o documento cita tipo, peso, destino e janela mas não detalha o critério. Regra adotada: carga
 * PERIGOSA só viaja com outras PERIGOSAS. O peso já é limitado pela RN-04; destinos diferentes são o objetivo da
 * consolidação (RF-10) e a janela de entrega é validada no cadastro do pedido.
 */
public final class CompatibilidadeDeCargas {

    public static void verificar(Collection<CargaDoPedido> cargas) {
        boolean temPerigosa = cargas.stream().anyMatch(c -> c.tipo() == TipoCarga.PERIGOSA);
        boolean temOutroTipo = cargas.stream().anyMatch(c -> c.tipo() != TipoCarga.PERIGOSA);
        if (temPerigosa && temOutroTipo) {
            String pedidos = cargas.stream().map(c -> c.numero() + " (" + c.tipo() + ")")
                    .collect(Collectors.joining(", "));
            throw new RegraDeNegocioException(
                    "Carga PERIGOSA não pode ser consolidada com outros tipos de carga (RN-06): " + pedidos);
        }
    }

    private CompatibilidadeDeCargas() {
    }
}
