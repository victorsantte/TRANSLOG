package com.translog.rastreabilidade.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

/**
 * Testes de GET /api/v1/motorista/minha-viagem com os novos campos:
 * destinatario, endereco e janelaEntrega.
 *
 * <p>Cobertura:
 * <ul>
 *   <li>Motorista recebe os 3 novos campos preenchidos em cada entrega, na ordem do roteiro.</li>
 *   <li>Motorista sem viagem continua sem erro (404).</li>
 *   <li>A resposta NÃO contém chaves de tomador, remetente, CPF/CNPJ, telefone, valor, peso nem fiscal.</li>
 *   <li>Um motorista não obtém a viagem de outro.</li>
 *   <li>Perfis sem OCORRENCIA_REGISTRAR continuam com 403.</li>
 *   <li>POST de entrega continua funcionando.</li>
 * </ul>
 */
class MinhaViagemCamposEntregaTest extends CenarioDeViagem {

    private static final Map<String, Object> DESTINO_C = endereco(-23.50, -46.60, "Rua Destino C");

    /** Campos que nunca devem aparecer na resposta de minha-viagem (LGPD / minimização de dados). */
    private static final Set<String> CAMPOS_PROIBIDOS = Set.of(
            "tomador", "remetente", "cpf", "cnpj", "telefone", "email",
            "valor", "valorFrete", "valorMultaSla", "valorTotal", "valorDeclarado",
            "peso", "pesoTotalKg", "pesoKg", "volume", "volumeTotalM3",
            "fiscal", "cte", "mdfe", "nfe", "chaveAcesso", "itens",
            "documento", "inscricaoEstadual", "tipoPessoa", "idCliente");

    @Test
    void motoristaRecebeDestinatarioEnderecoEJanelaEmCadaEntrega() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        // Três destinos distintos, criados na ordem p1, p2, p3 (ordem de id e de criação).
        String p1 = pedido(m, "SECA", "300", "2", DESTINO_A);
        String p2 = pedido(m, "SECA", "200", "1", DESTINO_B);
        String p3 = pedido(m, "SECA", "100", "1", DESTINO_C);
        JsonNode viagem = criarViagem(m, r, p1, p2, p3);
        String idViagem = viagem.get("id").asString();

        // Roteiro definido pelo operacional: p3, p1, p2 (não coincide com a ordem de criação nem de id).
        Map<Double, String> pedidoPorLatitude = Map.of(-23.60, p1, -23.45, p2, -23.50, p3);
        List<String> roteiro = List.of(p3, p1, p2);
        List<Long> idsNaoEntrega = new ArrayList<>();
        Map<String, Long> paradaDoPedido = new HashMap<>();
        for (JsonNode parada : viagem.get("paradas")) {
            if (!"ENTREGA".equals(parada.get("tipo").asString())) {
                idsNaoEntrega.add(parada.get("id").asLong());
                continue;
            }
            double lat = jdbc.sql("SELECT latitude FROM endereco WHERE id_endereco = :e")
                    .param("e", parada.get("idEndereco").asLong()).query(java.math.BigDecimal.class).single()
                    .doubleValue();
            paradaDoPedido.put(pedidoPorLatitude.get(lat), parada.get("id").asLong());
        }
        assertThat(paradaDoPedido).hasSize(3);
        List<Long> paradasEmOrdem = new ArrayList<>(idsNaoEntrega);
        roteiro.forEach(p -> paradasEmOrdem.add(paradaDoPedido.get(p)));
        enviar(put("/api/v1/viagens/" + idViagem + "/roteiro"), m.operacional(), Map.of("paradas", paradasEmOrdem))
                .andExpect(status().isOk());

        prepararDocumentosFiscais(m, idViagem, p1, p2, p3);
        enviar(post("/api/v1/viagens/" + idViagem + "/iniciar"), m.operacional(), null)
                .andExpect(status().isOk());

