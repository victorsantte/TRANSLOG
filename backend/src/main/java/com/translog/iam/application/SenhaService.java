package com.translog.iam.application;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.domain.TokenRedefinicaoSenha;
import com.translog.iam.domain.Usuario;
import com.translog.iam.infrastructure.TokenRedefinicaoSenhaRepository;
import com.translog.iam.infrastructure.UsuarioRepository;

/** Recuperação de senha com código de uso único e expiração (RF-02). */
@Service
public class SenhaService {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int TAMANHO_CODIGO = 8;
    private static final String CODIGO_INVALIDO = "Código inválido ou expirado";

    private final UsuarioRepository usuarios;
    private final TokenRedefinicaoSenhaRepository tokens;
    private final PasswordEncoder encoder;
    private final EnviadorDeCodigo enviador;
    private final Auditor auditor;
    private final Clock relogio;
    private final Duration validade;
    private final SecureRandom aleatorio = new SecureRandom();

    public SenhaService(UsuarioRepository usuarios, TokenRedefinicaoSenhaRepository tokens, PasswordEncoder encoder,
            EnviadorDeCodigo enviador, Auditor auditor, Clock relogio,
            @Value("${translog.seguranca.codigo-redefinicao-minutos:15}") long validadeMinutos) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.encoder = encoder;
        this.enviador = enviador;
        this.auditor = auditor;
        this.relogio = relogio;
        this.validade = Duration.ofMinutes(validadeMinutos);
    }

    /** Responde sempre igual, exista ou não o e-mail, para não revelar quem tem conta. */
    @Transactional
    public void solicitarRedefinicao(String email) {
        usuarios.findByEmail(Usuario.normalizarEmail(email)).filter(Usuario::podeAutenticar).ifPresent(usuario -> {
            String codigo = gerarCodigo();
            TokenRedefinicaoSenha token = tokens.save(TokenRedefinicaoSenha.emitir(usuario, encoder.encode(codigo),
                    relogio.instant(), validade));
            auditor.registrar(new RegistroAuditoria("token_redefinicao_senha", token.getId(),
                    OperacaoAuditoria.CREATE, null, Map.of("codigo_hash", token.getCodigoHash(),
                            "data_expiracao", token.getDataExpiracao().toString(), "utilizado", false),
                    usuario.getId()));
            enviador.enviar(usuario.getEmail(), codigo);
        });
    }

    @Transactional
    public void redefinir(String email, String codigo, String novaSenha) {
        Usuario usuario = usuarios.findByEmail(Usuario.normalizarEmail(email)).filter(Usuario::podeAutenticar)
                .orElseThrow(() -> new RegraDeNegocioException(CODIGO_INVALIDO));
        TokenRedefinicaoSenha token = tokens.findByUsuarioAndUtilizadoFalseOrderByIdDesc(usuario).stream()
                .filter(t -> encoder.matches(codigo, t.getCodigoHash()))
                .findFirst()
                .orElseThrow(() -> new RegraDeNegocioException(CODIGO_INVALIDO));
        Instant agora = relogio.instant();
        token.utilizar(agora);

        Map<String, Object> antes = usuario.snapshot();
        usuario.trocarSenhaHash(encoder.encode(novaSenha));
        auditor.registrar(new RegistroAuditoria("usuario", usuario.getId(), OperacaoAuditoria.UPDATE, antes,
                usuario.snapshot(), usuario.getId()));
    }

    private String gerarCodigo() {
        StringBuilder codigo = new StringBuilder(TAMANHO_CODIGO);
        for (int i = 0; i < TAMANHO_CODIGO; i++) {
            codigo.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }
}
