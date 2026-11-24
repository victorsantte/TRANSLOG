package com.translog.viagens.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

/** O Financeiro consulta viagens (VIAGEM_CONSULTAR, V102) sem poder gerenciá-las; os demais perfis não mudam. */
class FinanceiroConsultaViagensTest extends CenarioDeViagem {

    private String token(String prefixo, String perfil) throws Exception {
        return tokenDe(prefixo + UUID.randomUUID().toString().substring(0, 8) + "@translog.test", perfil);
    }

    @Test
    void financeiroLeViagensMasNaoAsGerencia() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();

        JsonNode lista = corpo(enviar(get("/api/v1/viagens?motoristaId=" + r.idMotorista()), m.financeiro(), null)
                .andExpect(status().isOk()));
        assertThat(lista.get("content")).hasSize(1);
        assertThat(lista.get("content").get(0).get("id").asString()).isEqualTo(id);
        enviar(get("/api/v1/viagens/" + id), m.financeiro(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        enviar(post("/api/v1/viagens"), m.financeiro(),
                pedidoDeViagem(m, r, Instant.now().plus(2, ChronoUnit.HOURS), p1)).andExpect(status().isForbidden());
        enviar(put("/api/v1/viagens/" + id + "/roteiro"), m.financeiro(), Map.of("paradas", List.of(1)))
                .andExpect(status().isForbidden());
        for (String acao : List.of("iniciar", "finalizar", "cancelar")) {
            enviar(post("/api/v1/viagens/" + id + "/" + acao), m.financeiro(), null)
                    .andExpect(status().isForbidden());
        }
        enviar(get("/api/v1/pedidos"), m.financeiro(), null).andExpect(status().isForbidden());
    }

    @Test
    void administracaoContinuaSemVerViagensEOutrosPerfisNaoMudam() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();

        enviar(get("/api/v1/viagens"), token("adm-vc", "Administração"), null).andExpect(status().isForbidden());
        enviar(get("/api/v1/viagens/" + id), token("adm-vc", "Administração"), null)
                .andExpect(status().isForbidden());
        for (String leitor : List.of(token("dir-vc", "Diretoria"), m.gestao(), m.operacional())) {
            enviar(get("/api/v1/viagens/" + id), leitor, null).andExpect(status().isOk());
            enviar(get("/api/v1/viagens?motoristaId=" + r.idMotorista()), leitor, null).andExpect(status().isOk());
        }
        enviar(get("/api/v1/pedidos"), token("dir-vc", "Diretoria"), null).andExpect(status().isForbidden());
        enviar(post("/api/v1/viagens/" + id + "/cancelar"), m.gestao(), null).andExpect(status().isForbidden());
        enviar(post("/api/v1/viagens/" + id + "/cancelar"), token("dir-vc", "Diretoria"), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void motoristaContinuaVendoSoAsProprias() throws Exception {
        Mundo m = mundo();
        Recursos a = recursos(m);
        Recursos b = recursos(m);
        String idA = criarViagem(m, a, pedido(m, "SECA", "100", "1", DESTINO_A)).get("id").asString();
        String idB = criarViagem(m, b, pedido(m, "SECA", "100", "1", DESTINO_B)).get("id").asString();

        JsonNode daA = corpo(enviar(get("/api/v1/viagens"), a.tokenMotorista(), null).andExpect(status().isOk()));
        assertThat(daA.get("content")).hasSize(1);
        assertThat(daA.get("content").get(0).get("id").asString()).isEqualTo(idA);
        enviar(get("/api/v1/viagens/" + idB), a.tokenMotorista(), null).andExpect(status().isForbidden());
        enviar(get("/api/v1/viagens/" + idA), b.tokenMotorista(), null).andExpect(status().isForbidden());
    }

    @Test
    void permissaoDoFinanceiroExisteUmaUnicaVezEADiretoriaNaoDuplica() {
        assertThat(linhas("Financeiro")).isEqualTo(1);
        assertThat(linhas("Diretoria")).isEqualTo(1);
        assertThat(jdbc.sql("""
                SELECT count(*) FROM perfil_permissao pp JOIN perfil p ON p.id_perfil = pp.id_perfil
                JOIN permissao m ON m.id_permissao = pp.id_permissao
                WHERE p.nome = 'Financeiro' AND m.codigo IN ('VIAGEM_GERENCIAR', 'PEDIDO_GERENCIAR', 'ARMAZEM_GERENCIAR')
                """).query(Long.class).single()).isZero();
    }

    private long linhas(String perfil) {
        return jdbc.sql("""
                SELECT count(*) FROM perfil_permissao pp JOIN perfil p ON p.id_perfil = pp.id_perfil
                JOIN permissao m ON m.id_permissao = pp.id_permissao
                WHERE p.nome = :p AND m.codigo = 'VIAGEM_CONSULTAR'
                """).param("p", perfil).query(Long.class).single();
    }
}
