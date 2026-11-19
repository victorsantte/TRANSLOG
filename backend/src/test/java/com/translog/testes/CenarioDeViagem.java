package com.translog.testes;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;

import tools.jackson.databind.JsonNode;

/** Monta cliente com contrato de SLA, CD, veículo, motorista, pedidos e viagens para os testes de ponta a ponta. */
public abstract class CenarioDeViagem extends IntegracaoBase {

    private static final AtomicInteger SEQ = new AtomicInteger(600);

    @Autowired
    protected JdbcClient jdbc;

    protected record Mundo(String operacional, String manutencao, String gestao, String financeiro, long idCliente,
            long idCd) {
    }

    protected record Recursos(String idVeiculo, String idMotorista, String tokenMotorista) {
    }

    protected static Map<String, Object> endereco(double lat, double lon, String logradouro) {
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

    protected static final Map<String, Object> ENDERECO_CD = endereco(-23.55, -46.63, "Rua do CD");
    protected static final Map<String, Object> DESTINO_A = endereco(-23.60, -46.70, "Rua Destino A");
    protected static final Map<String, Object> DESTINO_B = endereco(-23.45, -46.50, "Rua Destino B");

    protected static Map<String, Object> parte(String documento, String nome) {
        return Map.of("tipoPessoa", "J", "documento", documento, "nome", nome, "endereco", ENDERECO_CD);
    }

    protected static String cpf(int base) {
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

    protected long criarEstabelecimento(int n) {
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

    protected Mundo mundo() throws Exception {
        int n = SEQ.incrementAndGet();
        String operacional = tokenDe("oper-rt" + n + "@translog.test", "Operacional");
        String manutencao = tokenDe("manut-rt" + n + "@translog.test", "Manutenção");
        String financeiro = tokenDe("fin-rt" + n + "@translog.test", "Financeiro");
        String gestao = tokenDe("gestao-rt" + n + "@translog.test", "Gestão");

        String cnpj = String.format("%08d000181", 80000000 + n);
        long idCliente = corpo(enviar(post("/api/v1/clientes"), financeiro, Map.of(
                "cliente", Map.of("razaoSocial", "Embarcadora " + n, "nomeFantasia", "Emb", "cnpj", cnpj,
                        "email", "c" + n + "@emb-rt.test", "telefone", "11988887777"),
                "contatos", List.of(Map.of("nome", "Ana", "cargo", "Log", "email", "ana" + n + "@emb.test",
                        "telefone", "11977776666", "principal", true)),
                "contrato", Map.of("numeroContrato", "CT-RT-" + n, "dataInicio", LocalDate.now().minusDays(10).toString(),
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

    /** CIOT, vale, MDF-e e CT-e por pedido para satisfazer RN-14 com exigir-antes-de-iniciar ligado. */
    protected void prepararDocumentosFiscais(Mundo m, String viagemId, String... pedidosIds) throws Exception {
        enviar(post("/api/v1/viagens/" + viagemId + "/espelho-fiscal"), m.financeiro(), null)
                .andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagemId + "/ciot"), m.financeiro(),
                Map.of("numero", "CIOT-" + SEQ.incrementAndGet(), "valor", 500)).andExpect(status().isCreated());
        enviar(post("/api/v1/viagens/" + viagemId + "/vales-pedagio"), m.financeiro(),
                Map.of("numero", "VP-" + SEQ.incrementAndGet(), "valor", 50)).andExpect(status().isCreated());
        Instant agora = Instant.now();
        registrarDocumento(m, viagemId, Map.of("tipo", "MDFE", "serie", "1", "numero", SEQ.incrementAndGet(),
                "chaveAcesso", ChavesFiscais.proxima("58"), "protocolo", "PROTMDFE", "dataEmissao", agora.toString(),
                "valorTotal", 1000), null);
        int num = 1;
        for (String pedidoId : pedidosIds) {
            registrarDocumento(m, viagemId, Map.of("tipo", "CTE", "serie", "1", "numero", num++,
                    "chaveAcesso", ChavesFiscais.proxima("57"), "protocolo", "PROTCTE", "dataEmissao", agora.toString(),
                    "valorTotal", 800, "pedidoId", pedidoId), pedidoId);
        }
    }

    private void registrarDocumento(Mundo m, String viagemId, Map<String, Object> dados, String pedidoId)
            throws Exception {
        byte[] corpoJson = json.writeValueAsBytes(dados);
        var req = multipart("/api/v1/viagens/" + viagemId + "/documentos-fiscais")
                .file(new MockMultipartFile("dados", "dados.json", APPLICATION_JSON.toString(), corpoJson))
                .file(new MockMultipartFile("xml", "doc.xml", "application/xml", "<doc/>".getBytes()))
                .header("Authorization", "Bearer " + m.financeiro());
        mvc.perform(req).andExpect(status().isCreated());
    }

    protected Recursos recursos(Mundo m) throws Exception {
        int n = SEQ.incrementAndGet();
        String placa = String.format("RTT%dA%02d", n / 100, n % 100);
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

        String email = "mot-rt" + n + "@translog.test";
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

    protected Map<String, Object> corpoPedido(Mundo m, String tipo, String peso, String volume,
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

    protected String pedido(Mundo m, String tipo, String peso, String volume, Map<String, Object> destino)
            throws Exception {
        return corpo(enviar(post("/api/v1/pedidos"), m.operacional(), corpoPedido(m, tipo, peso, volume, destino))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("AGUARDANDO_CONSOLIDACAO")))
                .get("id").asString();
    }

    protected Map<String, Object> pedidoDeViagem(Mundo m, Recursos r, Instant saida, String... pedidos) {
        return Map.of("pedidos", List.of(pedidos), "veiculoId", r.idVeiculo(), "motoristaId", r.idMotorista(),
                "idCd", m.idCd(), "dataSaidaPrevista", saida.toString());
    }

    protected JsonNode criarViagem(Mundo m, Recursos r, String... pedidos) throws Exception {
        return corpo(enviar(post("/api/v1/viagens"), m.operacional(),
                pedidoDeViagem(m, r, Instant.now().plus(2, ChronoUnit.HOURS), pedidos)).andExpect(status().isCreated()));
    }

}
