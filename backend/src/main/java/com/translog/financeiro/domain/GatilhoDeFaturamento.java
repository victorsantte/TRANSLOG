package com.translog.financeiro.domain;

import java.util.List;
import java.util.Set;

/**
 * RN-13: o faturamento de um cliente na viagem só sai quando todos os pedidos dele têm status definitivo. Pedido
 * ENTREGUE ou DEVOLVIDO é cobrado; AVARIADO é definitivo, mas não gera cobrança automática. Sem nenhum pedido
 * cobrável não há faturamento.
 */
public final class GatilhoDeFaturamento {

    private static final Set<String> COBRAVEIS = Set.of("ENTREGUE", "DEVOLVIDO");
    private static final Set<String> DEFINITIVOS = Set.of("ENTREGUE", "DEVOLVIDO", "AVARIADO");

    public record PedidoNaViagem(Long id, String numero, String status) {
    }

    public record Decisao(boolean gerar, List<PedidoNaViagem> cobraveis, List<PedidoNaViagem> semCobranca,
            String motivo) {
    }

    public static Decisao avaliar(List<PedidoNaViagem> pedidosDoCliente) {
        if (pedidosDoCliente.isEmpty()) {
            return negar("O cliente não tem pedidos na viagem");
        }
        for (PedidoNaViagem p : pedidosDoCliente) {
            if (!DEFINITIVOS.contains(p.status())) {
                return negar("O pedido " + p.numero() + " está " + p.status() + ", sem status definitivo");
            }
        }
        List<PedidoNaViagem> cobraveis = pedidosDoCliente.stream().filter(p -> COBRAVEIS.contains(p.status()))
                .toList();
        List<PedidoNaViagem> semCobranca = pedidosDoCliente.stream().filter(p -> !COBRAVEIS.contains(p.status()))
                .toList();
        if (cobraveis.isEmpty()) {
            return new Decisao(false, cobraveis, semCobranca,
                    "Todos os pedidos do cliente estão AVARIADOS: sem cobrança automática");
        }
        return new Decisao(true, cobraveis, semCobranca, "");
    }

    private static Decisao negar(String motivo) {
        return new Decisao(false, List.of(), List.of(), motivo);
    }

    private GatilhoDeFaturamento() {
    }
}
