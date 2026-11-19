package com.translog.iam.infrastructure;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.translog.iam.application.EmissorDeToken;
import com.translog.iam.domain.UsuarioAutenticado;

/** Emite o access token (sem refresh token). */
@Component
public class JwtEmissorDeToken implements EmissorDeToken {

    public static final String CLAIM_PERMISSOES = "permissoes";
    public static final String CLAIM_PERFIL = "perfil";
    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ESTABELECIMENTOS = "estabelecimentos";

    private final JwtEncoder encoder;
    private final Clock relogio;
    private final Duration validade;

    public JwtEmissorDeToken(JwtEncoder encoder, Clock relogio,
            @Value("${translog.seguranca.jwt-expiracao-minutos:60}") long expiracaoMinutos) {
        this.encoder = encoder;
        this.relogio = relogio;
        this.validade = Duration.ofMinutes(expiracaoMinutos);
    }

    @Override
    public TokenEmitido emitir(UsuarioAutenticado usuario) {
        Instant agora = relogio.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("translog")
                .subject(String.valueOf(usuario.id()))
                .issuedAt(agora)
                .expiresAt(agora.plus(validade))
                .claim(CLAIM_EMAIL, usuario.email())
                .claim(CLAIM_PERFIL, usuario.perfil())
                .claim(CLAIM_PERMISSOES, usuario.permissoes())
                .claim(CLAIM_ESTABELECIMENTOS, usuario.estabelecimentos())
                .build();
        String valor = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenEmitido(valor, validade.toSeconds());
    }
}
