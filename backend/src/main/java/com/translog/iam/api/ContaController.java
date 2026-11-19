package com.translog.iam.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.UsuarioService;
import com.translog.iam.application.UsuarioViews.ContaView;
import com.translog.iam.application.UsuarioViews.UsuarioView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** O próprio usuário consulta e altera seus dados (RF-02). */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Minha conta")
public class ContaController {

    public record ContatoRequest(@NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 20) String telefone) {
    }

    public record AlterarSenhaRequest(@NotBlank String senhaAtual, @NotBlank @Size(min = 8, max = 72) String novaSenha) {
    }

    private final UsuarioService usuarios;

    public ContaController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    @Operation(summary = "Dados do usuário autenticado e suas permissões efetivas")
    public ContaView minhaConta() {
        return usuarios.minhaConta();
    }

    @PutMapping("/contato")
    @Operation(summary = "Altera o próprio e-mail e telefone")
    public UsuarioView atualizarContato(@Valid @RequestBody ContatoRequest pedido) {
        return usuarios.atualizarMeuContato(pedido.email(), pedido.telefone());
    }

    @PutMapping("/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Altera a própria senha (exige a senha atual)")
    public void alterarSenha(@Valid @RequestBody AlterarSenhaRequest pedido) {
        usuarios.alterarMinhaSenha(pedido.senhaAtual(), pedido.novaSenha());
    }
}
