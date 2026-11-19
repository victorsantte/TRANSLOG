package com.translog.iam.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.ReferenciaService;
import com.translog.iam.application.UsuarioViews.PerfilView;
import com.translog.iam.application.UsuarioViews.SetorView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Referências")
public class ReferenciaController {

    private final ReferenciaService referencias;

    public ReferenciaController(ReferenciaService referencias) {
        this.referencias = referencias;
    }

    @GetMapping("/perfis")
    @Operation(summary = "Perfis de acesso")
    public List<PerfilView> perfis() {
        return referencias.perfis();
    }

    @GetMapping("/setores")
    @Operation(summary = "Setores organizacionais")
    public List<SetorView> setores() {
        return referencias.setores();
    }
}
