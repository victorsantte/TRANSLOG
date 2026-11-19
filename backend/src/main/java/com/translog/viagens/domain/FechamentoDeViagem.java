package com.translog.viagens.domain;

import java.util.ArrayList;
import java.util.List;

import com.translog.comum.domain.RegraDeNegocioException;

/**
 * RN-05 e RN-08. São consistentes: a RN-05 exige uma ocorrência final por carga (e, para AVARIADO, nenhuma avaria
 * PENDENTE); a RN-08 impede o fechamento com avaria sem tratamento em qualquer carga. Aplica-se a mais ampla (RN-08),
 * que contém a restrição da RN-05. Pedidos cancelados saem da viagem e não entram na verificação.
 */
public final class FechamentoDeViagem {

    public record CargaParaFechamento(Long idPedido, String numero, ResultadoFinal resultado,
            boolean avariaPendente) {
    }

    public static void exigirFechavel(List<CargaParaFechamento> cargas) {
        List<String> pendencias = new ArrayList<>();
        for (CargaParaFechamento carga : cargas) {
            if (carga.resultado() == null) {
                pendencias.add("pedido " + carga.numero() + " sem ocorrência final (entregue, avariada ou devolvida)");
            }
            if (carga.avariaPendente()) {
                pendencias.add("pedido " + carga.numero() + " com avaria pendente de tratamento");
            }
        }
        if (!pendencias.isEmpty()) {
            throw new RegraDeNegocioException(
                    "A viagem não pode ser finalizada (RN-05, RN-08): " + String.join("; ", pendencias));
        }
    }

    private FechamentoDeViagem() {
    }
}
