package com.translog.iam.infrastructure;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** Respostas 401 e 403 dos filtros de segurança, também no formato ProblemDetail. */
@Component
public class RespostaErroSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper json;

    public RespostaErroSeguranca(JsonMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        escrever(request, response, HttpStatus.UNAUTHORIZED, "Não autenticado",
                "Credencial ausente, inválida ou expirada");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        escrever(request, response, HttpStatus.FORBIDDEN, "Acesso negado", "Sem permissão para esta operação");
    }

    private void escrever(HttpServletRequest request, HttpServletResponse response, HttpStatus status,
            String titulo, String detalhe) throws IOException {
        Map<String, Object> problema = new LinkedHashMap<>();
        problema.put("type", "about:blank");
        problema.put("title", titulo);
        problema.put("status", status.value());
        problema.put("detail", detalhe);
        problema.put("instance", request.getRequestURI());
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write(json.writeValueAsString(problema));
    }
}
