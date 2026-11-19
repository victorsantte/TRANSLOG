package com.translog.viagens.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.translog.motoristas.application.ResolvedorDeViagem;

/** Implementação real do porto usado por motoristas (jornada) para localizar a viagem. */
@Component
public class ResolvedorDeViagemPorRepositorio implements ResolvedorDeViagem {

    private final ViagemRepository viagens;

    public ResolvedorDeViagemPorRepositorio(ViagemRepository viagens) {
        this.viagens = viagens;
    }

    @Override
    public Optional<Long> idPorPublicId(UUID publicId) {
        return viagens.idPorPublicId(publicId);
    }
}
