package com.translog.wms.api;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.wms.application.LoteService;
import com.translog.wms.application.WmsViews.LoteView;
import com.translog.wms.application.WmsViews.MovimentacaoView;
import com.translog.wms.domain.StatusLote;
import com.translog.wms.domain.TipoMovimentacao;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Lotes e movimentações internas (RF-07). A trilha da carga são as movimentações do lote. */
@RestController
@RequestMapping("/api/v1/lotes")
@Tag(name = "WMS - Lotes e movimentações")
public class LoteController {

    private static final String ARMAZEM = "hasAuthority('ARMAZEM_GERENCIAR')";
    private static final String LEITURA = "hasAnyAuthority('PEDIDO_GERENCIAR','ARMAZEM_GERENCIAR','VIAGEM_GERENCIAR')";

    public record LoteRequest(@NotNull UUID pedidoId) {
    }

    public record MovimentacaoRequest(@NotNull TipoMovimentacao tipo, Long posicaoDestinoId, @NotNull Long docaId,
            @Size(max = 255) String observacao) {
    }

    private final LoteService lotes;

    public LoteController(LoteService lotes) {
        this.lotes = lotes;
    }

    @GetMapping
    @PreAuthorize(LEITURA)
    @Operation(summary = "Lista lotes (paginado), com filtro opcional por pedido e status")
    public Page<LoteView> listar(@RequestParam(required = false) UUID pedidoId,
            @RequestParam(required = false) StatusLote status, Pageable pageable) {
        return lotes.listar(pedidoId, status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Detalha o lote")
    public LoteView obter(@PathVariable Long id) {
        return lotes.obter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Cria o lote de um pedido (status RECEBIDO, sem posição)")
    public LoteView criar(@Valid @RequestBody LoteRequest pedido) {
        return lotes.criar(pedido.pedidoId());
    }

    @PostMapping("/{id}/separacao")
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Inicia a separação do lote armazenado (EM_SEPARACAO)")
    public LoteView iniciarSeparacao(@PathVariable Long id) {
        return lotes.iniciarSeparacao(id);
    }

    @GetMapping("/{id}/movimentacoes")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Trilha de movimentações internas do lote")
    public List<MovimentacaoView> movimentacoes(@PathVariable Long id) {
        return lotes.movimentacoes(id);
    }

    @PostMapping("/{id}/movimentacoes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Registra recebimento, transferência ou expedição; a origem é a posição atual do lote")
    public MovimentacaoView movimentar(@PathVariable Long id, @Valid @RequestBody MovimentacaoRequest pedido) {
        return lotes.movimentar(id, pedido.tipo(), pedido.posicaoDestinoId(), pedido.docaId(), pedido.observacao());
    }
}
