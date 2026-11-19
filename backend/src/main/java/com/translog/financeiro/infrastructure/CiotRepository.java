package com.translog.financeiro.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.financeiro.domain.Ciot;

public interface CiotRepository extends JpaRepository<Ciot, Long> {

    Optional<Ciot> findByIdViagem(Long idViagem);

    boolean existsByNumero(String numero);
}
