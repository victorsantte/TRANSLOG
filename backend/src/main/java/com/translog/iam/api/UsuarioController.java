package com.translog.iam.api;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

import com.translog.iam.application.UsuarioService;
import com.translog.iam.application.UsuarioService.DadosUsuario;
import com.translog.iam.application.UsuarioViews.UsuarioView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** RN-01: somente o administrador cadastra, edita e inativa usuários (permissão USUARIO_GERENCIAR). */
@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuários")
public class UsuarioController {

    public record AtualizarUsuarioRequest(@NotBlank @Size(max = 100) String nome,
            @NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(max = 20) String telefone,
            @NotNull Long idPerfil, @NotNull Long idSetor, Set<Long> estabelecimentoIds) {

        DadosUsuario dados() {
            return new DadosUsuario(nome, email, telefone, idPerfil, idSetor, estabelecimentoIds);
        }
    }

    public record CriarUsuarioRequest(@NotBlank @Size(max = 100) String nome,
            @NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(max = 20) String telefone,
            @NotBlank @Size(min = 8, max = 72) String senha, @NotNull Long idPerfil, @NotNull Long idSetor,
            Set<Long> estabelecimentoIds) {

        DadosUsuario dados() {
            return new DadosUsuario(nome, email, telefone, idPerfil, idSetor, estabelecimentoIds);
        }
    }

    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    @Operation(summary = "Lista usuários (paginado)")
    public Page<UsuarioView> listar(Pageable pageable) {
        return usuarios.listar(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtém um usuário (administrador, ou o próprio usuário)")
    public UsuarioView obter(@PathVariable Long id) {
        return usuarios.obter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    @Operation(summary = "Cadastra um usuário")
    public UsuarioView criar(@Valid @RequestBody CriarUsuarioRequest pedido) {
        return usuarios.criar(pedido.dados(), pedido.senha());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    @Operation(summary = "Edita um usuário (perfil, setor e estabelecimentos vinculados inclusive)")
    public UsuarioView atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarUsuarioRequest pedido) {
        return usuarios.atualizar(id, pedido.dados());
    }

    @PostMapping("/{id}/inativar")
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    @Operation(summary = "Inativa um usuário (contas não são excluídas)")
    public UsuarioView inativar(@PathVariable Long id) {
        return usuarios.inativar(id);
    }
}
