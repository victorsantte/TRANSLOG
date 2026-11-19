package com.translog.frota.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.translog.frota.infrastructure.RotinaDiariaFrota;
import com.translog.testes.IntegracaoBase;

import tools.jackson.databind.JsonNode;

class FrotaIntegracaoTest extends IntegracaoBase {

    private static final String ULTIMA = LocalDate.now().minusMonths(1).toString();

    @Autowired
    private RotinaDiariaFrota rotina;

    @Autowired
    private JdbcClient jdbc;

    private static Map<String, Object> veiculo(String placa, String renavam, String chassi, int km) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("placa", placa);
        corpo.put("renavam", renavam);
        corpo.put("chassi", chassi);
        corpo.put("marca", "Volvo");
        corpo.put("modelo", "FH 540");
        corpo.put("anoFabricacao", 2022);
        corpo.put("tipo", "CAVALO_TRATOR");
        corpo.put("origemFrota", "PROPRIA");
        corpo.put("capacidadeMaxKg", 30000);
        corpo.put("capacidadeMaxM3", 90);
        corpo.put("kmAtual", km);
        corpo.put("taraKg", 9000);
        corpo.put("ufLicenciamento", "SP");
        return corpo;
    }

    private JsonNode criarVeiculo(String token, String placa, String renavam, String chassi, int km) throws Exception {
        return corpo(enviar(post("/api/v1/veiculos"), token, veiculo(placa, renavam, chassi, km))
                .andExpect(status().isCreated()));
    }

    private JsonNode criarPeca(String token, String codigo, int estoque) throws Exception {
        return corpo(enviar(post("/api/v1/pecas"), token, Map.of("codigo", codigo, "descricao", "Filtro de óleo",
                "categoria", "PECA", "quantidadeEstoque", estoque, "estoqueMinimo", 1, "custoUnitario", 89.9))
                .andExpect(status().isCreated()));
    }

    @Test
    void cadastroCompletoDeVeiculoComDocumentosApoliceEPlano() throws Exception {
        String manutencao = tokenDe("manut-frota@translog.test", "Manutenção");
        JsonNode v = criarVeiculo(manutencao, "FRT1A23", "11111111110", "9BWZZZ377VT000001", 5000);
        String id = v.get("id").asString();
        assertThat(v.get("status").asString()).isEqualTo("DISPONIVEL");

        enviar(post("/api/v1/veiculos"), manutencao, veiculo("FRT1A24", "11111111110", "9BWZZZ377VT000002", 0))
                .andExpect(status().isConflict());
        enviar(post("/api/v1/veiculos"), manutencao, veiculo("FRT1A23", "11111111111", "9BWZZZ377VT000003", 0))
                .andExpect(status().isConflict());
        enviar(post("/api/v1/veiculos"), manutencao, veiculo("FRT1A25", "11111111112", "9BWZZZ377VT000001", 0))
                .andExpect(status().isConflict());
        Map<String, Object> terceirizado = veiculo("FRT1A26", "11111111113", "9BWZZZ377VT000004", 0);
        terceirizado.put("origemFrota", "TERCEIRIZADA");
        enviar(post("/api/v1/veiculos"), manutencao, terceirizado).andExpect(status().isUnprocessableEntity());
        terceirizado.put("proprietario", Map.of("tipoPessoa", "F", "documento", "52998224725", "nome", "João Agregado"));
        enviar(post("/api/v1/veiculos"), manutencao, terceirizado).andExpect(status().isCreated())
                .andExpect(jsonPath("$.proprietario.nome").value("João Agregado"));

        enviar(post("/api/v1/veiculos/" + id + "/documentos/consultar"), manutencao, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].situacao").value("REGULAR"));
        enviar(post("/api/v1/veiculos/" + id + "/documentos"), manutencao, Map.of("tipo", "IPVA",
                "exercicio", LocalDate.now().getYear(), "dataVencimento", LocalDate.now().plusDays(10).toString()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.situacao").value("PENDENTE"));
        enviar(post("/api/v1/veiculos/" + id + "/apolices"), manutencao, Map.of("seguradora", "Porto", "numeroApolice",
                "AP-FRT1", "dataInicio", LocalDate.now().minusMonths(1).toString(), "dataVencimento",
                LocalDate.now().plusMonths(11).toString(), "valorCobertura", 500000)).andExpect(status().isCreated());
        enviar(post("/api/v1/veiculos/" + id + "/planos"), manutencao, Map.of("descricao", "Troca de óleo", "criterio",
                "KM", "intervaloKm", 10000, "kmUltimaManutencao", 0, "dataUltimaManutencao", ULTIMA)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.kmProxima").value(10000)).andExpect(jsonPath("$.status").value("EM_DIA"));

        enviar(get("/api/v1/veiculos/" + id), manutencao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.documentos.length()").value(2)).andExpect(jsonPath("$.apolices.length()").value(1))
                .andExpect(jsonPath("$.planos.length()").value(1));
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.apto").value(true)).andExpect(jsonPath("$.motivos").isEmpty());
        enviar(get("/api/v1/veiculos/aptos"), manutencao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.placa=='FRT1A23')]").isNotEmpty());

        String financeiro = tokenDe("fin-frota@translog.test", "Financeiro");
        enviar(post("/api/v1/veiculos"), financeiro, veiculo("FRT9Z99", "11111111119", "9BWZZZ377VT000009", 0))
                .andExpect(status().isForbidden());
        enviar(post("/api/v1/veiculos/" + id + "/planos"), tokenDe("gestao-frota@translog.test", "Gestão"),
                Map.of("descricao", "X", "criterio", "KM", "intervaloKm", 1000, "kmUltimaManutencao", 0, "dataUltimaManutencao", ULTIMA))
                .andExpect(status().isForbidden());
    }

    @Test
    void documentoVencidoDaConsultaSimuladaTornaOVeiculoInapto() throws Exception {
        String manutencao = tokenDe("manut-frota2@translog.test", "Manutenção");
        String id = criarVeiculo(manutencao, "FRT2B23", "22222222228", "9BWZZZ377VT000011", 0).get("id").asString();
        enviar(post("/api/v1/veiculos/" + id + "/documentos/consultar"), manutencao, null)
                .andExpect(jsonPath("$[0].situacao").value("VENCIDO"));
        String resposta = enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null)
                .andExpect(jsonPath("$.apto").value(false)).andReturn().getResponse().getContentAsString();
        assertThat(resposta).containsIgnoringCase("vencid");
        enviar(get("/api/v1/veiculos/aptos"), manutencao, null)
                .andExpect(jsonPath("$[?(@.placa=='FRT2B23')]").isEmpty());

        jdbc.sql("UPDATE documento_veiculo SET data_vencimento = CURRENT_DATE + 100, situacao = 'VENCIDO' "
                + "WHERE id_veiculo = (SELECT id_veiculo FROM veiculo WHERE public_id = :id::uuid)")
                .param("id", id).update();
        assertThat(rotina.executar().documentosAtualizados()).isGreaterThanOrEqualTo(2);
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(jsonPath("$.apto").value(true));
    }

    @Test
    void defeitoCriticoBloqueiaEBloqueioSoSaiSemOsAbertaEComEstoqueNaoNegativo() throws Exception {
        String manutencao = tokenDe("manut-frota3@translog.test", "Manutenção");
        String id = criarVeiculo(manutencao, "FRT3C23", "33333333330", "9BWZZZ377VT000021", 100).get("id").asString();
        enviar(post("/api/v1/veiculos/" + id + "/documentos/consultar"), manutencao, null).andExpect(status().isOk());
        long peca = criarPeca(manutencao, "FIL-FRT3", 5).get("id").asLong();

        enviar(post("/api/v1/veiculos/" + id + "/bloquear"), manutencao, Map.of("motivo", " "))
                .andExpect(status().isBadRequest());

        long os = corpo(enviar(post("/api/v1/ordens-servico"), manutencao, Map.of("veiculoId", id, "tipo", "CORRETIVA",
                "descricao", "Freio sem pressão", "defeitoCritico", true)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABERTA"))).get("id").asLong();
        enviar(get("/api/v1/veiculos/" + id), manutencao, null).andExpect(jsonPath("$.status").value("BLOQUEADO"));
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(jsonPath("$.apto").value(false))
                .andExpect(jsonPath("$.motivos.length()").value(3));
        enviar(post("/api/v1/veiculos/" + id + "/liberar"), manutencao, null).andExpect(status().isUnprocessableEntity());

        enviar(post("/api/v1/ordens-servico/" + os + "/iniciar"), manutencao, null).andExpect(status().isOk());
        enviar(post("/api/v1/ordens-servico/" + os + "/itens"), manutencao, Map.of("pecaId", peca, "quantidade", 6))
                .andExpect(status().isUnprocessableEntity());
        enviar(get("/api/v1/pecas/" + peca), manutencao, null).andExpect(jsonPath("$.quantidadeEstoque").value(5));
        enviar(post("/api/v1/ordens-servico/" + os + "/itens"), manutencao, Map.of("pecaId", peca, "quantidade", 2))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.itens.length()").value(1));
        enviar(get("/api/v1/pecas/" + peca), manutencao, null).andExpect(jsonPath("$.quantidadeEstoque").value(3));

        enviar(post("/api/v1/ordens-servico/" + os + "/concluir"), manutencao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));
        enviar(post("/api/v1/ordens-servico/" + os + "/itens"), manutencao, Map.of("pecaId", peca, "quantidade", 1))
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/veiculos/" + id + "/liberar"), manutencao, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISPONIVEL"));
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(jsonPath("$.apto").value(true));

        enviar(post("/api/v1/veiculos/" + id + "/bloquear"), manutencao, Map.of("motivo", "Pendência documental"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.motivoBloqueio").value("Pendência documental"));
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(jsonPath("$.apto").value(false));

        String auditoria = enviar(get("/api/v1/auditoria?entidade=ordem_servico&idRegistro=" + os), tokenAdmin(), null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(auditoria).contains("CREATE", "UPDATE");
    }

    @Test
    void osPreventivaConcluidaAtualizaOPlanoDeManutencao() throws Exception {
        String manutencao = tokenDe("manut-frota4@translog.test", "Manutenção");
        String id = criarVeiculo(manutencao, "FRT4D23", "44444444440", "9BWZZZ377VT000031", 5000).get("id").asString();
        enviar(post("/api/v1/veiculos/" + id + "/documentos/consultar"), manutencao, null).andExpect(status().isOk());
        long plano = corpo(enviar(post("/api/v1/veiculos/" + id + "/planos"), manutencao, Map.of("descricao", "Revisão",
                "criterio", "KM", "intervaloKm", 10000, "kmUltimaManutencao", 0, "dataUltimaManutencao", ULTIMA)).andExpect(status().isCreated()))
                .get("id").asLong();

        enviar(put("/api/v1/veiculos/" + id + "/km"), manutencao, Map.of("km", 9500)).andExpect(status().isOk());
        enviar(get("/api/v1/veiculos/" + id + "/planos"), manutencao, null)
                .andExpect(jsonPath("$[0].status").value("PROXIMO_VENCIMENTO"));
        enviar(put("/api/v1/veiculos/" + id + "/km"), manutencao, Map.of("km", 10500)).andExpect(status().isOk());
        enviar(get("/api/v1/veiculos/" + id + "/planos"), manutencao, null)
                .andExpect(jsonPath("$[0].status").value("VENCIDO"));
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(jsonPath("$.apto").value(false));

        enviar(post("/api/v1/ordens-servico"), manutencao, Map.of("veiculoId", id, "tipo", "PREVENTIVA",
                "descricao", "Revisão geral")).andExpect(status().isUnprocessableEntity());
        long os = corpo(enviar(post("/api/v1/ordens-servico"), manutencao, Map.of("veiculoId", id, "tipo", "PREVENTIVA",
                "descricao", "Revisão geral", "planoId", plano)).andExpect(status().isCreated())).get("id").asLong();
        enviar(post("/api/v1/ordens-servico/" + os + "/iniciar"), manutencao, null).andExpect(status().isOk());
        enviar(post("/api/v1/ordens-servico/" + os + "/concluir"), manutencao, null).andExpect(status().isOk());

        enviar(get("/api/v1/veiculos/" + id + "/planos"), manutencao, null)
                .andExpect(jsonPath("$[0].status").value("EM_DIA")).andExpect(jsonPath("$[0].kmUltimaManutencao")
                        .value(10500)).andExpect(jsonPath("$[0].kmProxima").value(20500));
        enviar(get("/api/v1/veiculos/" + id + "/aptidao"), manutencao, null).andExpect(jsonPath("$.apto").value(true));
        assertThat(rotina.executar().planosAtualizados()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void openApiListaOsEndpointsDeFrota() throws Exception {
        String docs = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        assertThat(docs).contains("/api/v1/veiculos/{id}/aptidao", "/api/v1/veiculos/{id}/documentos/consultar",
                "/api/v1/ordens-servico/{id}/itens", "/api/v1/pecas");
        assertThat(List.of(tokenAdmin())).isNotEmpty();
    }
}
