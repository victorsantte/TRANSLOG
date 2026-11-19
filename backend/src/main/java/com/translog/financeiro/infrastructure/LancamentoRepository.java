package com.translog.financeiro.infrastructure;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.translog.financeiro.domain.LancamentoFinanceiro;
import com.translog.financeiro.domain.StatusLancamento;

public interface LancamentoRepository
        extends JpaRepository<LancamentoFinanceiro, Long>, JpaSpecificationExecutor<LancamentoFinanceiro> {

    List<LancamentoFinanceiro> findByIdFaturamento(Long idFaturamento);

    List<LancamentoFinanceiro> findByIdCusto(Long idCusto);

    List<LancamentoFinanceiro> findByStatusAndDataVencimentoBeforeOrderByIdAsc(StatusLancamento status,
            LocalDate limite);
}
