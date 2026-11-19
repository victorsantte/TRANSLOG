package com.translog.wms.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.wms.domain.MovimentacaoInterna;

public interface MovimentacaoRepository extends JpaRepository<MovimentacaoInterna, Long> {

    List<MovimentacaoInterna> findByLoteIdOrderByIdAsc(Long idLote);
}
