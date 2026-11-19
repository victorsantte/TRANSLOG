package com.translog.iam.api;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.EstabelecimentoService;
import com.translog.iam.application.UsuarioViews.EstabelecimentoView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/estabelecimentos")
@Tag(name = "Estabelecimentos")
public class EstabelecimentoController {

    private final EstabelecimentoService estabelecimentos;

    public EstabelecimentoController(EstabelecimentoService estabelecimentos) {
        this.estabelecimentos = estabelecimentos;
    }

    @GetMapping
    @Operation(summary = "Estabelecimentos vinculados ao usuário autenticado")
    public Page<EstabelecimentoView> listar(Pageable pageable) {
        return estabelecimentos.listarDoUsuario(pageable);
    }
}
