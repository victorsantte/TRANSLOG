package com.translog.wms.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.wms.domain.Doca;

public interface DocaRepository extends JpaRepository<Doca, Long> {

    List<Doca> findByCentroIdOrderByCodigo(Long idCd);

    boolean existsByCentroIdAndCodigo(Long idCd, String codigo);

    boolean existsByCentroIdAndCodigoAndIdNot(Long idCd, String codigo, Long id);
}
