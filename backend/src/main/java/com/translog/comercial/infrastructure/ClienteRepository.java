package com.translog.comercial.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.comercial.domain.ClienteEmbarcador;

public interface ClienteRepository extends JpaRepository<ClienteEmbarcador, Long> {

    boolean existsByCnpj(String cnpj);

    boolean existsByCnpjAndIdNot(String cnpj, Long id);
}
