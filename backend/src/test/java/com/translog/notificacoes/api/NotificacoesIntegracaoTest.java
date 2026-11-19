package com.translog.notificacoes.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

import com.translog.notificacoes.application.MensagemDeEvento;
import com.translog.notificacoes.infrastructure.MensageriaConfig;
import com.translog.notificacoes.infrastructure.PublicadorDeEventos;
import com.translog.testes.IntegracaoBase;

import tools.jackson.databind.json.JsonMapper;

class NotificacoesIntegracaoTest extends IntegracaoBase {

    @Autowired
    private PublicadorDeEventos publicador;

    @Autowired
    private RabbitTemplate rabbit;

    @Autowired
    private JsonMapper json;

    private void esperar(String token, int quantidade) throws Exception {
        long limite = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < limite) {
            var pagina = corpo(enviar(get("/api/v1/notificacoes"), token, null));
            if (pagina.get("page").get("totalElements").asInt() >= quantidade) {
                return;
            }
            Thread.sleep(200);
        }
        throw new AssertionError("notificação não chegou");
    }

    @Test
    void eventoNaFilaViraNotificacaoIdempotenteEPodeSerLida() throws Exception {
        String gestao = tokenDe("gestao-nt@translog.test", "Gestão");
        publicador.publicar(new MensagemDeEvento("SLA_EM_RISCO", "sla_acompanhamento", 4242L, "SLA em risco",
                "Pedido perto do prazo"));
        esperar(gestao, 1);
        publicador.publicar(new MensagemDeEvento("SLA_EM_RISCO", "sla_acompanhamento", 4242L, "SLA em risco",
                "Pedido perto do prazo"));
        Thread.sleep(500);
        enviar(get("/api/v1/notificacoes"), gestao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].lida").value(false));
        enviar(get("/api/v1/notificacoes/nao-lidas"), gestao, null).andExpect(jsonPath("$.naoLidas").value(1));
        long id = corpo(enviar(get("/api/v1/notificacoes"), gestao, null)).get("content").get(0).get("id").asLong();
        enviar(post("/api/v1/notificacoes/" + id + "/lida"), gestao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.lida").value(true));
        enviar(get("/api/v1/notificacoes/nao-lidas"), gestao, null).andExpect(jsonPath("$.naoLidas").value(0));
        enviar(post("/api/v1/notificacoes/" + id + "/lida"), gestao, null).andExpect(status().isUnprocessableEntity());
        enviar(get("/api/v1/notificacoes"), tokenDe("oper-nt@translog.test", "Operacional"), null)
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void dashboardERelatorioRespeitamPermissaoFinanceira() throws Exception {
        String gestao = tokenDe("gestao-nt2@translog.test", "Gestão");
        String diretoria = tokenDe("dir-nt@translog.test", "Diretoria");
        enviar(get("/api/v1/dashboard"), gestao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.indicadores.otif").exists())
                .andExpect(jsonPath("$.indicadores.rentabilidade_por_rota").doesNotExist());
        enviar(get("/api/v1/dashboard"), diretoria, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.indicadores.rentabilidade_por_rota").exists());
        enviar(get("/api/v1/dashboard"), tokenDe("oper-nt2@translog.test", "Operacional"), null)
                .andExpect(status().isForbidden());

        enviar(post("/api/v1/relatorios"), gestao, Map.of("tipo", "FINANCEIRO", "formato", "PDF", "de",
                LocalDate.now().withDayOfMonth(1).toString())).andExpect(status().isForbidden());
        var criado = corpo(enviar(post("/api/v1/relatorios"), diretoria, Map.of("tipo", "FINANCEIRO", "formato", "XLSX",
                "de", LocalDate.now().withDayOfMonth(1).toString(), "ate", LocalDate.now().toString()))
                .andExpect(status().isOk()));
        enviar(get("/api/v1/relatorios/" + criado.get("id").asLong() + "/arquivo"), diretoria, null)
                .andExpect(status().isOk());
        enviar(post("/api/v1/relatorios"), gestao, Map.of("tipo", "OPERACIONAL", "formato", "PDF", "de",
                LocalDate.now().toString())).andExpect(status().isOk());

        String docs = enviar(get("/v3/api-docs"), tokenAdmin(), null).andReturn().getResponse().getContentAsString();
        assertThat(docs).contains("/api/v1/notificacoes", "/api/v1/dashboard", "/api/v1/relatorios");
        assertThat(rabbit).isNotNull();
        assertThat(json.readTree("{\"tipo\":\"SLA_EM_RISCO\"}").get("tipo").asString()).isEqualTo("SLA_EM_RISCO");
        assertThat(MensageriaConfig.FILA).isEqualTo("translog.notificacoes");
    }
}
