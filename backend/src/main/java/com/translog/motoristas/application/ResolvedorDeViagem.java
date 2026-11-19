package com.translog.motoristas.application;

import java.util.Optional;
import java.util.UUID;

/** Resolve o id interno de uma viagem pelo public_id (o contexto de viagens fornece o dado). */
public interface ResolvedorDeViagem {

    Optional<Long> idPorPublicId(UUID publicId);
}
