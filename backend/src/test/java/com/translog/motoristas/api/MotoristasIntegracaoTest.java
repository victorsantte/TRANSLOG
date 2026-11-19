package com.translog.motoristas.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.translog.motoristas.infrastructure.RotinaDiariaMotoristas;
import com.translog.testes.IntegracaoBase;

import tools.jackson.databind.JsonNode;

class MotoristasIntegracaoTest extends IntegracaoBase {

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RotinaDiariaMotoristas rotina;

    private JsonNode criarMotorista(String token, long idUsuario, String cpf, String email) throws Exception {
        return corpo(enviar(post("/api/v1/motoristas"), token, Map.of("idUsuario", idUsuario, "nome", "Carlos Souza",
                "cpf", cpf, "telefone", "11999990000", "email", email, "tipoVinculo", "PROPRIO"))
                .andExpect(status().isCreated()));
    }

    private void documentos(String token, String id, LocalDate validadeCnh, LocalDate validadeExame) throws Exception {
        enviar(post("/api/v1/motoristas/" + id + "/documentos"), token, Map.of("tipo", "CNH", "numero", "98765432100",
                "categoria", "E", "dataEmissao", LocalDate.now().minusYears(2).toString(), "dataValidade",
                validadeCnh.toString())).andExpect(status().isCreated());
        enviar(post("/api/v1/motoristas/" + id + "/documentos"), token, Map.of("tipo", "EXAME_TOXICOLOGICO",
                "numero", "TOX-77", "dataValidade", validadeExame.toString())).andExpect(status().isCreated());
    }

