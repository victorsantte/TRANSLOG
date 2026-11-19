package com.translog.iam.application;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.application.UsuarioViews.ContaView;
import com.translog.iam.application.UsuarioViews.UsuarioView;
import com.translog.iam.domain.AcessoAosProprios;
import com.translog.iam.domain.Estabelecimento;
import com.translog.iam.domain.Perfil;
import com.translog.iam.domain.Permissoes;
import com.translog.iam.domain.Setor;
import com.translog.iam.domain.Usuario;
import com.translog.iam.domain.UsuarioAutenticado;
import com.translog.iam.infrastructure.EstabelecimentoRepository;
import com.translog.iam.infrastructure.PerfilRepository;
import com.translog.iam.infrastructure.SetorRepository;
import com.translog.iam.infrastructure.UsuarioRepository;

/** Gestão de usuários (RN-01) e da própria conta (RF-02). */
@Service
@Transactional
public class UsuarioService {

    private static final String ENTIDADE = "usuario";

    public record DadosUsuario(String nome, String email, String telefone, Long idPerfil, Long idSetor,
            Set<Long> estabelecimentoIds) {
    }

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final SetorRepository setores;
    private final EstabelecimentoRepository estabelecimentos;
    private final AutenticacaoService autenticacao;
    private final PasswordEncoder encoder;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final Clock relogio;

    public UsuarioService(UsuarioRepository usuarios, PerfilRepository perfis, SetorRepository setores,
            EstabelecimentoRepository estabelecimentos, AutenticacaoService autenticacao, PasswordEncoder encoder,
            Auditor auditor, UsuarioAtual usuarioAtual, Clock relogio) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.setores = setores;
        this.estabelecimentos = estabelecimentos;
        this.autenticacao = autenticacao;
        this.encoder = encoder;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<UsuarioView> listar(Pageable pageable) {
        return usuarios.findAll(pageable).map(UsuarioView::de);
    }

    /** O administrador vê qualquer usuário; os demais, somente o próprio (NF-02). */
    @Transactional(readOnly = true)
    public UsuarioView obter(Long id) {
        AcessoAosProprios.exigir(usuarioAtual.exigir(), id, Permissoes.USUARIO_GERENCIAR);
        return UsuarioView.de(buscar(id));
    }

    public UsuarioView criar(DadosUsuario dados, String senha) {
        validarEmailLivre(dados.email(), null);
        Usuario usuario = usuarios.save(Usuario.novo(dados.nome(), dados.email(), dados.telefone(),
                encoder.encode(senha), buscarPerfil(dados.idPerfil()), buscarSetor(dados.idSetor()),
                buscarEstabelecimentos(dados.estabelecimentoIds()), relogio.instant()));
        registrar(usuario, OperacaoAuditoria.CREATE, Map.of());
        return UsuarioView.de(usuario);
    }

    public UsuarioView atualizar(Long id, DadosUsuario dados) {
        Usuario usuario = buscar(id);
        validarEmailLivre(dados.email(), id);
        Map<String, Object> antes = usuario.snapshot();
        usuario.atualizarCadastro(dados.nome(), dados.email(), dados.telefone(), buscarPerfil(dados.idPerfil()),
                buscarSetor(dados.idSetor()), buscarEstabelecimentos(dados.estabelecimentoIds()));
        registrar(usuario, OperacaoAuditoria.UPDATE, antes);
        return UsuarioView.de(usuario);
    }

    public UsuarioView inativar(Long id) {
        Usuario usuario = buscar(id);
        Map<String, Object> antes = usuario.snapshot();
        usuario.inativar();
        registrar(usuario, OperacaoAuditoria.UPDATE, antes);
        return UsuarioView.de(usuario);
    }

    @Transactional(readOnly = true)
    public ContaView minhaConta() {
        Usuario usuario = buscar(usuarioAtual.exigir().id());
        return new ContaView(UsuarioView.de(usuario), autenticacao.permissoesEfetivas(usuario.getPerfil()));
    }

    public UsuarioView atualizarMeuContato(String email, String telefone) {
        Usuario usuario = buscar(usuarioAtual.exigir().id());
        validarEmailLivre(email, usuario.getId());
        Map<String, Object> antes = usuario.snapshot();
        usuario.atualizarContato(email, telefone);
        registrar(usuario, OperacaoAuditoria.UPDATE, antes);
        return UsuarioView.de(usuario);
    }

    public void alterarMinhaSenha(String senhaAtual, String novaSenha) {
        Usuario usuario = buscar(usuarioAtual.exigir().id());
        if (!encoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new RegraDeNegocioException("Senha atual incorreta");
        }
        Map<String, Object> antes = usuario.snapshot();
        usuario.trocarSenhaHash(encoder.encode(novaSenha));
        registrar(usuario, OperacaoAuditoria.UPDATE, antes);
    }

    private void registrar(Usuario usuario, OperacaoAuditoria operacao, Map<String, Object> antes) {
        auditor.registrar(new RegistroAuditoria(ENTIDADE, usuario.getId(), operacao, antes, usuario.snapshot(), null));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }

    private Perfil buscarPerfil(Long id) {
        return perfis.findById(id).orElseThrow(() -> new NaoEncontradoException("Perfil não encontrado"));
    }

    private Setor buscarSetor(Long id) {
        return setores.findById(id).orElseThrow(() -> new NaoEncontradoException("Setor não encontrado"));
    }

    private Set<Estabelecimento> buscarEstabelecimentos(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        List<Estabelecimento> encontrados = estabelecimentos.findAllById(ids);
        if (encontrados.size() != ids.size()) {
            throw new NaoEncontradoException("Estabelecimento não encontrado");
        }
        return new HashSet<>(encontrados);
    }

    private void validarEmailLivre(String email, Long idAtual) {
        String normalizado = Usuario.normalizarEmail(email);
        boolean existe = idAtual == null
                ? usuarios.existsByEmail(normalizado)
                : usuarios.existsByEmailAndIdNot(normalizado, idAtual);
        if (existe) {
            throw new ConflitoException("E-mail já cadastrado");
        }
    }
}
