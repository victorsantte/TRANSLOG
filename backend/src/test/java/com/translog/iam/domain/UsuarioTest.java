package com.translog.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;

class UsuarioTest {

    private static final Instant AGORA = Instant.parse("2026-11-18T12:00:00Z");

    private final Perfil perfil = new Perfil("Operacional", "Operação");
    private final Setor setor = new Setor("Armazém", "Setor de armazém");
    private final Estabelecimento matriz = new Estabelecimento(1L, "MATRIZ", "Matriz", "12345678000195");

    private Usuario novo() {
        return Usuario.novo("Maria", "  Maria@TransLog.com ", "11999990000", "hash", perfil, setor, Set.of(matriz),
                AGORA);
    }

    @Test
    void novoUsuarioNasceAtivoComEmailNormalizado() {
        Usuario usuario = novo();

        assertThat(usuario.getEmail()).isEqualTo("maria@translog.com");
        assertThat(usuario.isAtivo()).isTrue();
        assertThat(usuario.podeAutenticar()).isTrue();
        assertThat(usuario.getId()).isNull();
        assertThat(usuario.getNome()).isEqualTo("Maria");
        assertThat(usuario.getTelefone()).isEqualTo("11999990000");
        assertThat(usuario.getSenhaHash()).isEqualTo("hash");
        assertThat(usuario.getDataCriacao()).isEqualTo(AGORA);
        assertThat(usuario.getPerfil()).isSameAs(perfil);
        assertThat(usuario.getSetor()).isSameAs(setor);
        assertThat(usuario.getEstabelecimentos()).containsExactly(matriz);
    }

    @Test
    void inativarImpedeAutenticacaoEUmaSegundaInativacaoFalha() {
        Usuario usuario = novo();

        usuario.inativar();

        assertThat(usuario.isAtivo()).isFalse();
        assertThat(usuario.podeAutenticar()).isFalse();
        assertThatThrownBy(usuario::inativar)
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("Usuário já está inativo");
    }

    @Test
    void atualizarCadastroTrocaTodosOsDados() {
        Usuario usuario = novo();
        Perfil outroPerfil = new Perfil("Gestão", "Gestão");
        Setor outroSetor = new Setor("TI", "Tecnologia");

        usuario.atualizarCadastro("Maria S.", "Nova@translog.com", "11888880000", outroPerfil, outroSetor, Set.of());

        assertThat(usuario.getNome()).isEqualTo("Maria S.");
        assertThat(usuario.getEmail()).isEqualTo("nova@translog.com");
        assertThat(usuario.getTelefone()).isEqualTo("11888880000");
        assertThat(usuario.getPerfil()).isSameAs(outroPerfil);
        assertThat(usuario.getSetor()).isSameAs(outroSetor);
        assertThat(usuario.getEstabelecimentos()).isEmpty();
    }

    @Test
    void usuarioAlteraContatoESenha() {
        Usuario usuario = novo();

        usuario.atualizarContato("Outro@Mail.com", "11777770000");
        usuario.trocarSenhaHash("novo-hash");

        assertThat(usuario.getEmail()).isEqualTo("outro@mail.com");
        assertThat(usuario.getTelefone()).isEqualTo("11777770000");
        assertThat(usuario.getSenhaHash()).isEqualTo("novo-hash");
    }

    @Test
    void snapshotTrazOsCamposParaAuditoria() {
        Map<String, Object> retrato = novo().snapshot();

        assertThat(retrato).containsEntry("email", "maria@translog.com")
                .containsEntry("ativo", true)
                .containsEntry("senha_hash", "hash")
                .containsKeys("id_usuario", "nome", "telefone", "id_perfil", "id_setor", "estabelecimentos");
    }

    @Test
    void construtorDoJpaCriaInstanciaVazia() {
        assertThat(new Usuario().getId()).isNull();
    }
}
