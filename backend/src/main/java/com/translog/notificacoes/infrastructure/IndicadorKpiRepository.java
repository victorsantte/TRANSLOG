package com.translog.notificacoes.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.notificacoes.domain.IndicadorKpi;

public interface IndicadorKpiRepository extends JpaRepository<IndicadorKpi, Long> {
}
