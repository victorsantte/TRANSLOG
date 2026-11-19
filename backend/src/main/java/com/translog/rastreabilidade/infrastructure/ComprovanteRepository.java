package com.translog.rastreabilidade.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.rastreabilidade.domain.ComprovanteEntrega;

public interface ComprovanteRepository extends JpaRepository<ComprovanteEntrega, Long> {
}
