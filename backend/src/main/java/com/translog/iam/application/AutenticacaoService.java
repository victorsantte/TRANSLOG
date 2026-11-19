package com.translog.iam.application;

import java.util.Set;
import java.util.TreeSet;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.AutenticacaoException;
import com.translog.iam.application.EmissorDeToken.TokenEmitido;
import com.translog.iam.domain.Estabelecimento;
import com.translog.iam.domain.Perfil;
import com.translog.iam.domain.PoliticaDePermissoes;
import com.translog.iam.domain.Perfis;
import com.translog.iam.domain.Usuario;
import com.translog.iam.domain.UsuarioAutenticado;
import com.translog.iam.infrastructure.PerfilRepository;
import com.translog.iam.infrastructure.UsuarioRepository;

/** Login por e-mail e senha, com emissão de JWT (RF-01, NF-01). */
@Service
public class AutenticacaoService {

    private static final String MENSAGEM_INVALIDA = "E-mail ou senha inválidos";

    public record LoginView(String accessToken, String tokenType, long expiresIn, String perfil,
            Set<String> permissoes) {
    }

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final PasswordEncoder encoder;
    private final EmissorDeToken emissor;

    public AutenticacaoService(UsuarioRepository usuarios, PerfilRepository perfis, PasswordEncoder encoder,
            EmissorDeToken emissor) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.encoder = encoder;
        this.emissor = emissor;
    }

    @Transactional(readOnly = true)
    public LoginView login(String email, String senha) {
        Usuario usuario = usuarios.findByEmail(Usuario.normalizarEmail(email))
                .filter(Usuario::podeAutenticar)
                .filter(u -> encoder.matches(senha, u.getSenhaHash()))
                .orElseThrow(() -> new AutenticacaoException(MENSAGEM_INVALIDA));

        Set<String> permissoes = permissoesEfetivas(usuario.getPerfil());
        Set<Long> estabelecimentos = new TreeSet<>();
        usuario.getEstabelecimentos().stream().map(Estabelecimento::getId).forEach(estabelecimentos::add);
        UsuarioAutenticado identidade = new UsuarioAutenticado(usuario.getId(), usuario.getEmail(),
                usuario.getPerfil().getNome(), permissoes, estabelecimentos);

        TokenEmitido token = emissor.emitir(identidade);
        return new LoginView(token.valor(), "Bearer", token.expiraEmSegundos(), identidade.perfil(), permissoes);
    }

    /** Permissões do perfil, com a herança Diretoria -> Financeiro. */
    @Transactional(readOnly = true)
    public Set<String> permissoesEfetivas(Perfil perfil) {
        Set<String> doFinanceiro = perfis.findByNome(Perfis.FINANCEIRO)
                .map(Perfil::codigosDePermissoes).orElse(Set.of());
        return PoliticaDePermissoes.efetivas(perfil.getNome(), perfil.codigosDePermissoes(), doFinanceiro);
    }
}
