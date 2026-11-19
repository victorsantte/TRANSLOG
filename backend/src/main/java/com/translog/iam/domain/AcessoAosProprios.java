package com.translog.iam.domain;

import com.translog.comum.domain.AcessoNegadoException;

/**
 * Regra reutilizável de dados pessoais (NF-02): quem não tem a permissão ampla do assunto só acessa
 * registros dos quais é o dono. Ex.: o Motorista, que não tem permissão de gerenciar motoristas,
 * só acessa os próprios dados.
 */
public final class AcessoAosProprios {

    public static boolean permitido(UsuarioAutenticado usuario, Long idUsuarioDono, String permissaoAmpla) {
        return usuario.possui(permissaoAmpla) || usuario.id().equals(idUsuarioDono);
    }

    public static void exigir(UsuarioAutenticado usuario, Long idUsuarioDono, String permissaoAmpla) {
        if (!permitido(usuario, idUsuarioDono, permissaoAmpla)) {
            throw new AcessoNegadoException("Acesso restrito aos próprios dados");
        }
    }

    private AcessoAosProprios() {
    }
}
