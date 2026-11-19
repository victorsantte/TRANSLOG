package com.translog.iam.api;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.AuditoriaConsultaService;
import com.translog.iam.application.AuditoriaConsultaService.LogAuditoriaView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Trilha de auditoria (RF-28): somente leitura. Não existe endpoint que altere ou apague logs (RN-17). */
@RestController
@RequestMapping("/api/v1/auditoria")
@Tag(name = "Auditoria")
public class AuditoriaController {

    private final AuditoriaConsultaService consulta;

    public AuditoriaController(AuditoriaConsultaService consulta) {
        this.consulta = consulta;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('AUDITORIA_CONSULTAR')")
    @Operation(summary = "Consulta a trilha de auditoria (mais recentes primeiro)")
    public Page<LogAuditoriaView> consultar(
            @RequestParam(required = false) String entidade,
            @RequestParam(required = false) Long idRegistro,
            @RequestParam(required = false) Long idUsuario,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant ate,
            Pageable pageable) {
        return consulta.consultar(entidade, idRegistro, idUsuario, de, ate, pageable);
    }
}