    @Test
    void cadastroCompletoDeMotoristaComAptidaoEPrivacidadeDosDocumentos() throws Exception {
        String operacional = tokenDe("oper-mot@translog.test", "Operacional");
        long usuario = criarUsuario("motorista1@translog.test", "Motorista", List.of());
        long outroUsuario = criarUsuario("motorista2@translog.test", "Motorista", List.of());
        String tokenMotorista = login("motorista1@translog.test", SENHA);
        String tokenOutro = login("motorista2@translog.test", SENHA);

        enviar(post("/api/v1/motoristas"), operacional, Map.of("idUsuario", usuario, "nome", "X", "cpf",
                "11111111111", "telefone", "1", "email", "x@x.com", "tipoVinculo", "PROPRIO"))
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/motoristas"), operacional, Map.of("idUsuario", usuario, "nome", "X", "cpf",
                "52998224725", "telefone", "1", "email", "x@x.com", "tipoVinculo", "TERCEIRIZADO"))
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/motoristas"), tokenMotorista, Map.of("idUsuario", usuario, "nome", "X", "cpf",
                "52998224725", "telefone", "1", "email", "x@x.com", "tipoVinculo", "PROPRIO"))
                .andExpect(status().isForbidden());

        JsonNode criado = criarMotorista(operacional, usuario, "529.982.247-25", "carlos@translog.test");
        String id = criado.get("id").asString();
        assertThat(criado.get("cpf").asString()).isEqualTo("52998224725");
        assertThat(criado.get("status").asString()).isEqualTo("APTO");

        enviar(post("/api/v1/motoristas"), operacional, Map.of("idUsuario", outroUsuario, "nome", "Y", "cpf",
                "52998224725", "telefone", "1", "email", "y@x.com", "tipoVinculo", "PROPRIO"))
                .andExpect(status().isConflict());
        enviar(post("/api/v1/motoristas"), operacional, Map.of("idUsuario", usuario, "nome", "Y", "cpf",
                "11144477735", "telefone", "1", "email", "y@x.com", "tipoVinculo", "PROPRIO"))
                .andExpect(status().isConflict());

        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.apto").value(false)).andExpect(jsonPath("$.motivos.length()").value(2));
        enviar(get("/api/v1/motoristas/aptos"), operacional, null)
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]").isEmpty());

        documentos(operacional, id, LocalDate.now().plusYears(2), LocalDate.now().plusMonths(6));
        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(jsonPath("$.apto").value(true))
                .andExpect(jsonPath("$.motivos").isEmpty());
        enviar(get("/api/v1/motoristas/aptos"), operacional, null)
                .andExpect(jsonPath("$[?(@.id=='" + id + "')]").isNotEmpty());

        enviar(get("/api/v1/motoristas/" + id + "/documentos"), operacional, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].numero").value("98765432100"));
        enviar(get("/api/v1/motoristas/" + id + "/documentos"), tokenMotorista, null).andExpect(status().isOk());
        enviar(get("/api/v1/motoristas/" + id), tokenOutro, null).andExpect(status().isForbidden());
        enviar(get("/api/v1/motoristas/" + id + "/documentos"), tokenOutro, null).andExpect(status().isForbidden());
        enviar(get("/api/v1/motoristas/meu"), tokenMotorista, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
        enviar(get("/api/v1/motoristas/meu"), tokenOutro, null).andExpect(status().isNotFound());
        enviar(get("/api/v1/motoristas"), tokenMotorista, null).andExpect(status().isForbidden());
        enviar(get("/api/v1/motoristas"), operacional, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].cpf").doesNotExist());

        enviar(post("/api/v1/motoristas/" + id + "/inapto"), operacional, Map.of("motivo", " "))
                .andExpect(status().isBadRequest());
        enviar(post("/api/v1/motoristas/" + id + "/inapto"), operacional, Map.of("motivo", "Afastamento médico"))
                .andExpect(status().isOk());
        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(jsonPath("$.apto").value(false));
        enviar(post("/api/v1/motoristas/" + id + "/apto"), operacional, null).andExpect(status().isOk());
        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(jsonPath("$.apto").value(true));

        Integer vazamentos = jdbc.sql("SELECT count(*) FROM log_auditoria WHERE entidade LIKE '%motorista%' AND "
                + "(valores_novos::text LIKE '%52998224725%' OR valores_novos::text LIKE '%98765432100%' "
                + "OR valores_anteriores::text LIKE '%52998224725%')").query(Integer.class).single();
        assertThat(vazamentos).isZero();
        Integer registros = jdbc.sql("SELECT count(*) FROM log_auditoria WHERE entidade = 'motorista'")
                .query(Integer.class).single();
        assertThat(registros).isPositive();
    }

    @Test
    void documentoVencidoEDescansoInsuficienteImpedemAViagem() throws Exception {
        String operacional = tokenDe("oper-mot2@translog.test", "Operacional");
        long usuario = criarUsuario("motorista3@translog.test", "Motorista", List.of());
        String id = criarMotorista(operacional, usuario, "11144477735", "m3@translog.test").get("id").asString();

        documentos(operacional, id, LocalDate.now().minusDays(1), LocalDate.now().plusMonths(6));
        String resposta = enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null)
                .andExpect(jsonPath("$.apto").value(false)).andReturn().getResponse().getContentAsString();
        assertThat(resposta).contains("CNH vencida");

        jdbc.sql("UPDATE documento_motorista SET data_validade = CURRENT_DATE + 365, situacao = 'VENCIDO' "
                + "WHERE id_motorista = (SELECT id_motorista FROM motorista WHERE public_id = :id::uuid) "
                + "AND tipo = 'CNH'").param("id", id).update();
        assertThat(rotina.executar().documentosAtualizados()).isGreaterThanOrEqualTo(1);
        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(jsonPath("$.apto").value(true));

        Instant inicio = Instant.now().minus(3, ChronoUnit.HOURS);
        long escala = corpo(enviar(post("/api/v1/motoristas/" + id + "/descansos"), operacional,
                Map.of("dataInicio", inicio.toString())).andExpect(status().isCreated())).get("id").asLong();
        enviar(post("/api/v1/motoristas/" + id + "/descansos"), operacional, null)
                .andExpect(status().isUnprocessableEntity());
        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(jsonPath("$.apto").value(false))
                .andExpect(jsonPath("$.motivos[0]").value(org.hamcrest.Matchers.startsWith("Descanso insuficiente")));
        enviar(get("/api/v1/motoristas/" + id + "/jornada"), operacional, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.emDescanso").value(true));
        enviar(post("/api/v1/motoristas/" + id + "/descansos/" + escala + "/encerrar"), operacional, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.liberado").value(false));
        enviar(post("/api/v1/motoristas/" + id + "/descansos/" + escala + "/encerrar"), operacional, null)
                .andExpect(status().isUnprocessableEntity());

        long completo = corpo(enviar(post("/api/v1/motoristas/" + id + "/descansos"), operacional,
                Map.of("dataInicio", Instant.now().minus(12, ChronoUnit.HOURS).toString()))
                .andExpect(status().isCreated())).get("id").asLong();
        enviar(post("/api/v1/motoristas/" + id + "/descansos/" + completo + "/encerrar"), operacional, null)
                .andExpect(jsonPath("$.liberado").value(true));
        enviar(get("/api/v1/motoristas/" + id + "/aptidao"), operacional, null).andExpect(jsonPath("$.apto").value(true));

        enviar(post("/api/v1/motoristas/" + id + "/jornadas"), operacional, Map.of("tipoRegistro", "DIRECAO",
                "dataInicio", Instant.now().minus(2, ChronoUnit.HOURS).toString(), "horasDirigidas", 2,
                "viagemId", UUID.randomUUID().toString())).andExpect(status().isNotFound());
    }

    @Test
    void regrasDeJornadaSaoEditaveisEOpenApiListaOsEndpoints() throws Exception {
        String operacional = tokenDe("oper-mot3@translog.test", "Operacional");
        enviar(get("/api/v1/regras-jornada"), operacional, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].limiteHorasDirecaoDia").exists());
        enviar(get("/api/v1/regras-jornada"), tokenDe("fin-mot@translog.test", "Financeiro"), null)
                .andExpect(status().isForbidden());

        String docs = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        assertThat(docs).contains("/api/v1/motoristas/{id}/aptidao", "/api/v1/motoristas/{id}/documentos",
                "/api/v1/motoristas/{id}/descansos", "/api/v1/regras-jornada");
    }
}
