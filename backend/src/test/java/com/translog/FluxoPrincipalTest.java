package com.translog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

/**
 * Critério 1.9: ciclo logístico de ponta a ponta. O frete é o da tabela FIXO do cenário
 * (valor base 1000,00 + ad valorem 0,50% sobre 100,00 = 0,50). Sem atraso a multa é 0.
 * A capacidade é o maior entre peso e volume: 600+300 kg em 1000 kg = 90%; sem os 300 kg = 60%.
 */
class FluxoPrincipalTest extends CenarioDeViagem {

    private static final String FRETE = "1000.50";
    private static final String SEM_MULTA = "0.00";

    @Test
    void cicloDePedidoAteORecebimento() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        enviar(get("/api/v1/pedidos/" + pedido), m.operacional(), null)
                .andExpect(jsonPath("$.status").value("AGUARDANDO_CONSOLIDACAO"));

        String viagem = criarViagem(m, r, pedido).get("id").asString();
        prepararDocumentosFiscais(m, viagem, pedido);
        enviar(post("/api/v1/viagens/" + viagem + "/iniciar"), m.operacional(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ROTA"));
        enviar(post("/api/v1/pedidos/" + pedido + "/ocorrencias"), m.operacional(),
                java.util.Map.of("tipo", "ENTREGUE", "descricao", "Entrega concluída"))
                .andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagem + "/finalizar"), m.operacional(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));

        long idViagem = jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid")
                .param("id", viagem).query(Long.class).single();
        JsonNode fatura = corpo(enviar(get("/api/v1/faturamentos?idViagem=" + idViagem), m.financeiro(), null)
                .andExpect(status().isOk()));
        assertThat(fatura.get("page").get("totalElements").asInt()).isEqualTo(1);
        JsonNode item = fatura.get("content").get(0);
        assertThat(item.get("valorFrete").decimalValue()).isEqualByComparingTo(FRETE);
        assertThat(item.get("valorMultaSla").decimalValue()).isEqualByComparingTo(SEM_MULTA);
        assertThat(item.get("valorTotal").decimalValue()).isEqualByComparingTo(FRETE);
        assertThat(item.get("itens")).hasSize(1);
        assertThat(item.get("itens").get(0).get("valorFrete").decimalValue()).isEqualByComparingTo(FRETE);

        assertThat(jdbc.sql("""
                SELECT l.valor FROM lancamento_financeiro l
                JOIN faturamento f ON f.id_faturamento = l.id_faturamento
                WHERE f.id_viagem = :v AND l.tipo = 'RECEBER' AND l.status = 'PENDENTE'
                """).param("v", idViagem).query(java.math.BigDecimal.class).single())
                .isEqualByComparingTo(FRETE);
    }

    @Test
    void cargaAvariadaNaoGeraCobranca() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        String viagem = criarViagem(m, r, pedido).get("id").asString();
        prepararDocumentosFiscais(m, viagem, pedido);
        enviar(post("/api/v1/viagens/" + viagem + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/pedidos/" + pedido + "/ocorrencias"), m.operacional(),
                java.util.Map.of("tipo", "AVARIA", "descricao", "Avaria na entrega")).andExpect(status().isCreated());
        long idAvaria = jdbc.sql("""
                SELECT a.id_avaria FROM avaria a
                JOIN lote_carga l ON l.id_lote = a.id_lote
                JOIN pedido_transporte p ON p.id_pedido = l.id_pedido
                WHERE p.public_id = :p::uuid
                """).param("p", pedido).query(Long.class).single();
        enviar(post("/api/v1/avarias/" + idAvaria + "/justificar"), m.operacional(),
                java.util.Map.of("justificativa", "Seguro acionado")).andExpect(status().isOk());
        enviar(post("/api/v1/viagens/" + viagem + "/finalizar"), m.operacional(), null).andExpect(status().isOk());

        long idViagem = jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid")
                .param("id", viagem).query(Long.class).single();
        assertThat(jdbc.sql("SELECT count(*) FROM faturamento WHERE id_viagem = :v")
                .param("v", idViagem).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("""
                SELECT count(*) FROM lancamento_financeiro l
                JOIN faturamento f ON f.id_faturamento = l.id_faturamento
                WHERE f.id_viagem = :v AND l.tipo = 'RECEBER'
                """).param("v", idViagem).query(Long.class).single()).isZero();
    }

    @Test
    void cancelarPedidoRecalculaACapacidade() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String maior = pedido(m, "SECA", "600", "4", DESTINO_A);
        String menor = pedido(m, "SECA", "300", "2", DESTINO_B);
        JsonNode viagem = criarViagem(m, r, maior, menor);
        assertThat(viagem.get("capacidadeUtilizadaPct").decimalValue()).isEqualByComparingTo("90.00");
        assertThat(viagem.get("pesoTotalKg").decimalValue()).isEqualByComparingTo("900.00");

        enviar(post("/api/v1/pedidos/" + menor + "/cancelar"), m.operacional(), null).andExpect(status().isOk());

        JsonNode recalculada = corpo(enviar(get("/api/v1/viagens/" + viagem.get("id").asString()), m.operacional(), null)
                .andExpect(status().isOk()));
        assertThat(recalculada.get("capacidadeUtilizadaPct").decimalValue()).isEqualByComparingTo("60.00");
        assertThat(recalculada.get("pesoTotalKg").decimalValue()).isEqualByComparingTo("600.00");
        assertThat(recalculada.get("pedidos")).hasSize(1);
    }
}
