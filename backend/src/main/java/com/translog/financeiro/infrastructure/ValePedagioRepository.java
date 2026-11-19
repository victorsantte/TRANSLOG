package com.translog.financeiro.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.financeiro.domain.ValePedagio;

public interface ValePedagioRepository extends JpaRepository<ValePedagio, Long> {

    List<ValePedagio> findByIdViagemOrderByIdAsc(Long idViagem);
}
