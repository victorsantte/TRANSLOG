package com.translog.financeiro.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.financeiro.domain.EspelhoFiscal;

public interface EspelhoFiscalRepository extends JpaRepository<EspelhoFiscal, Long> {

    Optional<EspelhoFiscal> findByPublicId(UUID publicId);

    List<EspelhoFiscal> findByIdViagemOrderByVersaoDesc(Long idViagem);

    Optional<EspelhoFiscal> findFirstByIdViagemOrderByVersaoDesc(Long idViagem);
}
