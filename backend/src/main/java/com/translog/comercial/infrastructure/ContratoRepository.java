package com.translog.comercial.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.comercial.domain.ContratoCliente;

public interface ContratoRepository extends JpaRepository<ContratoCliente, Long> {

    boolean existsByNumeroContrato(String numeroContrato);

    List<ContratoCliente> findByClienteIdOrderByDataInicioDesc(Long idCliente);

    boolean existsByNumeroContratoAndIdNot(String numeroContrato, Long id);
}
