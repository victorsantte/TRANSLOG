package com.translog.notificacoes.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.translog.notificacoes.application.AvisosDoDia;
import com.translog.notificacoes.application.MensagemDeEvento;
import com.translog.notificacoes.application.RotinaDeAlertas;
import com.translog.notificacoes.domain.FormatoRelatorio;
import com.translog.notificacoes.domain.TipoRelatorio;
import com.translog.testes.CenarioDeViagem;

import tools.jackson.databind.JsonNode;

class AlertasERelatoriosTest extends CenarioDeViagem {

    private static final String POR_ORIGEM = """
            SELECT count(*) FROM notificacao
            WHERE tipo_evento = :tipo AND id_entidade_origem = :id
            """;

    @Autowired
    private ApplicationEventPublisher eventos;

    @Autowired
    private PlatformTransactionManager transacoes;

    @Autowired
    private RotinaDeAlertas rotina;

    @Value("${translog.armazenamento.diretorio}")
    private Path armazenamento;

    @Test
    void publicacaoSoDepoisDoCommit() throws Exception {
        long idCommit = 8_800_001L;
        new TransactionTemplate(transacoes).executeWithoutResult(status -> eventos.publishEvent(new AvisosDoDia(List.of(
                new MensagemDeEvento("SLA_EM_RISCO", "sla_acompanhamento", idCommit, "SLA", "commit")))));
        esperar(idCommit, "SLA_EM_RISCO", 1);

        long idRollback = 8_800_002L;
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            eventos.publishEvent(new AvisosDoDia(List.of(
                    new MensagemDeEvento("SLA_EM_RISCO", "sla_acompanhamento", idRollback, "SLA", "rollback"))));
            status.setRollbackOnly();
        });
        Thread.sleep(3000);
        assertThat(contar(idRollback, "SLA_EM_RISCO")).isZero();
    }

    @Test
    void rotinaNaoDuplicaEODocumentoRenovadoVoltaAAlertar() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        LocalDate primeiro = LocalDate.now(ZoneOffset.UTC).plusDays(10);
        LocalDate renovado = primeiro.plusDays(5);
        registrarDocumento(m, r.idVeiculo(), primeiro);
        long idDocumento = idDocumento(r.idVeiculo(), primeiro.getYear());

        rotina.executar();
        esperar(idDocumento, "DOCUMENTO_VENCIDO", 1);
        assertThat(origens(idDocumento)).containsExactly("documento_veiculo#" + primeiro);

        rotina.executar();
        assertQueNaoPassaDe(idDocumento, "DOCUMENTO_VENCIDO", 1);

        registrarDocumento(m, r.idVeiculo(), renovado);
        rotina.executar();
        esperar(idDocumento, "DOCUMENTO_VENCIDO", 2);
        assertThat(origens(idDocumento)).containsExactlyInAnyOrder(
                "documento_veiculo#" + primeiro, "documento_veiculo#" + renovado);
    }

    @Test
    void quatroRelatoriosEmPdfEXlsx() throws Exception {
        String diretoria = tokenDe("dir-relatorios@translog.test", "Diretoria");
        LocalDate de = LocalDate.now(ZoneOffset.UTC).withDayOfMonth(1);
        LocalDate ate = LocalDate.now(ZoneOffset.UTC);
        for (TipoRelatorio tipo : TipoRelatorio.values()) {
            for (FormatoRelatorio formato : FormatoRelatorio.values()) {
                JsonNode criado = corpo(enviar(post("/api/v1/relatorios"), diretoria,
                        Map.of("tipo", tipo.name(), "formato", formato.name(), "de", de.toString(), "ate",
                                ate.toString()))
                        .andExpect(status().isOk()));
                long id = criado.get("id").asLong();
                String chave = jdbc.sql("""
                        SELECT a.chave_armazenamento FROM relatorio_gerado r
                        JOIN arquivo a ON a.id_arquivo = r.id_arquivo
                        WHERE r.id_relatorio = :id AND r.tipo_relatorio = :tipo AND r.formato = :formato
                          AND a.tamanho_bytes > 0
                        """).param("id", id).param("tipo", tipo.name()).param("formato", formato.name())
                        .query(String.class).single();
                assertThat(Files.size(armazenamento.resolve(chave))).isPositive();
                byte[] baixado = enviar(get("/api/v1/relatorios/" + id + "/arquivo"), diretoria, null)
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
                assertThat(baixado.length).isPositive();
                if (formato == FormatoRelatorio.PDF) {
                    assertThat(new String(baixado, 0, 5)).isEqualTo("%PDF-");
                } else {
                    assertThat(baixado[0]).isEqualTo((byte) 'P');
                    assertThat(baixado[1]).isEqualTo((byte) 'K');
                }
            }
        }
    }

    @Test
    void estoqueAbaixoDoMinimoGeraOutro() throws Exception {
        String manutencao = tokenDe("manut-estoque@translog.test", "Manutenção");
        JsonNode peca = corpo(enviar(post("/api/v1/pecas"), manutencao, Map.of(
                "codigo", "ALR" + System.nanoTime(), "descricao", "Peça abaixo do mínimo", "categoria", "PECA",
                "quantidadeEstoque", 1, "estoqueMinimo", 5, "custoUnitario", 10))
                .andExpect(status().isCreated()));
        long id = peca.get("id").asLong();
        rotina.executar();
        esperar(id, "OUTRO", 1);
        assertThat(jdbc.sql("""
                SELECT entidade_origem FROM notificacao
                WHERE tipo_evento = 'OUTRO' AND id_entidade_origem = :id
                """).param("id", id).query(String.class).single()).isEqualTo("peca");
    }

    @Test
    void atrasoGeraDesvioDeRota() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, pedido).get("id").asString();
        prepararDocumentosFiscais(m, id, pedido);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
        JsonNode ocorrencia = corpo(enviar(post("/api/v1/pedidos/" + pedido + "/ocorrencias"), m.operacional(),
                Map.of("tipo", "ATRASO", "descricao", "Fora do trajeto")).andExpect(status().isCreated()));
        esperar(ocorrencia.get("id").asLong(), "DESVIO_ROTA", 1);
        assertThat(jdbc.sql("""
                SELECT mensagem FROM notificacao
                WHERE tipo_evento = 'DESVIO_ROTA' AND entidade_origem = 'ocorrencia' AND id_entidade_origem = :id
                """).param("id", ocorrencia.get("id").asLong()).query(String.class).single())
                .contains("Fora do trajeto");
    }

    private void registrarDocumento(Mundo m, String idVeiculo, LocalDate vencimento) throws Exception {
        enviar(post("/api/v1/veiculos/" + idVeiculo + "/documentos"), m.manutencao(),
                Map.of("tipo", "IPVA", "exercicio", vencimento.getYear(), "dataVencimento", vencimento.toString()))
                .andExpect(status().isCreated());
    }

    private long idDocumento(String idVeiculo, int exercicio) {
        return jdbc.sql("""
                SELECT d.id_documento FROM documento_veiculo d
                JOIN veiculo v ON v.id_veiculo = d.id_veiculo
                WHERE v.public_id = :id::uuid AND d.tipo = 'IPVA' AND d.exercicio = :ano
                """).param("id", idVeiculo).param("ano", exercicio).query(Long.class).single();
    }

    private long contar(long id, String tipo) {
        return jdbc.sql(POR_ORIGEM).param("tipo", tipo).param("id", id).query(Long.class).single();
    }

    private List<String> origens(long idDocumento) {
        return jdbc.sql("""
                SELECT entidade_origem FROM notificacao
                WHERE tipo_evento = 'DOCUMENTO_VENCIDO' AND id_entidade_origem = :id
                ORDER BY id_notificacao
                """).param("id", idDocumento).query(String.class).list();
    }

    private void esperar(long id, String tipo, int quantidade) throws InterruptedException {
        long limite = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < limite) {
            if (contar(id, tipo) >= quantidade) {
                assertThat(contar(id, tipo)).isEqualTo(quantidade);
                return;
            }
            Thread.sleep(200);
        }
        assertThat(contar(id, tipo)).isEqualTo(quantidade);
    }

    private void assertQueNaoPassaDe(long id, String tipo, int quantidade) throws InterruptedException {
        long limite = System.currentTimeMillis() + 3_000;
        while (System.currentTimeMillis() < limite) {
            assertThat(contar(id, tipo)).isEqualTo(quantidade);
            Thread.sleep(200);
        }
    }
}
