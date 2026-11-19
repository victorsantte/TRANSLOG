package com.translog.wms.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.wms.domain.Parte;

public interface ParteRepository extends JpaRepository<Parte, Long> {

    Optional<Parte> findByDocumento(String documento);
}
