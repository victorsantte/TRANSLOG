package com.translog.financeiro.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.translog.financeiro.infrastructure.RotinaLancamentos;
import com.translog.testes.CenarioDeViagem;
import com.translog.viagens.application.ViagemConcluida;

import tools.jackson.databind.JsonNode;

class FinanceiroIntegracaoTest extends CenarioDeViagem {

    /** FIXO: base 1000 + ad valorem 0,5% de 100 = 1000,50. Multa de 2% só com atraso = 20,01. Total 980,49. */
    private static final String FRETE = "1000.50";
    private static final String SEM_MULTA = "0.00";
    private static final String MULTA = "20.01";
    private static final String TOTAL_COM_MULTA = "980.49";
    /** Chave de CT-e (modelo 57 nas posições 21-22) com DV módulo 11 calculado à mão: resto 0, dígito 0. */
    private static final String CHAVE_CTE_VALIDA = "35251112345678000195570010000000011123456780";
    private static final String CHAVE_CTE_INVALIDA = "35251112345678000195570010000000011123456781";

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RotinaLancamentos rotina;

    @Autowired
    private ApplicationEventPublisher eventos;

    private long contarFaturamentos(String viagemPublicId) {
        return jdbc.sql("""
                SELECT count(*) FROM faturamento f JOIN viagem v ON v.id_viagem = f.id_viagem
                WHERE v.public_id = :id::uuid
                """).param("id", viagemPublicId).query(Long.class).single();
    }

    private long contarReceber(String viagemPublicId) {
        return jdbc.sql("""
                SELECT count(*) FROM lancamento_financeiro l
                JOIN faturamento f ON f.id_faturamento = l.id_faturamento
                JOIN viagem v ON v.id_viagem = f.id_viagem
                WHERE v.public_id = :id::uuid AND l.tipo = 'RECEBER'
                """).param("id", viagemPublicId).query(Long.class).single();
    }

