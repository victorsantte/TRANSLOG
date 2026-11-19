package com.translog.iam.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.translog.iam.application.UsuarioAtual;
import com.translog.iam.domain.UsuarioAutenticado;

@Component
public class SecurityUsuarioAtual implements UsuarioAtual {

    private static final String SEM_REQUISICAO = "local";

    @Override
    public Optional<UsuarioAutenticado> autenticado() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao instanceof JwtAuthenticationToken token) {
            Jwt jwt = token.getToken();
            Set<String> permissoes = Set.copyOf(jwt.getClaimAsStringList(JwtEmissorDeToken.CLAIM_PERMISSOES));
            List<?> ids = jwt.getClaim(JwtEmissorDeToken.CLAIM_ESTABELECIMENTOS);
            Set<Long> estabelecimentos = ids.stream().map(id -> ((Number) id).longValue())
                    .collect(Collectors.toSet());
            return Optional.of(new UsuarioAutenticado(Long.valueOf(jwt.getSubject()),
                    jwt.getClaimAsString(JwtEmissorDeToken.CLAIM_EMAIL),
                    jwt.getClaimAsString(JwtEmissorDeToken.CLAIM_PERFIL), permissoes, estabelecimentos));
        }
        return Optional.empty();
    }

    @Override
    public String ipOrigem() {
        RequestAttributes atributos = RequestContextHolder.getRequestAttributes();
        if (atributos instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest().getRemoteAddr();
        }
        return SEM_REQUISICAO;
    }
}
