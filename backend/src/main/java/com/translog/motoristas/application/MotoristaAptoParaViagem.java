package com.translog.motoristas.application;

import java.util.UUID;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.RegraDeNegocioException;

/** Interface do contexto de motoristas para o contexto de viagens (RN-07, RN-12). */
public interface MotoristaAptoParaViagem {

    /** Avalia a aptidão do motorista (id interno), com todos os motivos de inaptidão. */
    Aptidao avaliar(Long idMotorista);

    /** Resolve o id interno a partir do public_id exposto pela API. */
    Long idPorPublicId(UUID publicId);

    default void exigirApto(Long idMotorista) {
        Aptidao aptidao = avaliar(idMotorista);
        if (!aptidao.apto()) {
            throw new RegraDeNegocioException("Motorista inapto para viagem: " + aptidao.mensagem());
        }
    }
}
