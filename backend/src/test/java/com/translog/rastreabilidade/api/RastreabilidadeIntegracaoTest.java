package com.translog.rastreabilidade.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.translog.rastreabilidade.application.AlertaDeSla;
import com.translog.rastreabilidade.application.DesfechoDeCargaRegistrado;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoRotinaSla;
import com.translog.rastreabilidade.domain.TipoOcorrencia;
import com.translog.rastreabilidade.infrastructure.RotinaSla;
import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

@RecordApplicationEvents
class RastreabilidadeIntegracaoTest extends CenarioDeViagem {

    private static final byte[] PNG = { (byte) 0x89, 'P', 'N', 'G' };

    @Autowired
    private ApplicationEvents eventos;

    @Autowired
    private RotinaSla rotinaSla;

    private String iniciar(Mundo m, JsonNode viagem, String... pedidosIds) throws Exception {
        String id = viagem.get("id").asString();
        prepararDocumentosFiscais(m, id, pedidosIds);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        return id;
    }

    private ResultActions registrar(String token, String pedido, String tipo, Map<String, Object> extras)
            throws Exception {
        Map<String, Object> corpo = new LinkedHashMap<>(Map.of("tipo", tipo, "descricao", "Registro de teste"));
        corpo.putAll(extras);
        return enviar(post("/api/v1/pedidos/" + pedido + "/ocorrencias"), token, corpo);
    }

    private ResultActions entregar(String token, String pedido, MockMultipartFile arquivo, String recebedor)
            throws Exception {
        MockMultipartHttpServletRequestBuilder req = multipart(
                "/api/v1/motorista/minha-viagem/pedidos/" + pedido + "/entregar");
        if (arquivo != null) {
            req.file(arquivo).param("tipoComprovante", "ASSINATURA").param("documentoRecebedor", "12345678900");
            if (recebedor != null) {
                req.param("nomeRecebedor", recebedor);
            }
        }
        return mvc.perform(req.header("Authorization", "Bearer " + token));
    }

    private long contar(String tabela, String pedido) {
        return jdbc.sql("SELECT count(*) FROM " + tabela + " WHERE id_pedido = (SELECT id_pedido FROM "
                + "pedido_transporte WHERE public_id = :p::uuid)").param("p", pedido).query(Long.class).single();
    }

    private void definirPrazo(String pedido, String intervalo) {
        jdbc.sql("UPDATE sla_acompanhamento SET prazo_limite = now() + :i::interval WHERE id_pedido = "
                + "(SELECT id_pedido FROM pedido_transporte WHERE public_id = :p::uuid)")
                .param("i", intervalo).param("p", pedido).update();
    }

    private JsonNode sla(Mundo m, String pedido) throws Exception {
        return corpo(enviar(get("/api/v1/pedidos/" + pedido + "/sla"), m.operacional(), null)
                .andExpect(status().isOk()));
    }

    private List<String> statusDaTrilha(JsonNode trilha) {
        List<String> novos = new ArrayList<>();
        trilha.forEach(e -> novos.add(e.get("statusNovo").asString()));
        return novos;
    }

    private long alertas(String pedido) {
        long idPedido = jdbc.sql("SELECT id_pedido FROM pedido_transporte WHERE public_id = :p::uuid")
                .param("p", pedido).query(Long.class).single();
        return eventos.stream(AlertaDeSla.class).filter(a -> a.idPedido() == idPedido).count();
    }

