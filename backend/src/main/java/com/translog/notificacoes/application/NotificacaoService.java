package com.translog.notificacoes.application;

import java.time.Clock;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.notificacoes.domain.GeracaoDeNotificacao;
import com.translog.notificacoes.domain.GeracaoDeNotificacao.Regra;
import com.translog.notificacoes.domain.Notificacao;
import com.translog.notificacoes.domain.NotificacaoDestinatario;
import com.translog.notificacoes.domain.TipoEventoNotificacao;
import com.translog.notificacoes.infrastructure.NotificacaoDestinatarioRepository;
import com.translog.notificacoes.infrastructure.NotificacaoRepository;
import com.translog.notificacoes.infrastructure.RegraNotificacaoRepository;

@Service
@Transactional
public class NotificacaoService {

    public record NotificacaoView(Long id, String tipo, String severidade, String titulo, String mensagem,
            boolean lida, String dataCriacao) {
    }

    private final NotificacaoRepository notificacoes;
    private final NotificacaoDestinatarioRepository destinatarios;
    private final RegraNotificacaoRepository regras;
    private final UsuariosDoPerfil usuarios;
    private final Clock relogio;

    public NotificacaoService(NotificacaoRepository notificacoes, NotificacaoDestinatarioRepository destinatarios,
            RegraNotificacaoRepository regras, UsuariosDoPerfil usuarios, Clock relogio) {
        this.notificacoes = notificacoes;
        this.destinatarios = destinatarios;
        this.regras = regras;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    /** Idempotente: a mesma origem não cria uma segunda notificação. */
    public boolean registrar(MensagemDeEvento mensagem) {
        TipoEventoNotificacao tipo = TipoEventoNotificacao.valueOf(mensagem.tipo());
        boolean jaExiste = notificacoes.existsByTipoEventoAndEntidadeOrigemAndIdEntidadeOrigem(tipo,
                mensagem.entidade(), mensagem.id());
        List<Regra> ativas = regras.findAll().stream()
                .map(r -> new Regra(r.getTipoEvento(), r.getIdPerfil(), r.getAntecedenciaDias(), r.isAtiva()))
                .toList();
        var rascunho = GeracaoDeNotificacao.gerar(tipo, ativas, jaExiste);
        if (rascunho.isEmpty()) {
            return false;
        }
        List<Long> ids = usuarios.ativos(rascunho.get().idsPerfis());
        if (ids.isEmpty()) {
            return false;
        }
        Notificacao notificacao = new Notificacao(tipo, rascunho.get().severidade(), mensagem.titulo(),
                mensagem.mensagem(), mensagem.entidade(), mensagem.id(), relogio.instant());
        ids.forEach(notificacao::adicionarDestinatario);
        notificacoes.saveAndFlush(notificacao);
        return true;
    }

    @Transactional(readOnly = true)
    public Page<NotificacaoView> minhas(Long idUsuario, Pageable pageable) {
        return destinatarios.findByIdUsuario(idUsuario, pageable).map(NotificacaoService::visao);
    }

    @Transactional(readOnly = true)
    public long naoLidas(Long idUsuario) {
        return destinatarios.countByIdUsuarioAndLidaFalse(idUsuario);
    }

    public NotificacaoView marcarLida(Long idNotificacao, Long idUsuario) {
        NotificacaoDestinatario destino = destinatarios.findByNotificacaoIdAndIdUsuario(idNotificacao, idUsuario)
                .orElseThrow(() -> new NaoEncontradoException("Notificação não encontrada"));
        destino.marcarLida(relogio.instant());
        destinatarios.flush();
        return visao(destino);
    }

    private static NotificacaoView visao(NotificacaoDestinatario d) {
        Notificacao n = d.getNotificacao();
        return new NotificacaoView(n.getId(), n.getTipoEvento().name(), n.getSeveridade().name(), n.getTitulo(),
                n.getMensagem(), d.isLida(), n.getDataCriacao().toString());
    }
}
