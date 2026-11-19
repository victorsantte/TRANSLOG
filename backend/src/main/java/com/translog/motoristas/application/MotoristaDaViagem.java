package com.translog.motoristas.application;

import java.util.Optional;
import java.util.UUID;

/** Interface do contexto de motoristas para viagens: identificação e vínculo com o usuário do sistema. */
public interface MotoristaDaViagem {

    record Resumo(UUID publicId, String nome) {
    }

    Resumo resumo(Long idMotorista);

    /** Id do motorista vinculado ao usuário, se houver (o motorista só vê as próprias viagens). */
    Optional<Long> idPorUsuario(Long idUsuario);
}
