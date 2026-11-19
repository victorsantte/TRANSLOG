package com.translog.wms.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.translog.wms.domain.LoteCarga;

public interface LoteRepository extends JpaRepository<LoteCarga, Long>, JpaSpecificationExecutor<LoteCarga> {

    boolean existsByCodigoLote(String codigoLote);

    Optional<LoteCarga> findFirstByPedidoIdOrderByIdDesc(Long idPedido);
}
