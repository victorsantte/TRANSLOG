package com.translog.notificacoes.api;

import java.time.LocalDate;

import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.UsuarioAtual;
import com.translog.iam.domain.UsuarioAutenticado;
import com.translog.notificacoes.application.DashboardService;
import com.translog.notificacoes.application.DashboardService.Painel;
import com.translog.notificacoes.application.NotificacaoService;
import com.translog.notificacoes.application.NotificacaoService.NotificacaoView;
import com.translog.notificacoes.application.RelatorioService;
import com.translog.notificacoes.application.RelatorioService.PedidoRelatorio;
import com.translog.notificacoes.application.RelatorioService.RelatorioView;
import com.translog.notificacoes.domain.FormatoRelatorio;
import com.translog.notificacoes.domain.TipoRelatorio;
import com.translog.notificacoes.infrastructure.ArquivoTabular;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Notificações")
public class NotificacoesController {

    private static final String NOTIFICACAO = "hasAuthority('NOTIFICACAO_CONSULTAR')";
    private static final String PAINEL = "hasAuthority('DASHBOARD_VISUALIZAR')";
    private static final String RELATORIO = "hasAnyAuthority('RELATORIO_OPERACIONAL','RELATORIO_FINANCEIRO')";

    public record GerarRelatorioRequest(@NotNull TipoRelatorio tipo, @NotNull FormatoRelatorio formato,
            @NotNull LocalDate de, LocalDate ate) {
    }

    public record Contagem(long naoLidas) {
    }

    private final NotificacaoService notificacoes;
    private final DashboardService dashboard;
    private final RelatorioService relatorios;
    private final UsuarioAtual usuarioAtual;

    public NotificacoesController(NotificacaoService notificacoes, DashboardService dashboard,
            RelatorioService relatorios, UsuarioAtual usuarioAtual) {
        this.notificacoes = notificacoes;
        this.dashboard = dashboard;
        this.relatorios = relatorios;
        this.usuarioAtual = usuarioAtual;
    }

    @GetMapping("/notificacoes")
    @PreAuthorize(NOTIFICACAO)
    public Page<NotificacaoView> listar(
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return notificacoes.minhas(usuarioAtual.exigir().id(), pageable);
    }

    @GetMapping("/notificacoes/nao-lidas")
    @PreAuthorize(NOTIFICACAO)
    public Contagem naoLidas() {
        return new Contagem(notificacoes.naoLidas(usuarioAtual.exigir().id()));
    }

    @PostMapping("/notificacoes/{id}/lida")
    @PreAuthorize(NOTIFICACAO)
    public NotificacaoView marcarLida(@PathVariable Long id) {
        return notificacoes.marcarLida(id, usuarioAtual.exigir().id());
    }

    @GetMapping("/dashboard")
    @PreAuthorize(PAINEL)
    public Painel dashboard() {
        return dashboard.painel(usuarioAtual.exigir().possui("RELATORIO_FINANCEIRO"));
    }

    @PostMapping("/relatorios")
    @PreAuthorize(RELATORIO)
    public RelatorioView gerar(@Valid @RequestBody GerarRelatorioRequest corpo) {
        UsuarioAutenticado usuario = usuarioAtual.exigir();
        return relatorios.gerar(new PedidoRelatorio(corpo.tipo(), corpo.formato(), corpo.de(), corpo.ate()),
                usuario.id(), usuario.possui("RELATORIO_OPERACIONAL"), usuario.possui("RELATORIO_FINANCEIRO"));
    }

    @GetMapping("/relatorios/{id}/arquivo")
    @PreAuthorize(RELATORIO)
    public ResponseEntity<InputStreamResource> baixar(@PathVariable Long id) {
        UsuarioAutenticado usuario = usuarioAtual.exigir();
        var arquivo = relatorios.abrir(id, usuario.id(), usuario.possui("RELATORIO_OPERACIONAL"),
                usuario.possui("RELATORIO_FINANCEIRO"));
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment")
                .contentType(MediaType.parseMediaType(ArquivoTabular.mime(arquivo.formato())))
                .body(new InputStreamResource(arquivo.conteudo()));
    }
}
