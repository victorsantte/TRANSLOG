package com.translog.viagens.api;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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

import com.translog.viagens.application.ViagemService;
import com.translog.viagens.application.ViagemService.CriarViagem;
import com.translog.viagens.application.ViagemService.FiltroViagens;
import com.translog.viagens.application.ViagemViews.ViagemResumo;
import com.translog.viagens.application.ViagemViews.ViagemView;
import com.translog.viagens.domain.StatusViagem;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Viagens (RF-09, RF-10, RF-11). Identificadas pelo public_id. */
@RestController
@RequestMapping("/api/v1/viagens")
@Tag(name = "Viagens")
public class ViagemController {

    private static final String GERENCIAR = "hasAuthority('VIAGEM_GERENCIAR')";
    private static final String LEITURA = "hasAnyAuthority('VIAGEM_GERENCIAR','VIAGEM_CONSULTAR')";

    public record CriarViagemRequest(@NotEmpty List<@NotNull UUID> pedidos, @NotNull UUID veiculoId,
            @NotNull UUID motoristaId, @NotNull Long idCd, @NotNull Instant dataSaidaPrevista) {
    }

    public record ReordenarRequest(@NotEmpty List<@NotNull Long> paradas) {
    }

    private final ViagemService viagens;

    public ViagemController(ViagemService viagens) {
        this.viagens = viagens;
    }

    @GetMapping
    @PreAuthorize(LEITURA)
    @Operation(summary = "Lista viagens (paginado) por cliente, período da saída prevista, status e motorista; "
            + "o motorista vê só as próprias")
    public Page<ViagemResumo> listar(@RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) StatusViagem status, @RequestParam(required = false) UUID motoristaId,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return viagens.listar(new FiltroViagens(idCliente, de, ate, status, motoristaId), pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Detalha a viagem com roteiro, pedidos, veículo e motorista")
    public ViagemView obter(@PathVariable UUID id) {
        return viagens.obter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Cria a viagem: consolida pedidos, valida capacidade, compatibilidade, veículo e "
            + "motorista, e gera o roteiro sugerido (RF-09, RF-10)")
    public ViagemView criar(@Valid @RequestBody CriarViagemRequest pedido) {
        return viagens.criar(new CriarViagem(pedido.pedidos(), pedido.veiculoId(), pedido.motoristaId(),
                pedido.idCd(), pedido.dataSaidaPrevista()));
    }

    @PutMapping("/{id}/roteiro")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Reordena as paradas pendentes da viagem PLANEJADA (a sugestão do sistema é preservada)")
    public ViagemView reordenar(@PathVariable UUID id, @Valid @RequestBody ReordenarRequest pedido) {
        return viagens.reordenar(id, pedido.paradas());
    }

    @PostMapping("/{id}/iniciar")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Inicia a viagem: revalida veículo, motorista e documentos fiscais (RN-07, RN-14)")
    public ViagemView iniciar(@PathVariable UUID id) {
        return viagens.iniciar(id);
    }

    @PostMapping("/{id}/finalizar")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Finaliza a viagem: exige ocorrência final em todas as cargas e nenhuma avaria pendente "
            + "(RN-05, RN-08)")
    public ViagemView finalizar(@PathVariable UUID id) {
        return viagens.finalizar(id);
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Cancela a viagem PLANEJADA: libera veículo, motorista e pedidos")
    public ViagemView cancelar(@PathVariable UUID id) {
        return viagens.cancelar(id);
    }
}