        String resposta = enviar(get("/api/v1/motorista/minha-viagem"), r.tokenMotorista(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viagemId").value(idViagem))
                .andExpect(jsonPath("$.status").value("EM_ROTA"))
                .andExpect(jsonPath("$.entregas.length()").value(3))
                // Primeira entrega: campos existentes
                .andExpect(jsonPath("$.entregas[0].pedidoId").isString())
                .andExpect(jsonPath("$.entregas[0].numero").isString())
                .andExpect(jsonPath("$.entregas[0].status").value("EM_ROTA"))
                .andExpect(jsonPath("$.entregas[0].pendente").value(true))
                .andExpect(jsonPath("$.entregas[0].latitude").isNumber())
                .andExpect(jsonPath("$.entregas[0].longitude").isNumber())
                // Primeira entrega: novos campos
                .andExpect(jsonPath("$.entregas[0].destinatario").isString())
                .andExpect(jsonPath("$.entregas[0].endereco").isMap())
                .andExpect(jsonPath("$.entregas[0].endereco.logradouro").isString())
                .andExpect(jsonPath("$.entregas[0].endereco.numero").isString())
                .andExpect(jsonPath("$.entregas[0].endereco.bairro").isString())
                .andExpect(jsonPath("$.entregas[0].endereco.cidade").isString())
                .andExpect(jsonPath("$.entregas[0].endereco.uf").isString())
                .andExpect(jsonPath("$.entregas[0].endereco.cep").isString())
                .andExpect(jsonPath("$.entregas[0].janelaEntrega").isMap())
                .andExpect(jsonPath("$.entregas[0].janelaEntrega.inicio").isString())
                .andExpect(jsonPath("$.entregas[0].janelaEntrega.fim").isString())
                // Segunda entrega: novos campos
                .andExpect(jsonPath("$.entregas[1].destinatario").isString())
                .andExpect(jsonPath("$.entregas[1].endereco.logradouro").isString())
                .andExpect(jsonPath("$.entregas[1].janelaEntrega.inicio").isString())
                .andExpect(jsonPath("$.entregas[1].janelaEntrega.fim").isString())
                .andReturn().getResponse().getContentAsString();

        // Verificar que o complemento está presente (mesmo se vazio)
        JsonNode json = ler(resposta);
        for (JsonNode entrega : json.get("entregas")) {
            assertThat(entrega.get("endereco").has("complemento")).isTrue();
        }

        // Verificar que a janela tem datas válidas ISO-8601
        for (JsonNode entrega : json.get("entregas")) {
            String inicio = entrega.get("janelaEntrega").get("inicio").asString();
            String fim = entrega.get("janelaEntrega").get("fim").asString();
            assertThat(Instant.parse(inicio)).isBefore(Instant.parse(fim));
        }

        // As entregas respeitam o roteiro (p3, p1, p2), diferente da ordem de criação (p1, p2, p3)
        assertThat(json.get("entregas").get(0).get("pedidoId").asString()).isEqualTo(p3);
        assertThat(json.get("entregas").get(1).get("pedidoId").asString()).isEqualTo(p1);
        assertThat(json.get("entregas").get(2).get("pedidoId").asString()).isEqualTo(p2);
        for (JsonNode entrega : json.get("entregas")) {
            assertThat(entrega.get("destinatario").asString()).isNotBlank();
        }
    }

    @Test
    void motoristaSemViagemContinuaSemErro() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        // Motorista sem viagem retorna 404
        enviar(get("/api/v1/motorista/minha-viagem"), r.tokenMotorista(), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void respostaNaoContemDadosProibidosPorLgpd() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "300", "2", DESTINO_A);
        JsonNode viagem = criarViagem(m, r, p1);
        String idViagem = viagem.get("id").asString();
        prepararDocumentosFiscais(m, idViagem, p1);
        enviar(post("/api/v1/viagens/" + idViagem + "/iniciar"), m.operacional(), null)
                .andExpect(status().isOk());

        String resposta = enviar(get("/api/v1/motorista/minha-viagem"), r.tokenMotorista(), null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        Set<String> todasChaves = new HashSet<>();
        coletarChaves(ler(resposta), todasChaves);
        for (String proibido : CAMPOS_PROIBIDOS) {
            assertThat(todasChaves).as("O campo '%s' não deve aparecer na resposta de minha-viagem", proibido)
                    .doesNotContain(proibido);
        }
    }

    @Test
    void motoristaNaoObtemViagemDeOutro() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        Recursos outro = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        JsonNode viagem = criarViagem(m, r, p1);
        String idViagem = viagem.get("id").asString();
        prepararDocumentosFiscais(m, idViagem, p1);
        enviar(post("/api/v1/viagens/" + idViagem + "/iniciar"), m.operacional(), null)
                .andExpect(status().isOk());

        // O outro motorista não vê a viagem (404, não a viagem do primeiro)
        enviar(get("/api/v1/motorista/minha-viagem"), outro.tokenMotorista(), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void perfisSemOcorrenciaRegistrarRecebem403() throws Exception {
        Mundo m = mundo();
        // Gestão não tem OCORRENCIA_REGISTRAR
        enviar(get("/api/v1/motorista/minha-viagem"), m.gestao(), null)
                .andExpect(status().isForbidden());
        // Financeiro não tem OCORRENCIA_REGISTRAR
        enviar(get("/api/v1/motorista/minha-viagem"), m.financeiro(), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void postDeEntregaContinuaFuncionandoSemAlteracao() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        JsonNode viagem = criarViagem(m, r, p1);
        String idViagem = viagem.get("id").asString();
        prepararDocumentosFiscais(m, idViagem, p1);
        enviar(post("/api/v1/viagens/" + idViagem + "/iniciar"), m.operacional(), null)
                .andExpect(status().isOk());

        enviar(post("/api/v1/motoristas/" + r.idMotorista() + "/jornadas"), m.operacional(), Map.of(
                "tipoRegistro", "DIRECAO",
                "dataInicio", Instant.now().minus(2, ChronoUnit.HOURS).toString(),
                "horasDirigidas", 2,
                "viagemId", idViagem)).andExpect(status().isCreated());

        // Entrega via endpoint simplificado
        mvc.perform(multipart("/api/v1/motorista/minha-viagem/pedidos/" + p1 + "/entregar")
                .header("Authorization", "Bearer " + r.tokenMotorista()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ENTREGUE"));
    }

    /** Coleta recursivamente todas as chaves de um JSON. */
    private void coletarChaves(JsonNode node, Set<String> chaves) {
        if (node.isObject()) {
            var it = node.properties().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                chaves.add(entry.getKey());
                coletarChaves(entry.getValue(), chaves);
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                coletarChaves(item, chaves);
            }
        }
    }
}
