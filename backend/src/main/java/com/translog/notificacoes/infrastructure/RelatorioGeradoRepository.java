package com.translog.notificacoes.infrastructure;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.notificacoes.domain.RelatorioGerado;

public interface RelatorioGeradoRepository extends JpaRepository<RelatorioGerado, Long> {

    Optional<RelatorioGerado> findByIdAndIdUsuario(Long id, Long idUsuario);
}
