package com.translog.financeiro.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.translog.financeiro.domain.Faturamento;

public interface FaturamentoRepository extends JpaRepository<Faturamento, Long>, JpaSpecificationExecutor<Faturamento> {

    Optional<Faturamento> findByPublicId(UUID publicId);

    boolean existsByIdViagemAndIdCliente(Long idViagem, Long idCliente);

    boolean existsByNumeroFaturamento(String numero);

    List<Faturamento> findByIdViagemOrderByIdAsc(Long idViagem);
}
