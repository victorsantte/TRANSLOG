package com.translog.motoristas.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.motoristas.application.MotoristaService;
import com.translog.motoristas.application.MotoristaViews.RegraJornadaView;
import com.translog.motoristas.domain.RegraJornada.DadosRegraJornada;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Limites editáveis de jornada e descanso (RF-18, RN-12). */
@RestController
@RequestMapping("/api/v1/regras-jornada")
@Tag(name = "Motoristas")
@PreAuthorize("hasAuthority('JORNADA_GERENCIAR')")
public class RegraJornadaController {

    public record RegraJornadaRequest(@NotBlank @Size(max = 60) String nome,
            @NotNull @Positive @DecimalMax("24") BigDecimal limiteHorasDirecaoDia,
            @NotNull @Positive @DecimalMax("24") BigDecimal limiteHorasJornadaDia,
            @NotNull @Positive @DecimalMax("99") BigDecimal descansoMinimoHoras, @NotNull LocalDate vigenciaInicio,
            Boolean ativa) {
        DadosRegraJornada dados() {
            return new DadosRegraJornada(nome, limiteHorasDirecaoDia, limiteHorasJornadaDia, descansoMinimoHoras,
                    vigenciaInicio, ativa == null || ativa);
        }
    }

    private final MotoristaService motoristas;

    public RegraJornadaController(MotoristaService motoristas) {
        this.motoristas = motoristas;
    }

    @GetMapping
    @Operation(summary = "Lista as regras de jornada")
    public List<RegraJornadaView> listar() {
        return motoristas.listarRegras();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma regra de jornada")
    public RegraJornadaView criar(@Valid @RequestBody RegraJornadaRequest pedido) {
        return motoristas.criarRegra(pedido.dados());
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita os limites de uma regra de jornada")
    public RegraJornadaView atualizar(@PathVariable Long id, @Valid @RequestBody RegraJornadaRequest pedido) {
        return motoristas.atualizarRegra(id, pedido.dados());
    }
}
