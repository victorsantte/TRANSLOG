package com.translog.notificacoes.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.notificacoes.domain.RegraNotificacao;

public interface RegraNotificacaoRepository extends JpaRepository<RegraNotificacao, Long> {

    List<RegraNotificacao> findAll();
}
