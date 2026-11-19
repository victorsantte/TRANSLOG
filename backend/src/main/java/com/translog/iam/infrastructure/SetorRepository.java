package com.translog.iam.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.iam.domain.Setor;

public interface SetorRepository extends JpaRepository<Setor, Long> {

    Optional<Setor> findByNome(String nome);
}
