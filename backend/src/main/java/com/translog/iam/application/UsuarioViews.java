package com.translog.iam.application;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.translog.iam.domain.Estabelecimento;
import com.translog.iam.domain.Perfil;
import com.translog.iam.domain.Setor;
import com.translog.iam.domain.Usuario;

/** Visões de leitura devolvidas pela API (nunca incluem senha_hash). */
public final class UsuarioViews {

    public record PerfilView(Long id, String nome, String descricao) {
        static PerfilView de(Perfil p) {
            return new PerfilView(p.getId(), p.getNome(), p.getDescricao());
        }
    }

    public record SetorView(Long id, String nome, String descricao) {
        static SetorView de(Setor s) {
            return new SetorView(s.getId(), s.getNome(), s.getDescricao());
        }
    }

    public record EstabelecimentoView(Long id, String tipo, String nome, String cnpj, boolean ativo) {
        static EstabelecimentoView de(Estabelecimento e) {
            return new EstabelecimentoView(e.getId(), e.getTipo(), e.getNome(), e.getCnpj(), e.isAtivo());
        }
    }

    public record UsuarioView(Long id, String nome, String email, String telefone, boolean ativo,
            Instant dataCriacao, PerfilView perfil, SetorView setor, Set<Long> estabelecimentoIds) {
        static UsuarioView de(Usuario u) {
            return new UsuarioView(u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.isAtivo(),
                    u.getDataCriacao(), PerfilView.de(u.getPerfil()), SetorView.de(u.getSetor()),
                    u.getEstabelecimentos().stream().map(Estabelecimento::getId)
                            .collect(Collectors.toCollection(TreeSet::new)));
        }
    }

    public record ContaView(UsuarioView usuario, Set<String> permissoes) {
    }

    private UsuarioViews() {
    }
}
