package com.translog.frota.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.frota.domain.Peca;

public interface PecaRepository extends JpaRepository<Peca, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);
}
