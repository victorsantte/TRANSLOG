package com.translog.frota.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.frota.domain.ProprietarioVeiculo;

public interface ProprietarioRepository extends JpaRepository<ProprietarioVeiculo, Long> {

    Optional<ProprietarioVeiculo> findFirstByDocumento(String documento);
}
