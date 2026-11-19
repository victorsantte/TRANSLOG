package com.translog.rastreabilidade.application;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.rastreabilidade.domain.Ocorrencia;
import com.translog.rastreabilidade.domain.TipoOcorrencia;
import com.translog.rastreabilidade.infrastructure.OcorrenciaRepository;
import com.translog.viagens.application.OcorrenciasDaViagem;
import com.translog.viagens.domain.ResultadoFinal;

/** Implementação real da interface de fechamento da viagem (RN-05, RN-08): a ocorrência final de cada carga. */
@Service
@Transactional(readOnly = true)
public class OcorrenciasDaViagemService implements OcorrenciasDaViagem {

    private static final Map<TipoOcorrencia, ResultadoFinal> RESULTADOS = new EnumMap<>(Map.of(
            TipoOcorrencia.ENTREGUE, ResultadoFinal.ENTREGUE,
            TipoOcorrencia.AVARIA, ResultadoFinal.AVARIADO,
            TipoOcorrencia.DEVOLUCAO, ResultadoFinal.DEVOLVIDO));

    private final OcorrenciaRepository ocorrencias;

    public OcorrenciasDaViagemService(OcorrenciaRepository ocorrencias) {
        this.ocorrencias = ocorrencias;
    }

    @Override
    public Map<Long, ResultadoFinal> finaisPorPedido(Long idViagem) {
        Map<Long, ResultadoFinal> finais = new HashMap<>();
        for (Ocorrencia o : ocorrencias.findByIdViagemOrderByIdAsc(idViagem)) {
            ResultadoFinal resultado = RESULTADOS.get(o.getTipo());
            if (resultado != null) {
                finais.put(o.getIdPedido(), resultado);
            }
        }
        return finais;
    }
}
