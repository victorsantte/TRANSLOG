package com.translog.financeiro.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.translog.financeiro.domain.DocumentoFiscal;

public interface DocumentoFiscalRepository
        extends JpaRepository<DocumentoFiscal, Long>, JpaSpecificationExecutor<DocumentoFiscal> {

    Optional<DocumentoFiscal> findByPublicId(UUID publicId);

    boolean existsByChaveAcesso(String chaveAcesso);

    List<DocumentoFiscal> findByIdViagemOrderByIdAsc(Long idViagem);
}
