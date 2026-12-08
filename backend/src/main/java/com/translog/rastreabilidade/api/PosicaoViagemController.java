package com.translog.rastreabilidade.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.rastreabilidade.application.RastreabilidadeViews.PosicaoViagemView;
import com.translog.rastreabilidade.application.TrilhaGpsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Posições de GPS da viagem: o motorista envia sua trilha e consulta a que já enviou. */
@RestController
@RequestMapping("/api/v1/motorista/viagens/{viagemId}/posicoes")
@Tag(name = "Motorista")
public class PosicaoViagemController {

    public record RegistrarPosicaoRequest(@NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude, @NotNull Instant capturadoEm) {
    }

    private final TrilhaGpsService gps;

    public PosicaoViagemController(TrilhaGpsService gps) {
        this.gps = gps;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(RastreabilidadeController.REGISTRO)
    @Operation(summary = "Registra uma posição de GPS na viagem do motorista autenticado")
    public PosicaoViagemView registrar(@PathVariable UUID viagemId, @Valid @RequestBody RegistrarPosicaoRequest corpo) {
        return PosicaoViagemView.de(gps.registrarPosicao(viagemId, corpo.latitude().doubleValue(),
                corpo.longitude().doubleValue(), corpo.capturadoEm()));
    }

    @GetMapping
    @PreAuthorize(RastreabilidadeController.LEITURA)
    @Operation(summary = "Trilha de GPS da viagem, em ordem cronológica de captura")
    public List<PosicaoViagemView> trilha(@PathVariable UUID viagemId) {
        return gps.trilha(viagemId).stream().map(PosicaoViagemView::de).toList();
    }
}
