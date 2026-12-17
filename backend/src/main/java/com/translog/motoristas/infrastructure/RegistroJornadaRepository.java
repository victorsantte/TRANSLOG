package com.translog.motoristas.infrastructure;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.motoristas.domain.RegistroJornada;

public interface RegistroJornadaRepository extends JpaRepository<RegistroJornada, Long> {

    List<RegistroJornada> findByMotoristaIdAndDataInicioGreaterThanEqual(Long idMotorista, Instant desde);

    List<RegistroJornada> findTop30ByMotoristaIdOrderByDataInicioDesc(Long idMotorista);
}
