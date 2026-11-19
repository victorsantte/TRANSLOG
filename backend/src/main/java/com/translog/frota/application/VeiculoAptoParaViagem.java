package com.translog.frota.application;

import java.util.UUID;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.RegraDeNegocioException;

/** Interface do contexto de frota para o contexto de viagens (RN-07, RN-10, RN-11). */
public interface VeiculoAptoParaViagem {

    /** Avalia a aptidão do veículo (id interno), com todos os motivos de bloqueio. */
    Aptidao avaliar(Long idVeiculo);

    /** Resolve o id interno a partir do public_id exposto pela API. */
    Long idPorPublicId(UUID publicId);

    default void exigirApto(Long idVeiculo) {
        Aptidao aptidao = avaliar(idVeiculo);
        if (!aptidao.apto()) {
            throw new RegraDeNegocioException("Veículo inapto para viagem: " + aptidao.mensagem());
        }
    }
}
