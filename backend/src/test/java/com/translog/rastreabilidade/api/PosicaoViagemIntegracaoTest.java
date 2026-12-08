package com.translog.rastreabilidade.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

/** Trilha de GPS do motorista (RF-20) contra PostgreSQL e MongoDB reais. */
class PosicaoViagemIntegracaoTest extends CenarioDeViagem {

    private String url(String viagemId) {
        return "/api/v1/motorista/viagens/" + viagemId + "/posicoes";
    }

    private Map<String, Object> posicao(double latitude, double longitude, Instant capturadoEm) {
        return Map.of("latitude", latitude, "longitude", longitude, "capturadoEm", capturadoEm.toString());
    }

    @Test
    void motoristaRegistraPosicoesEAsLeEmOrdemCronologica() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String viagemId = criarViagem(m, r, p1).get("id").asString();
        Instant agora = Instant.now();

        enviar(get(url(viagemId)), r.tokenMotorista(), null).andExpect(status().isOk())
                .andExpect(content().json("[]", true));

        JsonNode primeira = corpo(enviar(post(url(viagemId)), r.tokenMotorista(),
                posicao(-23.61, -46.71, agora.minus(6, ChronoUnit.MINUTES))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString()).andExpect(jsonPath("$.viagemId").value(viagemId))
                .andExpect(jsonPath("$.latitude").value(-23.61)).andExpect(jsonPath("$.longitude").value(-46.71))
                .andExpect(jsonPath("$.recebidoEm").isString()));
        assertThat(primeira.get("viagemId").asString()).isEqualTo(viagemId);
        assertThat(capturadoEm(primeira)).isEqualTo(emMillis(agora.minus(6, ChronoUnit.MINUTES)));

        enviar(post(url(viagemId)), r.tokenMotorista(), posicao(-23.62, -46.72, agora))
                .andExpect(status().isCreated());
        enviar(post(url(viagemId)), r.tokenMotorista(), posicao(-23.60, -46.70, agora.minus(3, ChronoUnit.MINUTES)))
                .andExpect(status().isCreated());

        JsonNode trilha = corpo(enviar(get(url(viagemId)), r.tokenMotorista(), null).andExpect(status().isOk()));
        assertThat(trilha.size()).isEqualTo(3);
        assertThat(capturadoEm(trilha.get(0))).isEqualTo(emMillis(agora.minus(6, ChronoUnit.MINUTES)));
        assertThat(capturadoEm(trilha.get(1))).isEqualTo(emMillis(agora.minus(3, ChronoUnit.MINUTES)));
        assertThat(capturadoEm(trilha.get(2))).isEqualTo(emMillis(agora));
    }

    /** BSON Date guarda milissegundos: o Instant de ida e volta perde o que passar disso. */
    private static Instant capturadoEm(JsonNode posicao) {
        return emMillis(Instant.parse(posicao.get("capturadoEm").asString()));
    }

    private static Instant emMillis(Instant instante) {
        return instante.truncatedTo(ChronoUnit.MILLIS);
    }

    @Test
    void posicoesSaoRecusadasParaViagemDeOutroMotoristaEOsInvalidosSaoBarrados() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        Recursos outro = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String viagemId = criarViagem(m, r, p1).get("id").asString();
        Instant agora = Instant.now();

        enviar(post(url(viagemId)), outro.tokenMotorista(), posicao(-23.6, -46.7, agora))
                .andExpect(status().isForbidden());
        enviar(get(url(viagemId)), outro.tokenMotorista(), null).andExpect(status().isForbidden());
        enviar(post(url(viagemId)), null, posicao(-23.6, -46.7, agora)).andExpect(status().isUnauthorized());
        enviar(post(url(java.util.UUID.randomUUID().toString())), r.tokenMotorista(), posicao(-23.6, -46.7, agora))
                .andExpect(status().isForbidden());

        enviar(post(url(viagemId)), r.tokenMotorista(), posicao(91, -46.7, agora))
                .andExpect(status().isBadRequest());
        enviar(post(url(viagemId)), r.tokenMotorista(), posicao(-23.6, -181, agora))
                .andExpect(status().isBadRequest());
        enviar(post(url(viagemId)), r.tokenMotorista(), Map.of("latitude", -23.6, "longitude", -46.7))
                .andExpect(status().isBadRequest());

        enviar(post(url(viagemId)), r.tokenMotorista(), posicao(-23.6, -46.7, agora)).andExpect(status().isCreated());
        enviar(get(url(viagemId)), outro.tokenMotorista(), null).andExpect(status().isForbidden());
        List<String> ids = corpo(enviar(get(url(viagemId)), r.tokenMotorista(), null)).valueStream()
                .map(p -> p.get("id").asString()).toList();
        assertThat(ids).hasSize(1);
    }
}
