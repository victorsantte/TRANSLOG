package com.translog.motoristas.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.motoristas.domain.RegraJornada;

public interface RegraJornadaRepository extends JpaRepository<RegraJornada, Long> {

    Optional<RegraJornada> findFirstByAtivaTrueOrderByVigenciaInicioDescIdDesc();
}
