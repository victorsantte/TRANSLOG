package com.translog.notificacoes.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.notificacoes.domain.GeracaoDeNotificacao;
import com.translog.notificacoes.domain.GeracaoDeNotificacao.Regra;
import com.translog.notificacoes.infrastructure.RegraNotificacaoRepository;

/** Job diário: documentos no prazo de aviso, manutenção pendente e peça abaixo do mínimo, sem duplicar. */
@Service
public class RotinaDeAlertas {

    private final FontesDeAlerta fontes;
    private final RegraNotificacaoRepository regras;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public RotinaDeAlertas(FontesDeAlerta fontes, RegraNotificacaoRepository regras, ApplicationEventPublisher eventos,
            Clock relogio) {
        this.fontes = fontes;
        this.regras = regras;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    @Scheduled(cron = "${translog.rotinas.alertas-cron:0 30 3 * * *}", zone = "UTC")
    @Transactional
    public int executar() {
        List<Regra> ativas = regras.findAll().stream()
                .map(r -> new Regra(r.getTipoEvento(), r.getIdPerfil(), r.getAntecedenciaDias(), r.isAtiva()))
                .toList();
        LocalDate hoje = LocalDate.now(relogio.withZone(ZoneOffset.UTC));
        List<MensagemDeEvento> mensagens = new ArrayList<>();
        for (var doc : fontes.documentos()) {
            if (GeracaoDeNotificacao.documentoNoPrazoDeAviso(doc.vencimento(), hoje, ativas)) {
                String quando = doc.vencimento().isBefore(hoje) ? "vencido" : "a vencer";
                mensagens.add(new MensagemDeEvento("DOCUMENTO_VENCIDO",
                        GeracaoDeNotificacao.origemDoDocumento(doc.origem(), doc.vencimento()), doc.id(),
                        "Documento " + quando, doc.descricao() + " (" + doc.vencimento() + ")"));
            }
        }
        for (var plano : fontes.manutencoes()) {
            mensagens.add(new MensagemDeEvento("MANUTENCAO_PENDENTE", plano.origem(), plano.id(),
                    "Manutenção pendente", plano.descricao()));
        }
        for (var peca : fontes.pecasAbaixoDoMinimo()) {
            mensagens.add(new MensagemDeEvento("OUTRO", peca.origem(), peca.id(), "Estoque abaixo do mínimo",
                    peca.descricao()));
        }
        eventos.publishEvent(new AvisosDoDia(List.copyOf(mensagens)));
        return mensagens.size();
    }
}
