package com.translog.notificacoes.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.notificacoes.domain.Notificacao;
import com.translog.notificacoes.domain.TipoEventoNotificacao;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    boolean existsByTipoEventoAndEntidadeOrigemAndIdEntidadeOrigem(TipoEventoNotificacao tipo, String entidade,
            Long idEntidade);
}
