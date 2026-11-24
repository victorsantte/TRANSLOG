package com.translog.rastreabilidade.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import com.translog.testes.IntegracaoBase;

import tools.jackson.databind.JsonNode;

/** GET /motorista/minha-viagem sobre o seed de demonstração (db/dev), em um banco próprio do teste. */
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/dev")
class MinhaViagemDemonstracaoTest extends IntegracaoBase {

    private static final String SENHA_DEMO = "Demo@12345";

    private static final Set<String> CHAVES_PROIBIDAS = Set.of("tomador", "remetente", "cpf", "cnpj", "documento",
            "telefone", "email", "valor", "valorFrete", "valorMultaSla", "valorTotal", "valorDeclarado", "peso",
            "pesoKg", "pesoTotalKg", "volume", "volumeM3", "volumeTotalM3", "itens", "idCliente", "chaveAcesso",
            "cte", "mdfe", "nfe", "fiscal", "inscricaoEstadual");

    @Test
    void motoristaDemoRecebeVgDemo1ComDestinatarioEnderecoEJanela() throws Exception {
        String token = login("motorista@translog.local", SENHA_DEMO);

        JsonNode viagem = corpo(enviar(get("/api/v1/motorista/minha-viagem"), token, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.codigo").value("VG-DEMO-1"))
                .andExpect(jsonPath("$.status").value("EM_ROTA")));

        JsonNode entregas = viagem.get("entregas");
        assertThat(entregas).isNotEmpty();
        assertThat(entregas.get(0).get("numero").asString()).isEqualTo("PED-DEMO-1");
        for (JsonNode e : entregas) {
            assertThat(e.get("destinatario").asString()).isEqualTo("Destinatário Demo");
            JsonNode end = e.get("endereco");
            assertThat(end.get("logradouro").asString()).isEqualTo("Rua Destino Demo");
            for (String campo : new String[] { "numero", "complemento", "bairro", "cidade", "uf", "cep" }) {
                assertThat(end.get(campo).isString()).as(campo).isTrue();
            }
            assertThat(end.get("uf").asString()).isEqualTo("SP");
            Instant inicio = Instant.parse(e.get("janelaEntrega").get("inicio").asString());
            Instant fim = Instant.parse(e.get("janelaEntrega").get("fim").asString());
            assertThat(inicio).isBefore(fim);
            assertThat(fim).isAfter(Instant.parse("2026-11-24T00:00:00Z"));
            assertThat(e.get("latitude").isNumber()).isTrue();
            assertThat(e.get("longitude").isNumber()).isTrue();
        }

        Set<String> chaves = new HashSet<>();
        coletarChaves(viagem, chaves);
        assertThat(chaves).doesNotContainAnyElementsOf(CHAVES_PROIBIDAS);
    }

    @Test
    void motorista2ContinuaSemViagemESemErro() throws Exception {
        String token = login("motorista2@translog.local", SENHA_DEMO);
        enviar(get("/api/v1/motorista/minha-viagem"), token, null).andExpect(status().isNotFound());
    }

    private static void coletarChaves(JsonNode no, Set<String> chaves) {
        if (no.isObject()) {
            no.properties().forEach(e -> {
                chaves.add(e.getKey());
                coletarChaves(e.getValue(), chaves);
            });
        } else if (no.isArray()) {
            no.forEach(item -> coletarChaves(item, chaves));
        }
    }
}
