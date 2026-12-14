package com.translog.notificacoes.api;

import java.time.Clock;
import java.time.ZoneId;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.UsuarioAtual;
import com.translog.notificacoes.infrastructure.ConsultaPainel;

@RestController
public class PainelController {
    private final ConsultaPainel consulta;
    private final UsuarioAtual usuario;
    private final Clock clock;

    public PainelController(ConsultaPainel consulta, UsuarioAtual usuario, Clock clock) {
        this.consulta = consulta;
        this.usuario = usuario;
        this.clock = clock;
    }

    public enum Janela {
        SEMANA(7), MES(30), TRIMESTRE(90), SEMESTRE(180);
        final int dias;
        Janela(int dias) { this.dias = dias; }
    }

    @GetMapping("/api/v1/dashboard/resumo")
    @PreAuthorize("hasAuthority('DASHBOARD_VISUALIZAR')")
    public Map<String, Object> resumo(@RequestParam(defaultValue = "MES") Janela periodo) {
        var atual = usuario.exigir();
        return consulta.ler(clock.instant().atZone(ZoneId.of("America/Recife")), periodo.dias,
                atual.id(), atual.possui("RELATORIO_FINANCEIRO"), atual.possui("NOTIFICACAO_CONSULTAR"));
    }
}
