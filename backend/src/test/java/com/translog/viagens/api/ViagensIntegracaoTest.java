package com.translog.viagens.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

import com.translog.motoristas.application.ResolvedorDeViagem;
import com.translog.testes.ChavesFiscais;
import com.translog.testes.IntegracaoBase;
import com.translog.viagens.application.ViagemConcluida;

import tools.jackson.databind.JsonNode;

@RecordApplicationEvents
class ViagensIntegracaoTest extends IntegracaoBase {

    private static final AtomicInteger SEQ = new AtomicInteger(100);

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ApplicationEvents eventos;

    @Autowired
    private ResolvedorDeViagem resolvedor;

    private record Mundo(String operacional, String manutencao, String gestao, String financeiro, long idCliente,
            long idCd) {
    }

    private record Recursos(String idVeiculo, String idMotorista, String tokenMotorista) {
    }

    private static Map<String, Object> endereco(double lat, double lon, String logradouro) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("logradouro", logradouro);
        e.put("numero", "100");
        e.put("bairro", "Centro");
        e.put("cidade", "São Paulo");
        e.put("uf", "SP");
        e.put("cep", "01001000");
        e.put("latitude", lat);
        e.put("longitude", lon);
        e.put("codigoIbge", "3550308");
        return e;
    }

    private static final Map<String, Object> ENDERECO_CD = endereco(-23.55, -46.63, "Rua do CD");
    private static final Map<String, Object> DESTINO_A = endereco(-23.60, -46.70, "Rua Destino A");
    private static final Map<String, Object> DESTINO_B = endereco(-23.45, -46.50, "Rua Destino B");

    private static Map<String, Object> parte(String documento, String nome) {
        return Map.of("tipoPessoa", "J", "documento", documento, "nome", nome, "endereco", ENDERECO_CD);
    }

    private static String cpf(int base) {
        int[] d = new int[11];
        String semDv = String.format("%09d", base);
        for (int i = 0; i < 9; i++) {
            d[i] = semDv.charAt(i) - '0';
        }
        for (int k = 9; k < 11; k++) {
            int soma = 0;
            for (int i = 0; i < k; i++) {
                soma += d[i] * (k + 1 - i);
            }
            int resto = soma * 10 % 11;
            d[k] = resto == 10 ? 0 : resto;
        }
        StringBuilder sb = new StringBuilder();
        for (int digito : d) {
            sb.append(digito);
        }
        return sb.toString();
    }

    private long criarEstabelecimento(int n) {
        String cnpj = String.format("%08d000199", 70000000 + n).substring(0, 14);
        long endereco = jdbc.sql("""
                INSERT INTO endereco (logradouro, numero, complemento, bairro, cidade, uf, cep, latitude, longitude,
                                      codigo_ibge)
                VALUES ('Rua A', '1', '-', 'Centro', 'São Paulo', 'SP', '01001000', 0, 0, '3550308')
                RETURNING id_endereco
                """).query(Long.class).single();
        long transportadora = jdbc.sql("""
                INSERT INTO transportadora (razao_social, cnpj_raiz) VALUES ('TransLog', :raiz)
                ON CONFLICT (cnpj_raiz) DO UPDATE SET ativa = TRUE RETURNING id_transportadora
                """).param("raiz", cnpj.substring(0, 8)).query(Long.class).single();
        return jdbc.sql("""
                INSERT INTO estabelecimento (id_transportadora, tipo, nome, cnpj, id_endereco)
                VALUES (:t, 'FILIAL', 'Filial', :cnpj, :e) RETURNING id_estabelecimento
                """).param("t", transportadora).param("cnpj", cnpj).param("e", endereco).query(Long.class).single();
    }

    private Mundo mundo() throws Exception {
        int n = SEQ.incrementAndGet();
        String operacional = tokenDe("oper-vg" + n + "@translog.test", "Operacional");
        String manutencao = tokenDe("manut-vg" + n + "@translog.test", "Manutenção");
        String financeiro = tokenDe("fin-vg" + n + "@translog.test", "Financeiro");
        String gestao = tokenDe("gestao-vg" + n + "@translog.test", "Gestão");

        String cnpj = String.format("%08d000181", 80000000 + n);
        long idCliente = corpo(enviar(post("/api/v1/clientes"), financeiro, Map.of(
                "cliente", Map.of("razaoSocial", "Embarcadora " + n, "nomeFantasia", "Emb", "cnpj", cnpj,
                        "email", "c" + n + "@emb.test", "telefone", "11988887777"),
                "contatos", List.of(Map.of("nome", "Ana", "cargo", "Log", "email", "ana" + n + "@emb.test",
                        "telefone", "11977776666", "principal", true)),
                "contrato", Map.of("numeroContrato", "CT-VG-" + n, "dataInicio", LocalDate.now().minusDays(10).toString(),
                        "prazoSlaHoras", 48, "percentualAlertaSla", 20, "percentualMultaAtraso", 2),
                "tabelaFrete", Map.of("nome", "Tabela", "vigenciaInicio", LocalDate.now().minusDays(10).toString(),
                        "ativa", true, "regras", List.of(Map.of("tipoCalculo", "FIXO", "ufOrigem", "SP",
                                "ufDestino", "SP", "pesoMinKg", 0, "pesoMaxKg", 30000, "valorBase", 1000,
                                "valorPorKm", 2, "valorPorKg", 0.1, "percentualAdValorem", 0.5)))))
                .andExpect(status().isCreated())).get("id").asLong();

        long idCd = corpo(enviar(post("/api/v1/centros-distribuicao"), operacional, Map.of("nome", "CD " + n,
                "ativo", true, "endereco", ENDERECO_CD, "idEstabelecimento", criarEstabelecimento(n)))
                .andExpect(status().isCreated())).get("id").asLong();
        return new Mundo(operacional, manutencao, gestao, financeiro, idCliente, idCd);
    }

    private Recursos recursos(Mundo m) throws Exception {
        int n = SEQ.incrementAndGet();
        String placa = String.format("VGT%dA%02d", n / 100, n % 100);
        Map<String, Object> veiculo = new LinkedHashMap<>();
        veiculo.put("placa", placa);
        veiculo.put("renavam", String.format("%010d0", n));
        veiculo.put("chassi", String.format("9BWZZZ377VT%06d", n));
        veiculo.put("marca", "Volvo");
        veiculo.put("modelo", "FH");
        veiculo.put("anoFabricacao", 2022);
        veiculo.put("tipo", "CAVALO_TRATOR");
        veiculo.put("origemFrota", "PROPRIA");
        veiculo.put("capacidadeMaxKg", 1000);
        veiculo.put("capacidadeMaxM3", 10);
        veiculo.put("kmAtual", 1000);
        veiculo.put("taraKg", 900);
        veiculo.put("ufLicenciamento", "SP");
        String idVeiculo = corpo(enviar(post("/api/v1/veiculos"), m.manutencao(), veiculo)
                .andExpect(status().isCreated())).get("id").asString();
        enviar(post("/api/v1/veiculos/" + idVeiculo + "/documentos/consultar"), m.manutencao(), null)
                .andExpect(status().isOk());

        String email = "mot-vg" + n + "@translog.test";
        long usuario = criarUsuario(email, "Motorista", List.of());
        String tokenMotorista = login(email, SENHA);
        String idMotorista = corpo(enviar(post("/api/v1/motoristas"), m.operacional(), Map.of("idUsuario", usuario,
                "nome", "Motorista " + n, "cpf", cpf(100000000 + n), "telefone", "11999990000", "email", email,
                "tipoVinculo", "PROPRIO")).andExpect(status().isCreated())).get("id").asString();
        enviar(post("/api/v1/motoristas/" + idMotorista + "/documentos"), m.operacional(), Map.of("tipo", "CNH",
                "numero", "9876543" + n, "categoria", "E", "dataEmissao", LocalDate.now().minusYears(2).toString(),
                "dataValidade", LocalDate.now().plusYears(2).toString())).andExpect(status().isCreated());
        enviar(post("/api/v1/motoristas/" + idMotorista + "/documentos"), m.operacional(), Map.of("tipo",
                "EXAME_TOXICOLOGICO", "numero", "TOX-" + n, "dataValidade", LocalDate.now().plusMonths(6).toString()))
                .andExpect(status().isCreated());
        return new Recursos(idVeiculo, idMotorista, tokenMotorista);
    }

    private Map<String, Object> corpoPedido(Mundo m, String tipo, String peso, String volume,
            Map<String, Object> destino) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("idCliente", m.idCliente());
        p.put("idCd", m.idCd());
        p.put("tipoCarga", tipo);
        p.put("janelaEntregaInicio", Instant.now().plus(1, ChronoUnit.DAYS).toString());
        p.put("janelaEntregaFim", Instant.now().plus(3, ChronoUnit.DAYS).toString());
        p.put("origem", ENDERECO_CD);
        p.put("destino", destino);
        p.put("remetente", parte("11222333000181", "Remetente"));
        p.put("destinatario", parte("22333444000181", "Destinatário"));
        p.put("itens", List.of(Map.of("descricao", "Carga", "quantidade", 1, "pesoKg", new BigDecimal(peso),
                "volumeM3", new BigDecimal(volume), "valorDeclarado", 100)));
        return p;
    }

    private String pedido(Mundo m, String tipo, String peso, String volume, Map<String, Object> destino)
            throws Exception {
        return corpo(enviar(post("/api/v1/pedidos"), m.operacional(), corpoPedido(m, tipo, peso, volume, destino))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("AGUARDANDO_CONSOLIDACAO")))
                .get("id").asString();
    }

    private Map<String, Object> pedidoDeViagem(Mundo m, Recursos r, Instant saida, String... pedidos) {
        return Map.of("pedidos", List.of(pedidos), "veiculoId", r.idVeiculo(), "motoristaId", r.idMotorista(),
                "idCd", m.idCd(), "dataSaidaPrevista", saida.toString());
    }

    private JsonNode criarViagem(Mundo m, Recursos r, String... pedidos) throws Exception {
        return corpo(enviar(post("/api/v1/viagens"), m.operacional(),
                pedidoDeViagem(m, r, Instant.now().plus(2, ChronoUnit.HOURS), pedidos)).andExpect(status().isCreated()));
    }

    private void prepararDocumentosFiscais(Mundo m, String viagemId, String... pedidosIds) throws Exception {
        enviar(post("/api/v1/viagens/" + viagemId + "/ciot"), m.financeiro(),
                Map.of("numero", "CIOT-VG-" + SEQ.incrementAndGet(), "valor", 500)).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagemId + "/vales-pedagio"), m.financeiro(),
                Map.of("numero", "VP-VG-" + SEQ.incrementAndGet(), "valor", 50)).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagemId + "/espelho-fiscal"), m.financeiro(), null)
                .andExpect(status().isCreated());
        Instant agora = Instant.now();
        byte[] mdfe = json.writeValueAsBytes(Map.of("tipo", "MDFE", "serie", "1", "numero", SEQ.incrementAndGet(),
                "chaveAcesso", ChavesFiscais.proxima("58"), "protocolo", "PROTMDFE", "dataEmissao", agora.toString(),
                "valorTotal", 1000));
        mvc.perform(multipart("/api/v1/viagens/" + viagemId + "/documentos-fiscais")
                .file(new MockMultipartFile("dados", "dados.json", APPLICATION_JSON_VALUE, mdfe))
                .file(new MockMultipartFile("xml", "mdfe.xml", "application/xml", "<mdfe/>".getBytes()))
                .header("Authorization", "Bearer " + m.financeiro())).andExpect(status().isCreated());
        int num = 1;
        for (String pedidoId : pedidosIds) {
            byte[] cte = json.writeValueAsBytes(Map.of("tipo", "CTE", "serie", "1", "numero", num++,
                    "chaveAcesso", ChavesFiscais.proxima("57"), "protocolo", "PROTCTE", "dataEmissao", agora.toString(),
                    "valorTotal", 800, "pedidoId", pedidoId));
            mvc.perform(multipart("/api/v1/viagens/" + viagemId + "/documentos-fiscais")
                    .file(new MockMultipartFile("dados", "dados.json", APPLICATION_JSON_VALUE, cte))
                    .file(new MockMultipartFile("xml", "cte.xml", "application/xml", "<cte/>".getBytes()))
                    .header("Authorization", "Bearer " + m.financeiro())).andExpect(status().isCreated());
        }
    }

    private void statusDoPedido(Mundo m, String pedido, String esperado) throws Exception {
        enviar(get("/api/v1/pedidos/" + pedido), m.operacional(), null).andExpect(jsonPath("$.status").value(esperado));
    }

    @Test
    void fluxoCompletoCriarIniciarEFinalizarComTodasAsRegras() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "600", "4", DESTINO_A);
        String p2 = pedido(m, "SECA", "400", "6", DESTINO_B);
        String p3 = pedido(m, "SECA", "1", "0.1", DESTINO_A);

        enviar(post("/api/v1/viagens"), m.operacional(), pedidoDeViagem(m, r, Instant.now().plusSeconds(7200), p1, p2, p3))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("RN-04")));
        statusDoPedido(m, p1, "AGUARDANDO_CONSOLIDACAO");

        JsonNode viagem = criarViagem(m, r, p1, p2);
        String id = viagem.get("id").asString();
        assertThat(viagem.get("status").asString()).isEqualTo("PLANEJADA");
        assertThat(viagem.get("capacidadeUtilizadaPct").decimalValue()).isEqualByComparingTo("100");
        assertThat(viagem.get("pesoTotalKg").decimalValue()).isEqualByComparingTo("1000");
        assertThat(viagem.get("paradas")).hasSize(2);
        assertThat(viagem.get("pedidos")).hasSize(2);
        statusDoPedido(m, p1, "CONSOLIDADO");
        statusDoPedido(m, p2, "CONSOLIDADO");

        enviar(post("/api/v1/viagens"), m.operacional(), pedidoDeViagem(m, r, Instant.now().plusSeconds(7200), p3))
                .andExpect(status().isConflict());
        Recursos outros = recursos(m);
        enviar(post("/api/v1/viagens"), m.operacional(), pedidoDeViagem(m, outros, Instant.now().plusSeconds(7200), p1))
                .andExpect(status().isConflict());

        List<Long> paradas = new ArrayList<>();
        viagem.get("paradas").forEach(p -> paradas.add(p.get("id").asLong()));
        enviar(put("/api/v1/viagens/" + id + "/roteiro"), m.operacional(), Map.of("paradas", List.of(paradas.get(0))))
                .andExpect(status().isUnprocessableEntity());
        JsonNode reordenada = corpo(enviar(put("/api/v1/viagens/" + id + "/roteiro"), m.operacional(),
                Map.of("paradas", List.of(paradas.get(1), paradas.get(0)))).andExpect(status().isOk()));
        assertThat(reordenada.get("paradas").get(0).get("id").asLong()).isEqualTo(paradas.get(1));

        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());

        long idLote = corpo(enviar(post("/api/v1/lotes"), m.operacional(), Map.of("pedidoId", p2))
                .andExpect(status().isCreated())).get("id").asLong();
        long idAvaria = corpo(mvc.perform(multipart("/api/v1/pedidos/" + p2 + "/avarias")
                .file(new MockMultipartFile("evidencia", "foto.png", "image/png", new byte[] { 1, 2, 3 }))
                .param("loteId", String.valueOf(idLote)).param("descricao", "Caixa amassada")
                .header("Authorization", "Bearer " + m.operacional()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDENTE")))
                .get("id").asLong();
        enviar(get("/api/v1/avarias/" + idAvaria + "/evidencia"), m.operacional(), null).andExpect(status().isOk());

        prepararDocumentosFiscais(m, id, p1, p2);
        JsonNode iniciada = corpo(enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null)
                .andExpect(status().isOk()));
        assertThat(iniciada.get("status").asString()).isEqualTo("EM_ROTA");
        assertThat(iniciada.get("paradas").get(0).get("sequencia").asInt()).isEqualTo(1);
        statusDoPedido(m, p1, "EM_ROTA");
        enviar(get("/api/v1/veiculos/" + r.idVeiculo()), m.manutencao(), null)
                .andExpect(jsonPath("$.status").value("EM_VIAGEM"));
        enviar(post("/api/v1/viagens/" + id + "/cancelar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());

        enviar(post("/api/v1/motoristas/" + r.idMotorista() + "/jornadas"), m.operacional(), Map.of("tipoRegistro",
                "DIRECAO", "dataInicio", Instant.now().minus(2, ChronoUnit.HOURS).toString(), "horasDirigidas", 2,
                "viagemId", id)).andExpect(status().isCreated());
        assertThat(resolvedor.idPorPublicId(java.util.UUID.fromString(id))).isPresent();

        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("sem ocorrência final")));

        long viagemDb = jdbc.sql("SELECT id_viagem FROM viagem WHERE public_id = :id::uuid").param("id", id)
                .query(Long.class).single();
        registrarOcorrencia(m, viagemDb, p1, "ENTREGUE");
        registrarOcorrencia(m, viagemDb, p2, "AVARIA");
        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("avaria pendente")));

        enviar(post("/api/v1/avarias/" + idAvaria + "/justificar"), m.operacional(),
                Map.of("justificativa", "Seguro acionado")).andExpect(status().isOk());
        JsonNode concluida = corpo(enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isOk()));
        assertThat(concluida.get("status").asString()).isEqualTo("CONCLUIDA");
        assertThat(concluida.get("dataFimReal").isNull()).isFalse();

        JsonNode veiculo = corpo(enviar(get("/api/v1/veiculos/" + r.idVeiculo()), m.manutencao(), null)
                .andExpect(jsonPath("$.status").value("DISPONIVEL")));
        assertThat(veiculo.get("kmAtual").asInt()).isGreaterThan(1000);
        assertThat(eventos.stream(ViagemConcluida.class)).hasSize(1);

        enviar(post("/api/v1/viagens/" + id + "/finalizar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/viagens"), m.operacional(), pedidoDeViagem(m, r, Instant.now().plusSeconds(7200), p3))
                .andExpect(status().isCreated());
    }

    private void registrarOcorrencia(Mundo m, long idViagem, String pedidoPublico, String tipo) {
        jdbc.sql("""
                INSERT INTO ocorrencia_entrega (tipo, descricao, latitude, longitude, data_ocorrencia, id_pedido,
                                                id_viagem, id_motorista, id_usuario_registro)
                SELECT :tipo, 'Registrada no teste', -23.5, -46.6, now(), p.id_pedido, :viagem, v.id_motorista,
                       (SELECT min(id_usuario) FROM usuario)
                FROM pedido_transporte p, viagem v WHERE p.public_id = :pedido::uuid AND v.id_viagem = :viagem
                """).param("tipo", tipo).param("viagem", idViagem).param("pedido", pedidoPublico).update();
    }

    @Test
    void cancelarPedidoRecalculaACapacidadeECancelarViagemLiberaTudo() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String p1 = pedido(m, "SECA", "600", "4", DESTINO_A);
        String p2 = pedido(m, "SECA", "300", "2", DESTINO_B);
        JsonNode viagem = criarViagem(m, r, p1, p2);
        String id = viagem.get("id").asString();
        assertThat(viagem.get("capacidadeUtilizadaPct").decimalValue()).isEqualByComparingTo("90");

        enviar(post("/api/v1/pedidos/" + p2 + "/cancelar"), m.operacional(), null).andExpect(status().isOk());

        JsonNode recalculada = corpo(enviar(get("/api/v1/viagens/" + id), m.operacional(), null)
                .andExpect(status().isOk()));
        assertThat(recalculada.get("capacidadeUtilizadaPct").decimalValue()).isEqualByComparingTo("60");
        assertThat(recalculada.get("pedidos")).hasSize(1);
        assertThat(recalculada.get("paradas")).hasSize(1);
        assertThat(recalculada.get("pesoTotalKg").decimalValue()).isEqualByComparingTo("600");

        Map<String, Object> edicao = new LinkedHashMap<>(corpoPedido(m, "SECA", "1001", "1", DESTINO_A));
        edicao.remove("idCliente");
        edicao.remove("idCd");
        enviar(put("/api/v1/pedidos/" + p1), m.operacional(), edicao).andExpect(status().isUnprocessableEntity());
        enviar(get("/api/v1/pedidos/" + p1), m.operacional(), null)
                .andExpect(jsonPath("$.pesoTotalKg").value(600.0));
        edicao.put("itens", List.of(Map.of("descricao", "Carga", "quantidade", 1, "pesoKg", 700, "volumeM3", 1,
                "valorDeclarado", 100)));
        enviar(put("/api/v1/pedidos/" + p1), m.operacional(), edicao).andExpect(status().isOk());
        assertThat(corpo(enviar(get("/api/v1/viagens/" + id), m.operacional(), null))
                .get("capacidadeUtilizadaPct").decimalValue()).isEqualByComparingTo("70");

        enviar(post("/api/v1/viagens/" + id + "/cancelar"), m.operacional(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        statusDoPedido(m, p1, "AGUARDANDO_CONSOLIDACAO");
        enviar(post("/api/v1/viagens/" + id + "/cancelar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());
        criarViagem(m, r, p1);
    }

    @Test
    void cargaPerigosaNaoViajaComOutrosTiposEMotoristaInaptoNaoInicia() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String perigosa = pedido(m, "PERIGOSA", "10", "1", DESTINO_A);
        String seca = pedido(m, "SECA", "10", "1", DESTINO_B);

        enviar(post("/api/v1/viagens"), m.operacional(), pedidoDeViagem(m, r, Instant.now().plusSeconds(7200), perigosa, seca))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("RN-06")));
        statusDoPedido(m, perigosa, "AGUARDANDO_CONSOLIDACAO");

        String id = criarViagem(m, r, perigosa).get("id").asString();
        enviar(post("/api/v1/motoristas/" + r.idMotorista() + "/inapto"), m.operacional(),
                Map.of("motivo", "Afastamento médico")).andExpect(status().isOk());
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Motorista inapto")));
        statusDoPedido(m, perigosa, "CONSOLIDADO");
        enviar(get("/api/v1/veiculos/" + r.idVeiculo()), m.manutencao(), null)
                .andExpect(jsonPath("$.status").value("DISPONIVEL"));

        enviar(post("/api/v1/motoristas/" + r.idMotorista() + "/apto"), m.operacional(), null).andExpect(status().isOk());
        prepararDocumentosFiscais(m, id, perigosa);
        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
    }

    @Test
    void doisUsuariosConsolidandoOMesmoPedidoSoUmVence() throws Exception {
        Mundo m = mundo();
        Recursos r1 = recursos(m);
        Recursos r2 = recursos(m);
        String pedido = pedido(m, "SECA", "10", "1", DESTINO_A);
        Instant saida = Instant.now().plusSeconds(7200);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> a = () -> enviar(post("/api/v1/viagens"), m.operacional(),
                    pedidoDeViagem(m, r1, saida, pedido)).andReturn().getResponse().getStatus();
            Callable<Integer> b = () -> enviar(post("/api/v1/viagens"), m.operacional(),
                    pedidoDeViagem(m, r2, saida, pedido)).andReturn().getResponse().getStatus();
            Future<Integer> fa = pool.submit(a);
            Future<Integer> fb = pool.submit(b);
            assertThat(List.of(fa.get(), fb.get())).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdownNow();
        }
        Integer viagens = jdbc.sql("""
                SELECT count(*) FROM viagem_pedido vp JOIN pedido_transporte p ON p.id_pedido = vp.id_pedido
                WHERE p.public_id = :id::uuid AND vp.ativo
                """).param("id", pedido).query(Integer.class).single();
        assertThat(viagens).isEqualTo(1);
    }

    @Test
    void consultaDeViagensComFiltrosEVisaoRestritaDoMotorista() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        Recursos outro = recursos(m);
        String p1 = pedido(m, "SECA", "100", "1", DESTINO_A);
        String p2 = pedido(m, "SECA", "100", "1", DESTINO_B);
        String minha = criarViagem(m, r, p1).get("id").asString();
        String deOutro = criarViagem(m, outro, p2).get("id").asString();
        String hoje = LocalDate.now(ZoneOffset.UTC).toString();
        String amanha = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();

        enviar(get("/api/v1/viagens?idCliente=" + m.idCliente()), m.operacional(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2));
        enviar(get("/api/v1/viagens?idCliente=" + m.idCliente() + "&status=PLANEJADA&de=" + hoje + "&ate=" + amanha),
                m.gestao(), null).andExpect(jsonPath("$.page.totalElements").value(2));
        enviar(get("/api/v1/viagens?idCliente=" + m.idCliente() + "&motoristaId=" + outro.idMotorista()),
                m.operacional(), null).andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(deOutro))
                .andExpect(jsonPath("$.content[0].quantidadePedidos").value(1));
        enviar(get("/api/v1/viagens?idCliente=" + m.idCliente() + "&status=CONCLUIDA"), m.operacional(), null)
                .andExpect(jsonPath("$.page.totalElements").value(0));
        enviar(get("/api/v1/viagens?idCliente=" + m.idCliente() + "&ate=2000-01-01"), m.operacional(), null)
                .andExpect(jsonPath("$.page.totalElements").value(0));
        enviar(get("/api/v1/viagens?idCliente=999999999"), m.operacional(), null)
                .andExpect(jsonPath("$.page.totalElements").value(0));

        enviar(get("/api/v1/viagens"), r.tokenMotorista(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(minha));
        enviar(get("/api/v1/viagens?motoristaId=" + outro.idMotorista()), r.tokenMotorista(), null)
                .andExpect(jsonPath("$.page.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(minha));
        enviar(get("/api/v1/viagens/" + minha), r.tokenMotorista(), null).andExpect(status().isOk());
        enviar(get("/api/v1/viagens/" + deOutro), r.tokenMotorista(), null).andExpect(status().isForbidden());
        enviar(get("/api/v1/viagens/" + minha), m.gestao(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.veiculo.id").value(r.idVeiculo()))
                .andExpect(jsonPath("$.motorista.id").value(r.idMotorista()));

        enviar(post("/api/v1/viagens/" + minha + "/iniciar"), m.gestao(), null).andExpect(status().isForbidden());
        enviar(post("/api/v1/viagens/" + minha + "/iniciar"), r.tokenMotorista(), null)
                .andExpect(status().isForbidden());
        enviar(get("/api/v1/viagens/" + java.util.UUID.randomUUID()), m.operacional(), null)
                .andExpect(status().isNotFound());
        enviar(get("/api/v1/viagens"), null, null).andExpect(status().isUnauthorized());
    }

    @Test
    void armazemRecebeSeparaEExpedeOLoteEOpenApiExpoeOsEndpoints() throws Exception {
        Mundo m = mundo();
        String pedido = pedido(m, "SECA", "100", "1", DESTINO_A);
        long doca = corpo(enviar(post("/api/v1/centros-distribuicao/" + m.idCd() + "/docas"), m.operacional(),
                Map.of("codigo", "D1", "tipo", "MISTA")).andExpect(status().isCreated())).get("id").asLong();
        long posicao = corpo(enviar(post("/api/v1/centros-distribuicao/" + m.idCd() + "/posicoes"), m.operacional(),
                Map.of("codigo", "A-01-1", "corredor", "A", "prateleira", "01", "nivel", 1, "capacidadeMaxKg", 500))
                .andExpect(status().isCreated())).get("id").asLong();
        long lote = corpo(enviar(post("/api/v1/lotes"), m.operacional(), Map.of("pedidoId", pedido))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("RECEBIDO"))).get("id").asLong();

        enviar(post("/api/v1/lotes/" + lote + "/movimentacoes"), m.operacional(), Map.of("tipo", "RECEBIMENTO",
                "posicaoDestinoId", posicao, "docaId", doca)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("RECEBIMENTO"));
        enviar(get("/api/v1/lotes/" + lote), m.operacional(), null).andExpect(jsonPath("$.status").value("ARMAZENADO"))
                .andExpect(jsonPath("$.posicaoAtualId").value(posicao));
        enviar(post("/api/v1/lotes/" + lote + "/movimentacoes"), m.operacional(), Map.of("tipo", "RECEBIMENTO",
                "posicaoDestinoId", posicao, "docaId", doca)).andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/lotes/" + lote + "/separacao"), m.operacional(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_SEPARACAO"));
        enviar(post("/api/v1/lotes/" + lote + "/movimentacoes"), m.operacional(),
                Map.of("tipo", "EXPEDICAO", "docaId", doca)).andExpect(status().isCreated());
        enviar(get("/api/v1/lotes/" + lote + "/movimentacoes"), m.operacional(), null)
                .andExpect(jsonPath("$.length()").value(2));
        enviar(get("/api/v1/lotes/" + lote), m.operacional(), null).andExpect(jsonPath("$.status").value("EXPEDIDO"));
        enviar(post("/api/v1/pedidos/" + pedido + "/cancelar"), m.operacional(), null).andExpect(status().isOk());
        enviar(post("/api/v1/lotes"), m.operacional(), Map.of("pedidoId", pedido))
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/pedidos/" + pedido + "/cancelar"), m.operacional(), null)
                .andExpect(status().isUnprocessableEntity());

        String docs = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        assertThat(docs).contains("/api/v1/viagens", "/api/v1/viagens/{id}/roteiro", "/api/v1/viagens/{id}/iniciar",
                "/api/v1/viagens/{id}/finalizar", "/api/v1/viagens/{id}/cancelar", "/api/v1/pedidos",
                "/api/v1/pedidos/{id}/cancelar", "/api/v1/centros-distribuicao", "/api/v1/lotes",
                "/api/v1/pedidos/{pedidoId}/avarias", "/api/v1/avarias/{id}/justificar");
    }
}