    @Test
    void anexosDaViagemRespeitamPerfilEVinculo() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, pedido).get("id").asString();
        String url = "/api/v1/viagens/" + id + "/anexos-fiscais";
        String auth = "Bearer " + m.financeiro();
        byte[] pdf = "%PDF-1.7\n%%EOF".getBytes();
        var envio = mvc.perform(multipart(url)
                .file(new MockMultipartFile("pdf", "frete.pdf", "application/pdf", pdf))
                .header("Authorization", auth)).andExpect(status().isOk()).andReturn();
        String arquivo = json.readTree(envio.getResponse().getContentAsByteArray()).get("id").asString();
        mvc.perform(get(url).header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("frete.pdf"));
        var resposta = mvc.perform(get(url + "/" + arquivo).header("Authorization", auth))
                .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(resposta.getContentAsByteArray()).isEqualTo(pdf);
        mvc.perform(get(url.replace(id, java.util.UUID.randomUUID().toString()) + "/" + arquivo)
                .header("Authorization", auth)).andExpect(status().isNotFound());
        mvc.perform(get(url).header("Authorization", "Bearer " + m.operacional()))
                .andExpect(status().isForbidden());
        mvc.perform(multipart(url).file(new MockMultipartFile("pdf", "invalido.pdf",
                "application/pdf", "texto".getBytes())).header("Authorization", auth))
                .andExpect(status().is4xxClientError());
        prepararDocumentosFiscais(m, id, pedido);
        mvc.perform(get(url).header("Authorization", auth)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipo == 'XML')]").isNotEmpty());
    }

    @Test
    void viagemConcluidaGeraFaturamentoELancamentoAReceber() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        JsonNode viagem = criarViagem(m, r, p1);
        String id = viagem.get("id").asString();
        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Entrega ok")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());

        assertThat(contarFaturamentos(id)).isEqualTo(1);
        assertThat(contarReceber(id)).isEqualTo(1);
        JsonNode fat = faturamentosDa(id, m);
        assertThat(fat.get("page").get("totalElements").asInt()).isEqualTo(1);
        assertValores(fat, FRETE, SEM_MULTA, FRETE);
        assertThat(valorDoReceber(id)).isEqualByComparingTo(FRETE);
        enviar(get("/api/v1/lancamentos?tipo=RECEBER"), m.financeiro(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        enviar(get("/api/v1/lancamentos"), m.gestao(), null).andExpect(status().isForbidden());
    }

    @Test
    void faturamentoIdempotenteERollbackSeContratoSome() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Entrega")).andExpect(status().isCreated());

        jdbc.sql("UPDATE contrato_cliente SET data_fim = :f WHERE id_cliente = :c")
                .param("f", LocalDate.now().minusDays(1)).param("c", m.idCliente()).update();

        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.sql("SELECT status FROM viagem WHERE public_id = :id::uuid").param("id", id)
                .query(String.class).single()).isEqualTo("EM_ROTA");

        jdbc.sql("UPDATE contrato_cliente SET data_fim = :f WHERE id_cliente = :c")
                .param("f", LocalDate.now().plusYears(1)).param("c", m.idCliente()).update();
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());
        assertThat(contarFaturamentos(id)).isEqualTo(1);
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());
        assertThat(contarFaturamentos(id)).isEqualTo(1);
    }

    @Test
    void avariadoNaoGeraCobrancaEMultaAtraso() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        jdbc.sql("UPDATE sla_acompanhamento SET prazo_limite = now() - interval '1 day' WHERE id_pedido = "
                + "(SELECT id_pedido FROM pedido_transporte WHERE public_id = :p::uuid)").param("p", p1).update();
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "AVARIA", "descricao", "Avaria na entrega")).andExpect(status().isCreated());
        long idAvaria = jdbc.sql("""
                SELECT id_avaria FROM avaria a JOIN lote_carga l ON l.id_lote = a.id_lote
                JOIN pedido_transporte p ON p.id_pedido = l.id_pedido WHERE p.public_id = :p::uuid
                ORDER BY a.id_avaria DESC LIMIT 1
                """).param("p", p1).query(Long.class).single();
        enviar(post("/api/v1/avarias/" + idAvaria + "/justificar"), m.operacional(),
                Map.of("justificativa", "Seguro")).andExpect(status().isOk());
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());
        assertThat(contarFaturamentos(id)).isZero();

        String p2 = pedido(m, "SECA", "200", "2", DESTINO_B);
        String id2 = criarViagem(m, r, p2).get("id").asString();
        prepararDocumentosFiscais(m, id2, p2);
        enviar(post("/api/v1/viagens/" + id2 + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        jdbc.sql("UPDATE sla_acompanhamento SET prazo_limite = now() - interval '1 day' WHERE id_pedido = "
                + "(SELECT id_pedido FROM pedido_transporte WHERE public_id = :p::uuid)").param("p", p2).update();
        enviar(post("/api/v1/pedidos/" + p2 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Atrasada")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id2 + "/finalizar"), m.operacional(), null).andExpect(status().isOk());
        JsonNode fat = corpo(enviar(get("/api/v1/faturamentos?idViagem="
                        + jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid").param("id", id2)
                                .query(Long.class).single()),
                m.financeiro(), null));
        assertThat(fat.get("page").get("totalElements").asInt()).isEqualTo(1);
        assertValores(fat, FRETE, MULTA, TOTAL_COM_MULTA);
        assertThat(valorDoReceber(id2)).isEqualByComparingTo(TOTAL_COM_MULTA);
    }

    @Test
    void rotinaMarcaLancamentoAtrasadoECancelamentoAuditaFaturamento() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Ok")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());
        long idLanc = jdbc.sql("""
                SELECT l.id_lancamento FROM lancamento_financeiro l
                JOIN faturamento f ON f.id_faturamento = l.id_faturamento
                JOIN viagem v ON v.id_viagem = f.id_viagem WHERE v.public_id = :id::uuid
                """).param("id", id).query(Long.class).single();
        jdbc.sql("""
                UPDATE lancamento_financeiro SET data_vencimento = :d, status = 'PENDENTE', data_liquidacao = NULL
                WHERE id_lancamento = :id
                """).param("d", LocalDate.now().minusDays(2)).param("id", idLanc).update();
        rotina.executar();
        enviar(get("/api/v1/lancamentos?status=ATRASADO"), m.financeiro(), null)
                .andExpect(jsonPath("$.content[0].status").value("ATRASADO"));

        JsonNode fat = corpo(enviar(get("/api/v1/faturamentos?idViagem="
                        + jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid").param("id", id)
                                .query(Long.class).single()),
                m.financeiro(), null));
        String fatId = fat.get("content").get(0).get("id").asString();
        enviar(post("/api/v1/faturamentos/" + fatId + "/cancelar"), m.financeiro(), null).andExpect(status().isOk());
        assertThat(jdbc.sql("SELECT count(*) FROM log_auditoria WHERE entidade = 'faturamento' AND operacao = 'UPDATE'")
                .query(Long.class).single()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void openapiExpoeEndpointsFinanceiros() throws Exception {
        String docs = enviar(get("/v3/api-docs"), tokenAdmin(), null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(docs).contains("/api/v1/faturamentos", "/api/v1/lancamentos", "/api/v1/viagens/{viagemId}/espelho-fiscal");
    }

    @Test
    void reprocessarViagemConcluidaNaoDuplicaFaturamento() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Ok")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());
        assertThat(contarFaturamentos(id)).isEqualTo(1);

        long idViagem = idViagem(id);
        long idVeiculo = jdbc.sql("SELECT id_veiculo FROM viagem WHERE id_viagem = :id").param("id", idViagem)
                .query(Long.class).single();
        long idMotorista = jdbc.sql("SELECT id_motorista FROM viagem WHERE id_viagem = :id").param("id", idViagem)
                .query(Long.class).single();
        long idPedido = jdbc.sql("SELECT id_pedido FROM pedido_transporte WHERE public_id = :p::uuid").param("p", p1)
                .query(Long.class).single();
        eventos.publishEvent(new ViagemConcluida(idViagem, idVeiculo, idMotorista, Set.of(idPedido), Instant.now()));

        assertThat(contarFaturamentos(id)).isEqualTo(1);
        assertThat(contarReceber(id)).isEqualTo(1);
        assertValores(faturamentosDa(id, m), FRETE, SEM_MULTA, FRETE);
    }

    @Test
    void chaveRealValidaInvalidaEDuplicada() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        registrarChave(m, id, CHAVE_CTE_VALIDA, p1, 1).andExpect(status().isCreated());
        registrarChave(m, id, CHAVE_CTE_VALIDA, p1, 2).andExpect(status().isConflict());
        registrarChave(m, id, CHAVE_CTE_INVALIDA, p1, 3).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void mdfeEncerraNaConclusaoEAuditoriaRegistraCriacao() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        prepararDocumentosFiscais(m, id, p1);
        long idViagem = idViagem(id);
        long docs = jdbc.sql("""
                SELECT count(*) FROM log_auditoria WHERE entidade = 'documento_fiscal' AND operacao = 'CREATE'
                AND id_registro IN (SELECT id_documento_fiscal FROM documento_fiscal WHERE id_viagem = :v)
                """).param("v", idViagem).query(Long.class).single();
        assertThat(docs).isEqualTo(2);

        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Ok")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());

        assertThat(jdbc.sql("SELECT status FROM documento_fiscal WHERE id_viagem = :v AND tipo = 'MDFE'")
                .param("v", idViagem).query(String.class).single()).isEqualTo("ENCERRADO");
        long idFat = jdbc.sql("SELECT id_faturamento FROM faturamento WHERE id_viagem = :v").param("v", idViagem)
                .query(Long.class).single();
        assertThat(auditorias("faturamento", "CREATE", idFat)).isEqualTo(1);

        String fatId = faturamentosDa(id, m).get("content").get(0).get("id").asString();
        enviar(post("/api/v1/faturamentos/" + fatId + "/cancelar"), m.financeiro(), null).andExpect(status().isOk());
        assertThat(auditorias("faturamento", "UPDATE", idFat)).isEqualTo(1);
    }

    @Test
    void segundoCiotDaMesmaViagemERecusado() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        enviar(post("/api/v1/viagens/" + id + "/ciot"), m.financeiro(), Map.of("numero", "CIOT-UNICO-1", "valor", 10))
                .andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/ciot"), m.financeiro(), Map.of("numero", "CIOT-UNICO-2", "valor", 20))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void lancamentoFiltraPorPeriodoEPagarNasceDoCusto() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        JsonNode custo = corpo(enviar(post("/api/v1/viagens/" + id + "/custos"), m.financeiro(),
                Map.of("tipo", "PEDAGIO", "descricao", "Pedágio", "valorEstimado", new BigDecimal("80.00")))
                .andExpect(status().isCreated()));
        assertThat(custo.get("valorEstimado").decimalValue()).isEqualByComparingTo("80.00");
        enviar(put("/api/v1/viagens/" + id + "/custos/" + custo.get("id").asLong() + "/realizado"), m.financeiro(),
                Map.of("valorRealizado", new BigDecimal("75.00"), "dataVencimento", "2026-12-15"))
                .andExpect(status().isOk());
        JsonNode pagar = corpo(enviar(get("/api/v1/lancamentos?tipo=PAGAR&vencimentoDe=2026-12-15&vencimentoAte=2026-12-15"),
                m.financeiro(), null).andExpect(status().isOk()));
        assertThat(pagar.get("content")).anySatisfy(item -> {
            assertThat(item.get("custoId").asLong()).isEqualTo(custo.get("id").asLong());
            assertThat(item.get("valor").decimalValue()).isEqualByComparingTo("75.00");
            assertThat(item.get("tipo").asString()).isEqualTo("PAGAR");
        });
        JsonNode fora = corpo(enviar(get("/api/v1/lancamentos?tipo=PAGAR&vencimentoDe=2020-01-01&vencimentoAte=2020-01-02"),
                m.financeiro(), null).andExpect(status().isOk()));
        assertThat(fora.get("content")).noneMatch(item -> item.get("custoId").asLong() == custo.get("id").asLong());

        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + p1 + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ENTREGUE", "descricao", "Ok")).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null).andExpect(status().isOk());
        long idReceber = jdbc.sql("""
                SELECT l.id_lancamento FROM lancamento_financeiro l
                JOIN faturamento f ON f.id_faturamento = l.id_faturamento
                WHERE f.id_viagem = :v AND l.tipo = 'RECEBER'
                """).param("v", idViagem(id)).query(Long.class).single();
        LocalDate vencimento = LocalDate.now(ZoneOffset.UTC).plusDays(30);
        JsonNode receber = corpo(enviar(get("/api/v1/lancamentos?tipo=RECEBER&vencimentoDe=" + vencimento
                + "&vencimentoAte=" + vencimento), m.financeiro(), null));
        assertThat(receber.get("content")).anySatisfy(item -> {
            assertThat(item.get("id").asLong()).isEqualTo(idReceber);
            assertThat(item.get("valor").decimalValue()).isEqualByComparingTo(FRETE);
        });
        JsonNode receberFora = corpo(enviar(get("/api/v1/lancamentos?tipo=RECEBER&vencimentoDe=2020-01-01"
                + "&vencimentoAte=2020-01-02"), m.financeiro(), null));
        assertThat(receberFora.get("content")).noneMatch(item -> item.get("id").asLong() == idReceber);
    }

    @Test
    void semDocumentoFiscalNaoIniciaEEspelhoSoNaPlanejada() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("RN-14")));

        prepararDocumentosFiscais(m, id, p1);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/viagens/" + id + "/espelho-fiscal"), m.financeiro(), null)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void cancelarViagemPlanejadaCancelaOEspelho() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, p1).get("id").asString();
        enviar(post("/api/v1/viagens/" + id + "/ciot"), m.financeiro(), Map.of("numero", "CIOT-CANC", "valor", 500))
                .andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/vales-pedagio"), m.financeiro(), Map.of("numero", "VP-CANC", "valor", 50))
                .andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/espelho-fiscal"), m.financeiro(), null).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + id + "/cancelar"), m.operacional(), null).andExpect(status().isOk());
        enviar(get("/api/v1/viagens/" + id + "/espelhos-fiscais"), m.financeiro(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("CANCELADO"));
    }

    private JsonNode faturamentosDa(String viagemPublicId, Mundo m) throws Exception {
        return corpo(enviar(get("/api/v1/faturamentos?idViagem=" + idViagem(viagemPublicId)), m.financeiro(), null)
                .andExpect(status().isOk()));
    }

    private long idViagem(String viagemPublicId) {
        return jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid").param("id", viagemPublicId)
                .query(Long.class).single();
    }

    private BigDecimal valorDoReceber(String viagemPublicId) {
        return jdbc.sql("""
                SELECT l.valor FROM lancamento_financeiro l
                JOIN faturamento f ON f.id_faturamento = l.id_faturamento
                JOIN viagem v ON v.id_viagem = f.id_viagem
                WHERE v.public_id = :id::uuid AND l.tipo = 'RECEBER'
                """).param("id", viagemPublicId).query(BigDecimal.class).single();
    }

    private long auditorias(String entidade, String operacao, long idRegistro) {
        return jdbc.sql("""
                SELECT count(*) FROM log_auditoria
                WHERE entidade = :e AND operacao = :o AND id_registro = :id
                """).param("e", entidade).param("o", operacao).param("id", idRegistro).query(Long.class).single();
    }

    private static void assertValores(JsonNode fat, String frete, String multa, String total) {
        JsonNode item = fat.get("content").get(0);
        assertThat(item.get("valorFrete").decimalValue()).isEqualByComparingTo(frete);
        assertThat(item.get("valorMultaSla").decimalValue()).isEqualByComparingTo(multa);
        assertThat(item.get("valorTotal").decimalValue()).isEqualByComparingTo(total);
        assertThat(item.get("itens")).hasSize(1);
        assertThat(item.get("itens").get(0).get("valorFrete").decimalValue()).isEqualByComparingTo(frete);
    }

    private org.springframework.test.web.servlet.ResultActions registrarChave(Mundo m, String viagemId, String chave,
            String pedidoId, int numero) throws Exception {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("tipo", "CTE");
        dados.put("serie", "1");
        dados.put("numero", numero);
        dados.put("chaveAcesso", chave);
        dados.put("protocolo", "PROTREAL");
        dados.put("dataEmissao", Instant.now().toString());
        dados.put("valorTotal", 10);
        dados.put("pedidoId", pedidoId);
        return mvc.perform(multipart("/api/v1/viagens/" + viagemId + "/documentos-fiscais")
                .file(new MockMultipartFile("dados", "dados.json", MediaType.APPLICATION_JSON_VALUE,
                        json.writeValueAsBytes(dados)))
                .file(new MockMultipartFile("xml", "doc.xml", "application/xml", "<cte/>".getBytes()))
                .header("Authorization", "Bearer " + m.financeiro()));
    }
}