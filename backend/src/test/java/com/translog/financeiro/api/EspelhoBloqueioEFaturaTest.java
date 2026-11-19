package com.translog.financeiro.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.translog.testes.CenarioDeViagem;
import com.translog.testes.ChavesFiscais;

import tools.jackson.databind.JsonNode;

/**
 * RF-22: pendência bloqueante impede o espelho e lista cada item; sem bloqueio gera a versão e o PDF.
 * RF-23: o documento fiscal aponta para pedido, viagem e fatura ({@code id_faturamento}).
 */
class EspelhoBloqueioEFaturaTest extends CenarioDeViagem {

    @Test
    void pendenciaBloqueanteNaoGeraEspelhoESemBloqueioGeraVersaoEPdf() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        String viagem = criarViagem(m, r, pedido).get("id").asString();

        enviar(post("/api/v1/viagens/" + viagem + "/espelho-fiscal"), m.financeiro(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("CIOT não registrado")))
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Vale-pedágio não registrado")));
        assertThat(contarEspelhos(viagem)).isZero();

        enviar(post("/api/v1/viagens/" + viagem + "/ciot"), m.financeiro(),
                Map.of("numero", "CIOT-ESP-BLOQ", "valor", 500)).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagem + "/vales-pedagio"), m.financeiro(),
                Map.of("numero", "VP-ESP-BLOQ", "valor", 50)).andExpect(status().isCreated());

        JsonNode espelho = corpo(enviar(post("/api/v1/viagens/" + viagem + "/espelho-fiscal"), m.financeiro(), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versao").value(1)));

        byte[] pdf = mvc.perform(get("/api/v1/espelhos-fiscais/" + espelho.get("id").asString() + "/pdf")
                .header("Authorization", "Bearer " + m.financeiro()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String texto = new String(pdf, StandardCharsets.ISO_8859_1);
        assertThat(texto).startsWith("%PDF");
        assertThat(texto).contains("versao: 1");
        assertThat(texto).contains("checklist: nenhuma");

        Long idArquivo = jdbc.sql("""
                SELECT e.id_arquivo_pdf FROM espelho_fiscal e
                JOIN viagem v ON v.id_viagem = e.id_viagem
                WHERE v.public_id = :id::uuid AND e.versao = 1
                """).param("id", viagem).query(Long.class).single();
        assertThat(idArquivo).isNotNull();
        Long tamanho = jdbc.sql("SELECT tamanho_bytes FROM arquivo WHERE id_arquivo = :id")
                .param("id", idArquivo).query(Long.class).single();
        assertThat(tamanho).isPositive();
    }

    @Test
    void documentoFiscalVinculaPedidoViagemEFatura() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        String viagem = criarViagem(m, r, pedido).get("id").asString();
        prepararDocumentosFiscais(m, viagem, pedido);

        assertThat(faturamentoDoCte(viagem)).isNull();

        enviar(post("/api/v1/viagens/" + viagem + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + pedido + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Entrega ok")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagem + "/finalizar"), m.operacional(), null).andExpect(status().isOk());

        Long idFatura = jdbc.sql("""
                SELECT f.id_faturamento FROM faturamento f
                JOIN viagem v ON v.id_viagem = f.id_viagem
                WHERE v.public_id = :id::uuid
                """).param("id", viagem).query(Long.class).single();
        Long idPedido = jdbc.sql("SELECT id_pedido FROM pedido_transporte WHERE public_id = :id::uuid")
                .param("id", pedido).query(Long.class).single();
        Long idViagem = jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid")
                .param("id", viagem).query(Long.class).single();

        Vinculo cte = vinculo(viagem, "CTE");
        assertThat(cte.idPedido()).isEqualTo(idPedido);
        assertThat(cte.idViagem()).isEqualTo(idViagem);
        assertThat(cte.idFaturamento()).isEqualTo(idFatura);

        Vinculo mdfe = vinculo(viagem, "MDFE");
        assertThat(mdfe.idPedido()).isNull();
        assertThat(mdfe.idViagem()).isEqualTo(idViagem);
        assertThat(mdfe.idFaturamento()).isEqualTo(idFatura);

        registrarCte(m, viagem, pedido, ChavesFiscais.proxima("57"));
        Vinculo tardio = jdbc.sql("""
                SELECT d.id_pedido, d.id_viagem, d.id_faturamento
                FROM documento_fiscal d
                JOIN viagem v ON v.id_viagem = d.id_viagem
                WHERE v.public_id = :id::uuid AND d.tipo = 'CTE'
                ORDER BY d.id_documento_fiscal DESC
                LIMIT 1
                """).param("id", viagem).query(Vinculo.class).single();
        assertThat(tardio.idPedido()).isEqualTo(idPedido);
        assertThat(tardio.idViagem()).isEqualTo(idViagem);
        assertThat(tardio.idFaturamento()).isEqualTo(idFatura);
    }

    private long contarEspelhos(String viagemPublicId) {
        return jdbc.sql("""
                SELECT count(*) FROM espelho_fiscal e
                JOIN viagem v ON v.id_viagem = e.id_viagem
                WHERE v.public_id = :id::uuid
                """).param("id", viagemPublicId).query(Long.class).single();
    }

    private Long faturamentoDoCte(String viagemPublicId) {
        return jdbc.sql("""
                SELECT d.id_faturamento FROM documento_fiscal d
                JOIN viagem v ON v.id_viagem = d.id_viagem
                WHERE v.public_id = :id::uuid AND d.tipo = 'CTE'
                """).param("id", viagemPublicId).query(Long.class).optional().orElse(null);
    }

    private Vinculo vinculo(String viagemPublicId, String tipo) {
        return jdbc.sql("""
                SELECT d.id_pedido, d.id_viagem, d.id_faturamento
                FROM documento_fiscal d
                JOIN viagem v ON v.id_viagem = d.id_viagem
                WHERE v.public_id = :id::uuid AND d.tipo = :tipo
                """).param("id", viagemPublicId).param("tipo", tipo).query(Vinculo.class).single();
    }

    private void registrarCte(Mundo m, String viagemId, String pedidoId, String chave) throws Exception {
        byte[] dados = json.writeValueAsBytes(Map.of("tipo", "CTE", "serie", "1", "numero", 9,
                "chaveAcesso", chave, "protocolo", "PROTCTE", "dataEmissao", Instant.now().toString(),
                "valorTotal", 800, "pedidoId", pedidoId));
        mvc.perform(multipart("/api/v1/viagens/" + viagemId + "/documentos-fiscais")
                .file(new MockMultipartFile("dados", "dados.json", APPLICATION_JSON.toString(), dados))
                .file(new MockMultipartFile("xml", "cte.xml", "application/xml", "<cte/>".getBytes()))
                .header("Authorization", "Bearer " + m.financeiro()))
                .andExpect(status().isCreated());
    }

    public record Vinculo(Long idPedido, Long idViagem, Long idFaturamento) {
    }
}