    @Test
    void ocorrenciasAtualizamPedidoTrilhaSlaEFechamentoDaViagem() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "300", "2", DESTINO_A);
        String p2 = pedido(m, "SECA", "300", "2", DESTINO_B);
        String p3 = pedido(m, "SECA", "300", "2", DESTINO_A);
        JsonNode viagem = criarViagem(m, r, p1, p2, p3);
        String idViagem = viagem.get("id").asString();

        registrar(m.operacional(), p1, "ENTREGUE", Map.of()).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("viagem em rota")));
        assertThat(sla(m, p1).get("status").asString()).isEqualTo("NO_PRAZO");

        iniciar(m, viagem, p1, p2, p3);
        enviar(post("/api/v1/motoristas/" + r.idMotorista() + "/jornadas"), m.operacional(), Map.of("tipoRegistro",
                "DIRECAO", "dataInicio", Instant.now().minus(2, ChronoUnit.HOURS).toString(), "horasDirigidas", 2,
                "viagemId", idViagem)).andExpect(status().isCreated());

        enviar(get("/api/v1/motorista/minha-viagem"), r.tokenMotorista(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.viagemId").value(idViagem)).andExpect(jsonPath("$.status").value("EM_ROTA"))
                .andExpect(jsonPath("$.entregas.length()").value(3))
                .andExpect(jsonPath("$.entregas[0].pendente").value(true))
                .andExpect(jsonPath("$.entregas[0].latitude").isNumber());

        JsonNode slaAberto = sla(m, p1);
        assertThat(slaAberto.get("status").asString()).isEqualTo("NO_PRAZO");
        assertThat(slaAberto.get("tempoRestantePct").decimalValue()).isBetween(new java.math.BigDecimal("99"),
                new java.math.BigDecimal("100"));
        assertThat(slaAberto.get("dataEntregaReal").isNull()).isTrue();

        String resposta = entregar(r.tokenMotorista(), p1,
                new MockMultipartFile("arquivo", "assinatura.png", "image/png", PNG), "Maria")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("ENTREGUE"))
                .andExpect(jsonPath("$.viagemId").value(idViagem))
                .andExpect(jsonPath("$.comprovantes.length()").value(1))
                .andExpect(jsonPath("$.comprovantes[0].tipo").value("ASSINATURA"))
                .andReturn().getResponse().getContentAsString();
        long idOcorrencia = ler(resposta).get("id").asLong();
        statusDoPedido(m, p1, "ENTREGUE");

        entregar(r.tokenMotorista(), p1, new MockMultipartFile("arquivo", "outra.png", "image/png", PNG), "Maria")
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(idOcorrencia))
                .andExpect(jsonPath("$.comprovantes.length()").value(1));
        registrar(m.operacional(), p1, "ENTREGUE", Map.of()).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(idOcorrencia));
        assertThat(contar("ocorrencia_entrega", p1)).isEqualTo(1);
        assertThat(jdbc.sql("SELECT count(*) FROM comprovante_entrega WHERE id_ocorrencia = :o")
                .param("o", idOcorrencia).query(Long.class).single()).isEqualTo(1);
        assertThat(contar("evento_rastreamento", p1)).isEqualTo(4);

        registrar(m.operacional(), p1, "DEVOLUCAO", Map.of()).andExpect(status().isUnprocessableEntity());
        statusDoPedido(m, p1, "ENTREGUE");

        long atraso = ler(registrar(r.tokenMotorista(), p2, "ATRASO", Map.of("latitude", -23.5, "longitude", -46.6))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        registrar(r.tokenMotorista(), p2, "ATRASO", Map.of()).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(atraso));
        statusDoPedido(m, p2, "EM_ROTA");
        assertThat(contar("evento_rastreamento", p2)).isEqualTo(3);
        assertThat(sla(m, p2).get("status").asString()).isNotEqualTo("CONCLUIDO");

        registrar(m.operacional(), p2, "AVARIA", Map.of("descricao", "Caixa amassada")).andExpect(status().isCreated());
        registrar(m.operacional(), p2, "AVARIA", Map.of()).andExpect(status().isOk());
        statusDoPedido(m, p2, "AVARIADO");
        JsonNode avarias = corpo(enviar(get("/api/v1/pedidos/" + p2 + "/avarias"), m.operacional(), null)
                .andExpect(status().isOk()));
        assertThat(avarias).hasSize(1);
        assertThat(avarias.get(0).get("status").asString()).isEqualTo("PENDENTE");
        assertThat(avarias.get(0).get("descricao").asString()).isEqualTo("Caixa amassada");

        enviar(post("/api/v1/viagens/" + idViagem + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("sem ocorrência final")));

        registrar(m.operacional(), p3, "DEVOLUCAO", Map.of()).andExpect(status().isCreated());
        statusDoPedido(m, p3, "DEVOLVIDO");
        enviar(post("/api/v1/viagens/" + idViagem + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("avaria pendente")));

        long idAvaria = avarias.get(0).get("id").asLong();
        enviar(post("/api/v1/avarias/" + idAvaria + "/justificar"), m.operacional(),
                Map.of("justificativa", "Seguro acionado")).andExpect(status().isOk());
        enviar(post("/api/v1/viagens/" + idViagem + "/finalizar"), m.operacional(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));

        JsonNode trilha = corpo(enviar(get("/api/v1/pedidos/" + p1 + "/rastreamento"), m.gestao(), null)
                .andExpect(status().isOk()));
        assertThat(statusDaTrilha(trilha)).containsExactly("AGUARDANDO_CONSOLIDACAO", "CONSOLIDADO", "EM_ROTA",
                "ENTREGUE");
        assertThat(trilha.get(0).get("statusAnterior").asString()).isEqualTo("NOVO");
        assertThat(trilha.get(2).get("statusAnterior").asString()).isEqualTo("CONSOLIDADO");
        assertThat(trilha.get(0).get("viagemId").isNull()).isTrue();
        assertThat(trilha.get(2).get("viagemId").asString()).isEqualTo(idViagem);
        assertThat(trilha.get(3).get("viagemId").asString()).isEqualTo(idViagem);
        assertThat(trilha.get(3).get("usuarioId").asLong()).isPositive();
        assertThat(trilha.get(3).get("descricao").asString()).contains("EM_ROTA").contains("ENTREGUE");
        assertThat(statusDaTrilha(corpo(enviar(get("/api/v1/pedidos/" + p2 + "/rastreamento"), m.operacional(),
                null)))).containsExactly("AGUARDANDO_CONSOLIDACAO", "CONSOLIDADO", "EM_ROTA", "AVARIADO");
        assertThat(statusDaTrilha(corpo(enviar(get("/api/v1/pedidos/" + p3 + "/rastreamento"), m.operacional(),
                null)))).endsWith("DEVOLVIDO");

        JsonNode slaP1 = sla(m, p1);
        assertThat(slaP1.get("status").asString()).isEqualTo("CONCLUIDO");
        assertThat(slaP1.get("entregueNoPrazo").asBoolean()).isTrue();
        assertThat(slaP1.get("dataEntregaReal").isNull()).isFalse();
        assertThat(slaP1.get("tempoRestantePct").isNull()).isTrue();
        JsonNode slaP2 = sla(m, p2);
        assertThat(slaP2.get("status").asString()).isEqualTo("CONCLUIDO");
        assertThat(slaP2.get("entregueNoPrazo").asBoolean()).isFalse();
        assertThat(sla(m, p3).get("entregueNoPrazo").asBoolean()).isFalse();

        JsonNode listadas = corpo(enviar(get("/api/v1/pedidos/" + p2 + "/ocorrencias"), m.operacional(), null)
                .andExpect(status().isOk()));
        assertThat(listadas).hasSize(2);
        assertThat(listadas.get(0).get("tipo").asString()).isEqualTo("ATRASO");
        assertThat(listadas.get(1).get("tipo").asString()).isEqualTo("AVARIA");
        assertThat(listadas.get(1).get("viagemId").asString()).isEqualTo(idViagem);

        var desfechos = eventos.stream(DesfechoDeCargaRegistrado.class).toList();
        assertThat(desfechos).hasSize(3);
        assertThat(desfechos).extracting(DesfechoDeCargaRegistrado::tipo)
                .containsExactly(TipoOcorrencia.ENTREGUE, TipoOcorrencia.AVARIA, TipoOcorrencia.DEVOLUCAO);
        assertThat(desfechos.get(0).idCliente()).isEqualTo(m.idCliente());
    }

    @Test
    void motoristaSoRegistraNasProprioasViagensEOsDadosInvalidosSaoRecusados() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        Recursos outro = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String p2 = pedido(m, "SECA", "100", "1", DESTINO_B);
        String solto = pedido(m, "SECA", "100", "1", DESTINO_B);
        JsonNode viagem = criarViagem(m, r, p1, p2);

        registrar(m.operacional(), solto, "ATRASO", Map.of()).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("não está em nenhuma")));
        registrar(m.operacional(), UUID.randomUUID().toString(), "ATRASO", Map.of()).andExpect(status().isNotFound());
        enviar(get("/api/v1/pedidos/" + UUID.randomUUID() + "/rastreamento"), m.operacional(), null)
                .andExpect(status().isNotFound());
        iniciar(m, viagem, p1, p2);

        registrar(outro.tokenMotorista(), p1, "ATRASO", Map.of()).andExpect(status().isForbidden());
        enviar(get("/api/v1/pedidos/" + p1 + "/rastreamento"), outro.tokenMotorista(), null)
                .andExpect(status().isForbidden());
        enviar(get("/api/v1/pedidos/" + p1 + "/ocorrencias"), outro.tokenMotorista(), null)
                .andExpect(status().isForbidden());
        enviar(get("/api/v1/pedidos/" + p1 + "/sla"), outro.tokenMotorista(), null).andExpect(status().isForbidden());
        enviar(get("/api/v1/pedidos/" + solto + "/rastreamento"), r.tokenMotorista(), null)
                .andExpect(status().isForbidden());
        enviar(get("/api/v1/motorista/minha-viagem"), outro.tokenMotorista(), null).andExpect(status().isNotFound());
        enviar(get("/api/v1/motorista/minha-viagem"), m.operacional(), null).andExpect(status().isForbidden());
        entregar(m.operacional(), p1, null, null).andExpect(status().isForbidden());
        registrar(m.gestao(), p1, "ATRASO", Map.of()).andExpect(status().isForbidden());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), null, Map.of("tipo", "ATRASO", "descricao", "x"))
                .andExpect(status().isUnauthorized());
        enviar(get("/api/v1/pedidos/" + p1 + "/rastreamento"), r.tokenMotorista(), null).andExpect(status().isOk());

        registrar(r.tokenMotorista(), p1, "ATRASO", Map.of("latitude", -23.5)).andExpect(status().isUnprocessableEntity());
        registrar(r.tokenMotorista(), p1, "ATRASO", Map.of("latitude", 91, "longitude", 0))
                .andExpect(status().isUnprocessableEntity());
        registrar(r.tokenMotorista(), p1, "ATRASO", Map.of("descricao", " ")).andExpect(status().isBadRequest());
        registrar(r.tokenMotorista(), p1, "SUMIU", Map.of()).andExpect(status().isBadRequest());

        entregar(r.tokenMotorista(), p1, new MockMultipartFile("arquivo", "x.txt", "text/plain", PNG), "Maria")
                .andExpect(status().isUnprocessableEntity());
        entregar(r.tokenMotorista(), p1, new MockMultipartFile("arquivo", "x.png", "image/png", PNG), null)
                .andExpect(status().isUnprocessableEntity());
        statusDoPedido(m, p1, "EM_ROTA");
        assertThat(contar("ocorrencia_entrega", p1)).isZero();

        registrar(r.tokenMotorista(), p1, "ATRASO", Map.of()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.latitude").value(-23.6)).andExpect(jsonPath("$.longitude").value(-46.7));
        long idOcorrencia = ler(registrar(r.tokenMotorista(), p1, "ATRASO", Map.of()).andReturn().getResponse()
                .getContentAsString()).get("id").asLong();

        MockMultipartFile foto = new MockMultipartFile("arquivo", "foto.png", "image/png", PNG);
        long idComprovante = ler(mvc.perform(multipart("/api/v1/ocorrencias/" + idOcorrencia + "/comprovantes")
                .file(foto).param("tipo", "FOTO").param("nomeRecebedor", "João").param("documentoRecebedor", "99")
                .header("Authorization", "Bearer " + r.tokenMotorista())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("FOTO")).andReturn().getResponse().getContentAsString())
                .get("id").asLong();
        mvc.perform(multipart("/api/v1/ocorrencias/" + idOcorrencia + "/comprovantes").file(foto)
                .param("tipo", "FOTO").param("nomeRecebedor", "João").param("documentoRecebedor", "99")
                .header("Authorization", "Bearer " + outro.tokenMotorista())).andExpect(status().isForbidden());
        mvc.perform(multipart("/api/v1/ocorrencias/" + idOcorrencia + "/comprovantes")
                .file(new MockMultipartFile("arquivo", "x.exe", "application/octet-stream", PNG))
                .param("tipo", "DOCUMENTO").param("nomeRecebedor", "João").param("documentoRecebedor", "99")
                .header("Authorization", "Bearer " + r.tokenMotorista())).andExpect(status().isUnprocessableEntity());
        mvc.perform(multipart("/api/v1/ocorrencias/999999999/comprovantes").file(foto).param("tipo", "FOTO")
                .param("nomeRecebedor", "João").param("documentoRecebedor", "99")
                .header("Authorization", "Bearer " + r.tokenMotorista())).andExpect(status().isNotFound());

        enviar(get("/api/v1/comprovantes/" + idComprovante + "/arquivo"), m.operacional(), null)
                .andExpect(status().isOk()).andExpect(content().bytes(PNG));
        enviar(get("/api/v1/comprovantes/" + idComprovante + "/arquivo"), outro.tokenMotorista(), null)
                .andExpect(status().isForbidden());
        enviar(get("/api/v1/comprovantes/999999999/arquivo"), m.operacional(), null).andExpect(status().isNotFound());
        enviar(get("/api/v1/pedidos/" + p1 + "/ocorrencias"), r.tokenMotorista(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].comprovantes[0].nomeRecebedor").value("João"));
    }

    @Test
    void rotinaDeSlaRecalculaStatusEEmiteAlertaUmaVezPorMudanca() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String p2 = pedido(m, "SECA", "100", "1", DESTINO_B);
        iniciar(m, criarViagem(m, r, p1, p2), p1, p2);

        definirPrazo(p1, "6 hours");
        ResultadoRotinaSla primeira = rotinaSla.executar();

        JsonNode emRisco = sla(m, p1);
        assertThat(emRisco.get("status").asString()).isEqualTo("EM_RISCO");
        assertThat(emRisco.get("tempoRestantePct").decimalValue()).isBetween(new java.math.BigDecimal("12.4"),
                new java.math.BigDecimal("12.5"));
        assertThat(primeira.avaliados()).isGreaterThanOrEqualTo(2);
        assertThat(primeira.alertas()).isGreaterThanOrEqualTo(1);
        assertThat(alertas(p1)).isEqualTo(1);
        assertThat(sla(m, p2).get("status").asString()).isEqualTo("NO_PRAZO");
        assertThat(alertas(p2)).isZero();

        rotinaSla.executar();
        assertThat(alertas(p1)).isEqualTo(1);

        definirPrazo(p1, "-1 hour");
        rotinaSla.executar();
        JsonNode violado = sla(m, p1);
        assertThat(violado.get("status").asString()).isEqualTo("VIOLADO");
        assertThat(violado.get("tempoRestantePct").decimalValue()).isEqualByComparingTo("0");
        assertThat(alertas(p1)).isEqualTo(2);

        entregar(r.tokenMotorista(), p1, null, null).andExpect(status().isCreated());
        JsonNode concluido = sla(m, p1);
        assertThat(concluido.get("status").asString()).isEqualTo("CONCLUIDO");
        assertThat(concluido.get("entregueNoPrazo").asBoolean()).isFalse();
        rotinaSla.executar();
        assertThat(sla(m, p1).get("status").asString()).isEqualTo("CONCLUIDO");
        assertThat(alertas(p1)).isEqualTo(2);

        definirPrazo(p2, "2 hours");
        registrar(r.tokenMotorista(), p2, "ATRASO", Map.of()).andExpect(status().isCreated());
        assertThat(sla(m, p2).get("status").asString()).isEqualTo("EM_RISCO");
        assertThat(alertas(p2)).isEqualTo(1);

        definirPrazo(p2, "1 hour");
        entregar(r.tokenMotorista(), p2, null, null).andExpect(status().isCreated());
        assertThat(sla(m, p2).get("entregueNoPrazo").asBoolean()).isTrue();
    }

    @Test
    void cancelarPedidoOuViagemDescartaOSlaERegistraATrilha() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String p2 = pedido(m, "SECA", "100", "1", DESTINO_B);
        enviar(get("/api/v1/pedidos/" + p1 + "/sla"), m.operacional(), null).andExpect(status().isNotFound());

        JsonNode viagem = criarViagem(m, r, p1, p2);
        sla(m, p1);
        sla(m, p2);

        enviar(post("/api/v1/pedidos/" + p2 + "/cancelar"), m.operacional(), null).andExpect(status().isOk());
        enviar(get("/api/v1/pedidos/" + p2 + "/sla"), m.operacional(), null).andExpect(status().isNotFound());
        assertThat(statusDaTrilha(corpo(enviar(get("/api/v1/pedidos/" + p2 + "/rastreamento"), m.operacional(),
                null)))).containsExactly("AGUARDANDO_CONSOLIDACAO", "CONSOLIDADO", "CANCELADO");

        enviar(post("/api/v1/viagens/" + viagem.get("id").asString() + "/cancelar"), m.operacional(), null)
                .andExpect(status().isOk());
        enviar(get("/api/v1/pedidos/" + p1 + "/sla"), m.operacional(), null).andExpect(status().isNotFound());
        JsonNode trilha = corpo(enviar(get("/api/v1/pedidos/" + p1 + "/rastreamento"), m.operacional(), null));
        assertThat(statusDaTrilha(trilha)).containsExactly("AGUARDANDO_CONSOLIDACAO", "CONSOLIDADO",
                "AGUARDANDO_CONSOLIDACAO");

        criarViagem(m, r, p1);
        sla(m, p1);
    }

    @Test
    void openApiExpoeOsEndpointsDaRastreabilidade() throws Exception {
        String docs = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();

        assertThat(docs).contains("/api/v1/pedidos/{pedidoId}/rastreamento", "/api/v1/pedidos/{pedidoId}/ocorrencias",
                "/api/v1/pedidos/{pedidoId}/sla", "/api/v1/ocorrencias/{id}/comprovantes",
                "/api/v1/comprovantes/{id}/arquivo", "/api/v1/motorista/minha-viagem",
                "/api/v1/motorista/minha-viagem/pedidos/{pedidoId}/entregar");
    }

    private void statusDoPedido(Mundo m, String pedido, String esperado) throws Exception {
        enviar(get("/api/v1/pedidos/" + pedido), m.operacional(), null).andExpect(jsonPath("$.status").value(esperado));
    }
}
