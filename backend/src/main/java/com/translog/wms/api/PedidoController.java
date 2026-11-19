package com.translog.wms.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.comum.domain.TipoCarga;
import com.translog.wms.api.WmsRequests.EnderecoRequest;
import com.translog.wms.api.WmsRequests.ItemRequest;
import com.translog.wms.api.WmsRequests.ParteRequest;
import com.translog.wms.application.PedidoService;
import com.translog.wms.application.PedidoService.Envolvidos;
import com.translog.wms.application.WmsViews.PedidoResumo;
import com.translog.wms.application.WmsViews.PedidoView;
import com.translog.wms.domain.PedidoTransporte.DadosPedido;
import com.translog.wms.domain.StatusPedido;
import com.translog.wms.domain.Tomador;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Pedidos de transporte (RF-05, RF-06). Identificados pelo public_id. */
@RestController
@RequestMapping("/api/v1/pedidos")
@Tag(name = "WMS - Pedidos de transporte")
public class PedidoController {

    private static final String PEDIDO = "hasAuthority('PEDIDO_GERENCIAR')";
    private static final String LEITURA = "hasAnyAuthority('PEDIDO_GERENCIAR','ARMAZEM_GERENCIAR','VIAGEM_GERENCIAR')";

    public record CriarPedidoRequest(@NotNull Long idCliente, @NotNull Long idCd, @NotNull TipoCarga tipoCarga,
            @NotNull Instant janelaEntregaInicio, @NotNull Instant janelaEntregaFim, Tomador tomador,
            @NotNull @Valid EnderecoRequest origem, @NotNull @Valid EnderecoRequest destino,
            @NotNull @Valid ParteRequest remetente, @NotNull @Valid ParteRequest destinatario,
            @Valid ParteRequest parteTomadora, @NotEmpty List<@Valid ItemRequest> itens) {
        DadosPedido dados() {
            return PedidoController.dados(tipoCarga, janelaEntregaInicio, janelaEntregaFim, tomador, itens);
        }

        Envolvidos envolvidos() {
            return PedidoController.envolvidos(origem, destino, remetente, destinatario, parteTomadora);
        }
    }

    public record EditarPedidoRequest(@NotNull TipoCarga tipoCarga, @NotNull Instant janelaEntregaInicio,
            @NotNull Instant janelaEntregaFim, Tomador tomador, @NotNull @Valid EnderecoRequest origem,
            @NotNull @Valid EnderecoRequest destino, @NotNull @Valid ParteRequest remetente,
            @NotNull @Valid ParteRequest destinatario, @Valid ParteRequest parteTomadora,
            @NotEmpty List<@Valid ItemRequest> itens) {
        DadosPedido dados() {
            return PedidoController.dados(tipoCarga, janelaEntregaInicio, janelaEntregaFim, tomador, itens);
        }

        Envolvidos envolvidos() {
            return PedidoController.envolvidos(origem, destino, remetente, destinatario, parteTomadora);
        }
    }

    private static DadosPedido dados(TipoCarga tipoCarga, Instant inicio, Instant fim, Tomador tomador,
            List<ItemRequest> itens) {
        return new DadosPedido(tipoCarga, inicio, fim, tomador == null ? Tomador.REMETENTE : tomador,
                itens.stream().map(ItemRequest::dados).toList());
    }

    private static Envolvidos envolvidos(EnderecoRequest origem, EnderecoRequest destino, ParteRequest remetente,
            ParteRequest destinatario, ParteRequest parteTomadora) {
        return new Envolvidos(origem.dados(), destino.dados(), remetente.dados(), destinatario.dados(),
                parteTomadora == null ? null : parteTomadora.dados());
    }

    private final PedidoService pedidos;

    public PedidoController(PedidoService pedidos) {
        this.pedidos = pedidos;
    }

    @GetMapping
    @PreAuthorize(LEITURA)
    @Operation(summary = "Lista pedidos (paginado), com filtro opcional por status e cliente")
    public Page<PedidoResumo> listar(@RequestParam(required = false) StatusPedido status,
            @RequestParam(required = false) Long idCliente,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return pedidos.listar(status, idCliente, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Detalha o pedido com itens e partes")
    public PedidoView obter(@PathVariable UUID id) {
        return pedidos.obter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(PEDIDO)
    @Operation(summary = "Registra o pedido de transporte (nasce AGUARDANDO_CONSOLIDACAO)")
    public PedidoView criar(@Valid @RequestBody CriarPedidoRequest pedido) {
        return pedidos.criar(pedido.idCliente(), pedido.idCd(), pedido.dados(), pedido.envolvidos());
    }

    @PutMapping("/{id}")
    @PreAuthorize(PEDIDO)
    @Operation(summary = "Edita o pedido até antes de EM_ROTA (RF-06, RN-03)")
    public PedidoView editar(@PathVariable UUID id, @Valid @RequestBody EditarPedidoRequest pedido) {
        return pedidos.editar(id, pedido.dados(), pedido.envolvidos());
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize(PEDIDO)
    @Operation(summary = "Cancela o pedido até antes de EM_ROTA; recalcula a viagem vinculada (RN-09)")
    public PedidoView cancelar(@PathVariable UUID id) {
        return pedidos.cancelar(id);
    }
}
