package com.translog.wms.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.wms.domain.PosicaoEstoque;

public interface PosicaoEstoqueRepository extends JpaRepository<PosicaoEstoque, Long> {

    Page<PosicaoEstoque> findByCentroId(Long idCd, Pageable pageable);

    boolean existsByCentroIdAndCodigo(Long idCd, String codigo);

    boolean existsByCentroIdAndCodigoAndIdNot(Long idCd, String codigo, Long id);
}
