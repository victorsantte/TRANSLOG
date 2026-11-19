package com.translog.iam.domain;

import java.util.Set;

/** Identidade do usuário da requisição (vem do token JWT). */
public record UsuarioAutenticado(Long id, String email, String perfil, Set<String> permissoes,
        Set<Long> estabelecimentos) {

    public boolean possui(String permissao) {
        return permissoes.contains(permissao);
    }

    public boolean podeAcessarEstabelecimento(Long idEstabelecimento) {
        return estabelecimentos.contains(idEstabelecimento);
    }
}
