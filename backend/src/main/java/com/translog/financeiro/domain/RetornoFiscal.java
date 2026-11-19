package com.translog.financeiro.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cobertura fiscal de uma viagem pelos documentos registrados (RF-22, RF-23): um MDF-e para a viagem e um CT-e para
 * cada pedido. Documento cancelado não conta. A NF-e é registrada, mas não é exigida.
 */
public final class RetornoFiscal {

    public record DocumentoRegistrado(TipoDocumentoFiscal tipo, Long idPedido, boolean valido) {
    }

    /** Pendências que impedem o início da viagem (RN-14); vazio quando há MDF-e e CT-e de todos os pedidos. */
    public static List<String> pendenciasParaIniciar(Collection<DocumentoRegistrado> documentos,
            Collection<PedidoDaViagem> pedidos) {
        List<String> pendencias = new ArrayList<>();
        if (!temMdfe(documentos)) {
            pendencias.add("MDF-e da viagem não registrado");
        }
        Set<Long> comCte = pedidosComCte(documentos);
        for (PedidoDaViagem pedido : pedidos) {
            if (!comCte.contains(pedido.id())) {
                pendencias.add("CT-e do pedido " + pedido.numero() + " não registrado");
            }
        }
        return pendencias;
    }

    public record PedidoDaViagem(Long id, String numero) {
    }

    /** Sem documentos o espelho está GERADO; MDF-e e todos os CT-e: CONCLUIDO; qualquer coisa entre: parcial. */
    public static StatusEspelho apurar(Collection<DocumentoRegistrado> documentos,
            Collection<PedidoDaViagem> pedidos) {
        if (documentos.stream().noneMatch(DocumentoRegistrado::valido)) {
            return StatusEspelho.GERADO;
        }
        return pendenciasParaIniciar(documentos, pedidos).isEmpty() ? StatusEspelho.CONCLUIDO
                : StatusEspelho.RETORNO_PARCIAL;
    }

    private static boolean temMdfe(Collection<DocumentoRegistrado> documentos) {
        return documentos.stream().anyMatch(d -> d.valido() && d.tipo() == TipoDocumentoFiscal.MDFE);
    }

    private static Set<Long> pedidosComCte(Collection<DocumentoRegistrado> documentos) {
        return documentos.stream().filter(d -> d.valido() && d.tipo() == TipoDocumentoFiscal.CTE)
                .map(DocumentoRegistrado::idPedido).collect(Collectors.toSet());
    }

    private RetornoFiscal() {
    }
}
