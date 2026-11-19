package com.translog.notificacoes.infrastructure;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.translog.notificacoes.domain.NotificacaoDestinatario;

public interface NotificacaoDestinatarioRepository extends JpaRepository<NotificacaoDestinatario, Long> {

    Page<NotificacaoDestinatario> findByIdUsuario(Long idUsuario, Pageable pageable);

    long countByIdUsuarioAndLidaFalse(Long idUsuario);

    Optional<NotificacaoDestinatario> findByNotificacaoIdAndIdUsuario(Long idNotificacao, Long idUsuario);
}
