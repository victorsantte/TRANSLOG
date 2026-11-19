package com.translog.financeiro.infrastructure;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.financeiro.domain.CustoViagem;

public interface CustoRepository extends JpaRepository<CustoViagem, Long> {

    List<CustoViagem> findByIdViagemOrderByIdAsc(Long idViagem);

    Optional<CustoViagem> findByIdAndIdViagem(Long id, Long idViagem);
}
