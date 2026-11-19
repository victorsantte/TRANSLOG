package com.translog.iam.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.iam.application.AutenticacaoService;
import com.translog.iam.application.AutenticacaoService.LoginView;
import com.translog.iam.application.SenhaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticação")
@SecurityRequirements
public class AuthController {

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String senha) {
    }

    public record SolicitarRedefinicaoRequest(@NotBlank @Email String email) {
    }

    public record RedefinirSenhaRequest(@NotBlank @Email String email, @NotBlank String codigo,
            @NotBlank @Size(min = 8, max = 72) String novaSenha) {
    }

    private final AutenticacaoService autenticacao;
    private final SenhaService senhas;

    public AuthController(AutenticacaoService autenticacao, SenhaService senhas) {
        this.autenticacao = autenticacao;
        this.senhas = senhas;
    }

    @PostMapping("/login")
    @Operation(summary = "Login por e-mail e senha; devolve o access token JWT")
    public LoginView login(@Valid @RequestBody LoginRequest pedido) {
        return autenticacao.login(pedido.email(), pedido.senha());
    }

    @PostMapping("/senha/solicitar-redefinicao")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicita o código de redefinição de senha (enviado apenas ao log nesta versão)")
    public void solicitarRedefinicao(@Valid @RequestBody SolicitarRedefinicaoRequest pedido) {
        senhas.solicitarRedefinicao(pedido.email());
    }

    @PostMapping("/senha/redefinir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Define a nova senha com o código recebido (uso único, com expiração)")
    public void redefinir(@Valid @RequestBody RedefinirSenhaRequest pedido) {
        senhas.redefinir(pedido.email(), pedido.codigo(), pedido.novaSenha());
    }
}
