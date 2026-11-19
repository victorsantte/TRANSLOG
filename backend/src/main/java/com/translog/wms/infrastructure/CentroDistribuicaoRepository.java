package com.translog.wms.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.wms.domain.CentroDistribuicao;

public interface CentroDistribuicaoRepository extends JpaRepository<CentroDistribuicao, Long> {
}
