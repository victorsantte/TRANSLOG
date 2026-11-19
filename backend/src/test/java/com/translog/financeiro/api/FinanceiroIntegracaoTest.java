package com.translog.financeiro.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.translog.financeiro.infrastructure.RotinaLancamentos;
import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

class FinanceiroIntegracaoTest extends CenarioDeViagem {

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private RotinaLancamentos rotina;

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
        enviar(get("/api/v1/faturamentos?idViagem=" + jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid")
                        .param("id", id).query(Long.class).single()), m.financeiro(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1));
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
        assertThat(fat.get("content").get(0).get("valorMultaSla").decimalValue())
                .isEqualByComparingTo(fat.get("content").get(0).get("valorFrete").decimalValue()
                        .multiply(java.math.BigDecimal.valueOf(0.02)));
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
}