package com.translog.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SanitizadorAuditoriaTest {

    @Test
    void mascaraSenhaHashTokenCpfECnh() {
        Map<String, Object> valores = new HashMap<>();
        valores.put("nome", "Maria");
        valores.put("senha_hash", "$2a$10$abc");
        valores.put("codigo_hash", "xyz");
        valores.put("Token", "t");
        valores.put("cpf", "12345678901");
        valores.put("numero_cnh", "99");

        Map<String, Object> limpo = SanitizadorAuditoria.sanitizar("usuario", valores);

        assertThat(limpo).containsEntry("nome", "Maria")
                .containsEntry("senha_hash", SanitizadorAuditoria.MASCARA)
                .containsEntry("codigo_hash", SanitizadorAuditoria.MASCARA)
                .containsEntry("Token", SanitizadorAuditoria.MASCARA)
                .containsEntry("cpf", SanitizadorAuditoria.MASCARA)
                .containsEntry("numero_cnh", SanitizadorAuditoria.MASCARA);
        assertThat(valores).containsEntry("senha_hash", "$2a$10$abc");
    }

    @Test
    void mascaraONumeroDoDocumentoDoMotoristaApenasNessaEntidade() {
        Map<String, Object> valores = Map.of("numero", "123456", "tipo", "CNH");

        assertThat(SanitizadorAuditoria.sanitizar("documento_motorista", valores))
                .containsEntry("numero", SanitizadorAuditoria.MASCARA)
                .containsEntry("tipo", "CNH");
        assertThat(SanitizadorAuditoria.sanitizar("ordem_servico", valores)).containsEntry("numero", "123456");
    }

    @Test
    void sanitizaMapasAninhadosEPreservaNulos() {
        Map<String, Object> valores = new HashMap<>();
        valores.put("dados", Map.of("senha", "x", "cidade", "SP"));
        valores.put("observacao", null);

        Map<String, Object> limpo = SanitizadorAuditoria.sanitizar("outra", valores);

        assertThat(limpo.get("dados")).isEqualTo(Map.of("senha", SanitizadorAuditoria.MASCARA, "cidade", "SP"));
        assertThat(limpo).containsEntry("observacao", null);
    }

    @Test
    void mapaVazioContinuaVazio() {
        assertThat(SanitizadorAuditoria.sanitizar("usuario", Map.of())).isEmpty();
    }
}
