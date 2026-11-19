package com.translog.comercial.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.translog.testes.IntegracaoBase;

import tools.jackson.databind.JsonNode;

class ComercialIntegracaoTest extends IntegracaoBase {

    private static Map<String, Object> regra(String tipo, Object valorBase) {
        return Map.of("tipoCalculo", tipo, "ufOrigem", "SP", "ufDestino", "RJ", "pesoMinKg", 0, "pesoMaxKg", 30000,
                "valorBase", valorBase, "valorPorKm", 2, "valorPorKg", 0.1, "percentualAdValorem", 0.5);
    }

    private static Map<String, Object> tabela(boolean ativa) {
        return Map.of("nome", "Tabela 2026", "vigenciaInicio", LocalDate.now().minusDays(10).toString(), "ativa", ativa,
                "regras", List.of(regra("FIXO", 1000)));
    }

    private static Map<String, Object> pedido(String cnpj, String numero, boolean tabelaAtiva) {
        return Map.of(
                "cliente", Map.of("razaoSocial", "Embarcadora " + cnpj, "nomeFantasia", "Embarca", "cnpj", cnpj,
                        "email", "contato@embarca.test", "telefone", "11988887777"),
                "contatos", List.of(Map.of("nome", "Ana", "cargo", "Logística", "email", "ana@embarca.test",
                        "telefone", "11977776666", "principal", true)),
                "contrato", Map.of("numeroContrato", numero, "dataInicio", LocalDate.now().minusDays(10).toString(),
                        "prazoSlaHoras", 48, "percentualAlertaSla", 20, "percentualMultaAtraso", 2),
                "tabelaFrete", tabela(tabelaAtiva));
    }

    @Test
    void cadastroCompletoDeClienteComContratoTabelaECalculoDeFrete() throws Exception {
        String financeiro = tokenDe("fin-comercial@translog.test", "Financeiro");

        JsonNode criado = corpo(enviar(post("/api/v1/clientes"), financeiro, pedido("11222333000181", "CT-001", true))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.contratos[0].prazoSlaHoras").value(48))
                .andExpect(jsonPath("$.contratos[0].tabelasFrete[0].regras[0].tipoCalculo").value("FIXO"))
                .andExpect(jsonPath("$.contatos[0].principal").value(true)));
        long id = criado.get("id").asLong();

        enviar(get("/api/v1/clientes/" + id), financeiro, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.cnpj").value("11222333000181"));
        enviar(get("/api/v1/clientes"), financeiro, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        enviar(post("/api/v1/clientes/" + id + "/frete/calcular"), financeiro,
                Map.of("ufOrigem", "SP", "ufDestino", "RJ", "pesoKg", 1000, "distanciaKm", 430, "valorMercadoria",
                        100000)).andExpect(status().isOk()).andExpect(jsonPath("$.tipoCalculo").value("FIXO"))
                .andExpect(jsonPath("$.valorFrete").value(1000.00)).andExpect(jsonPath("$.adValorem").value(500.00))
                .andExpect(jsonPath("$.total").value(1500.00));
        enviar(post("/api/v1/clientes/" + id + "/frete/calcular"), financeiro,
                Map.of("ufOrigem", "SP", "ufDestino", "BA", "pesoKg", 1000, "distanciaKm", 430))
                .andExpect(status().isUnprocessableEntity());

        JsonNode contrato = criado.get("contratos").get(0);
        long idContrato = contrato.get("id").asLong();
        long idTabela = contrato.get("tabelasFrete").get(0).get("id").asLong();
        String base = "/api/v1/clientes/" + id + "/contratos/" + idContrato + "/tabelas-frete";
        enviar(post(base), financeiro, Map.of("nome", "Tabela por km", "vigenciaInicio",
                LocalDate.now().minusDays(1).toString(), "regras", List.of(regra("POR_KM", 0))))
                .andExpect(status().isCreated());
        enviar(delete(base + "/" + idTabela), financeiro, null).andExpect(status().isNoContent());
        JsonNode restante = corpo(enviar(get("/api/v1/clientes/" + id), financeiro, null));
        assertThat(restante.get("contratos").get(0).get("tabelasFrete")).hasSize(1);
        long ultima = restante.get("contratos").get(0).get("tabelasFrete").get(0).get("id").asLong();
        enviar(delete(base + "/" + ultima), financeiro, null).andExpect(status().isUnprocessableEntity());

        enviar(put("/api/v1/clientes/" + id), financeiro, Map.of("razaoSocial", "Embarcadora Nova",
                "nomeFantasia", "Embarca", "cnpj", "11222333000181", "email", "contato@embarca.test", "telefone",
                "11988887777")).andExpect(status().isOk()).andExpect(jsonPath("$.razaoSocial").value("Embarcadora Nova"));

        String auditoria = enviar(get("/api/v1/auditoria?entidade=cliente_embarcador&idRegistro=" + id),
                tokenAdmin(), null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].operacao").exists())
                .andReturn().getResponse().getContentAsString();
        assertThat(auditoria).contains("CREATE", "UPDATE");
    }

    @Test
    void clienteSemTabelaDeFreteValidaNaoESalvoEPermissoesSeguemOPerfil() throws Exception {
        String financeiro = tokenDe("fin-comercial2@translog.test", "Financeiro");
        String gestao = tokenDe("gestao-comercial@translog.test", "Gestão");

        enviar(post("/api/v1/clientes"), financeiro, pedido("22333444000172", "CT-002", false))
                .andExpect(status().isUnprocessableEntity());
        enviar(get("/api/v1/clientes?size=100"), financeiro, null)
                .andExpect(jsonPath("$.content[?(@.cnpj=='22333444000172')]").isEmpty());

        enviar(post("/api/v1/clientes"), gestao, pedido("33444555000163", "CT-003", true))
                .andExpect(status().isForbidden());

        long id = corpo(enviar(post("/api/v1/clientes"), financeiro, pedido("44555666000154", "CT-004", true))
                .andExpect(status().isCreated())).get("id").asLong();
        enviar(put("/api/v1/clientes/" + id + "/contatos"), gestao, Map.of("contatos", List.of(Map.of("nome", "Bia",
                "cargo", "Compras", "email", "bia@embarca.test", "telefone", "11955554444", "principal", true))))
                .andExpect(status().isOk());
        enviar(post("/api/v1/clientes/" + id + "/contratos"), gestao, Map.of("contrato",
                Map.of("numeroContrato", "CT-004B", "dataInicio", LocalDate.now().toString(), "prazoSlaHoras", 24,
                        "percentualMultaAtraso", 1))).andExpect(status().isForbidden());
        enviar(post("/api/v1/clientes"), financeiro, pedido("44555666000154", "CT-005", true))
                .andExpect(status().isConflict());
        enviar(post("/api/v1/clientes"), financeiro, pedido("55666777000145", "CT-004", true))
                .andExpect(status().isConflict());
    }

    @Test
    void openApiListaOsEndpointsComerciais() throws Exception {
        String docs = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        assertThat(docs).contains("/api/v1/clientes", "/api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete",
                "/api/v1/clientes/{id}/frete/calcular");
    }
}
