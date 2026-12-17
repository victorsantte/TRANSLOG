package com.translog.motoristas.infrastructure;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.motoristas.domain.EscalaDescanso;

public interface EscalaDescansoRepository extends JpaRepository<EscalaDescanso, Long> {

    List<EscalaDescanso> findByMotoristaIdAndDataInicioDescansoGreaterThanEqual(Long idMotorista, Instant desde);

    Optional<EscalaDescanso> findByIdAndMotoristaId(Long id, Long idMotorista);

    boolean existsByMotoristaIdAndDataFimDescansoIsNull(Long idMotorista);

    Optional<EscalaDescanso> findFirstByMotoristaIdAndDataFimDescansoIsNull(Long idMotorista);
}
