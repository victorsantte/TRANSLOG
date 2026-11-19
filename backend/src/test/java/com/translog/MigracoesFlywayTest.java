package com.translog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class MigracoesFlywayTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @BeforeAll
    static void migrar() {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }

    @Test
    void criaAsSessentaEUmaTabelasEOsDadosIniciais() throws SQLException {
        try (Connection c = conexao()) {
            assertThat(consultar(c, """
                    SELECT count(*) FROM pg_class cl JOIN pg_namespace n ON n.oid = cl.relnamespace
                    WHERE n.nspname = 'public' AND cl.relkind IN ('r','p') AND NOT cl.relispartition
                      AND cl.relname <> 'flyway_schema_history'
                    """)).isEqualTo(61);
            assertThat(consultar(c, "SELECT count(*) FROM perfil")).isEqualTo(7);
            assertThat(consultar(c, "SELECT count(*) FROM regra_jornada")).isEqualTo(1);
            assertThat(consultar(c, "SELECT count(*) FROM municipio")).isGreaterThan(5000);
        }
    }

    @Test
    void logAuditoriaEImutavel() throws SQLException {
        try (Connection c = conexao(); Statement st = c.createStatement()) {
            long usuario = criarUsuario(st, "auditor@translog.test");
            st.execute("INSERT INTO log_auditoria (entidade, id_registro, operacao, ip_origem, id_usuario) "
                    + "VALUES ('usuario', 1, 'CREATE', '127.0.0.1', " + usuario + ")");

            assertThatThrownBy(() -> st.execute("UPDATE log_auditoria SET operacao = 'UPDATE'"))
                    .hasMessageContaining("RN-17");
            assertThatThrownBy(() -> st.execute("DELETE FROM log_auditoria"))
                    .hasMessageContaining("RN-17");
            assertThatThrownBy(() -> st.execute("TRUNCATE log_auditoria"))
                    .hasMessageContaining("RN-17");
        }
    }

    @Test
    void indiceParcialImpedeVeiculoEMotoristaEmDuasViagensAtivas() throws SQLException {
        try (Connection c = conexao(); Statement st = c.createStatement()) {
            long usuario = criarUsuario(st, "operador@translog.test");
            long cd = criarCentroDistribuicao(st);
            long veiculoA = criarVeiculo(st, "ABC1D23", "11111111111", "CHASSI00000000001");
            long veiculoB = criarVeiculo(st, "ABC1D24", "11111111112", "CHASSI00000000002");
            long motoristaA = criarMotorista(st, "11111111111", usuario);
            long motoristaB = criarMotorista(st, "11111111112", usuario);

            inserirViagem(st, "V-1", veiculoA, motoristaA, cd, usuario, "PLANEJADA");

            assertThatThrownBy(() -> inserirViagem(st, "V-2", veiculoA, motoristaB, cd, usuario, "EM_ROTA"))
                    .hasMessageContaining("ux_viagem_veiculo_ativa");
            assertThatThrownBy(() -> inserirViagem(st, "V-3", veiculoB, motoristaA, cd, usuario, "PLANEJADA"))
                    .hasMessageContaining("ux_viagem_motorista_ativa");

            inserirViagem(st, "V-4", veiculoA, motoristaA, cd, usuario, "CANCELADA");
        }
    }

    private static Connection conexao() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static long consultar(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long id(Statement st, String insertComReturning) throws SQLException {
        try (ResultSet rs = st.executeQuery(insertComReturning)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static long criarUsuario(Statement st, String email) throws SQLException {
        long setor = id(st, "INSERT INTO setor (nome, descricao) VALUES ('Setor " + email + "', 'Teste') RETURNING id_setor");
        return id(st, "INSERT INTO usuario (nome, email, telefone, senha_hash, id_perfil, id_setor) "
                + "VALUES ('Teste', '" + email + "', '11999999999', 'hash', "
                + "(SELECT id_perfil FROM perfil WHERE nome = 'Operacional'), " + setor + ") RETURNING id_usuario");
    }

    private static long criarCentroDistribuicao(Statement st) throws SQLException {
        long endereco = id(st, "INSERT INTO endereco (logradouro, numero, complemento, bairro, cidade, uf, cep, "
                + "latitude, longitude, codigo_ibge) VALUES ('Rua A', '1', '-', 'Centro', 'Sao Paulo', 'SP', "
                + "'01001000', -23.550520, -46.633308, (SELECT codigo_ibge FROM municipio WHERE nome = 'São Paulo' "
                + "AND uf = 'SP')) RETURNING id_endereco");
        long transportadora = id(st, "INSERT INTO transportadora (razao_social, cnpj_raiz) "
                + "VALUES ('TransLog Teste', '12345678') RETURNING id_transportadora");
        long estabelecimento = id(st, "INSERT INTO estabelecimento (id_transportadora, tipo, nome, cnpj, id_endereco) "
                + "VALUES (" + transportadora + ", 'MATRIZ', 'Matriz', '12345678000195', " + endereco
                + ") RETURNING id_estabelecimento");
        return id(st, "INSERT INTO centro_distribuicao (nome, id_endereco, id_estabelecimento) "
                + "VALUES ('CD Teste', " + endereco + ", " + estabelecimento + ") RETURNING id_cd");
    }

    private static long criarVeiculo(Statement st, String placa, String renavam, String chassi) throws SQLException {
        return id(st, "INSERT INTO veiculo (placa, renavam, chassi, marca, modelo, ano_fabricacao, tipo, origem_frota, "
                + "capacidade_max_kg, capacidade_max_m3, km_atual, status) VALUES ('" + placa + "', '" + renavam
                + "', '" + chassi + "', 'Marca', 'Modelo', 2024, 'TRUCK', 'PROPRIA', 10000, 40, 0, 'DISPONIVEL') "
                + "RETURNING id_veiculo");
    }

    private static long criarMotorista(Statement st, String cpf, long usuario) throws SQLException {
        return id(st, "INSERT INTO motorista (nome, cpf, telefone, email, tipo_vinculo, status, id_usuario, "
                + "id_regra_jornada) VALUES ('Motorista " + cpf + "', '" + cpf + "', '11999999999', 'm" + cpf
                + "@translog.test', 'PROPRIO', 'APTO', " + usuario + ", (SELECT min(id_regra_jornada) FROM regra_jornada)) "
                + "RETURNING id_motorista");
    }

    private static void inserirViagem(Statement st, String codigo, long veiculo, long motorista, long cd, long usuario,
            String status) throws SQLException {
        String inicio = status.equals("PLANEJADA") ? "NULL" : "CURRENT_TIMESTAMP";
        st.execute("INSERT INTO viagem (codigo_viagem, status, distancia_prevista_km, peso_total_kg, volume_total_m3, "
                + "capacidade_utilizada_pct, data_saida_prevista, data_inicio_real, id_veiculo, id_motorista, "
                + "id_cd_origem, id_usuario_criacao) VALUES ('" + codigo + "', '" + status + "', 100, 1000, 10, 50, "
                + "CURRENT_TIMESTAMP, " + inicio + ", " + veiculo + ", " + motorista + ", " + cd + ", " + usuario + ")");
    }
}
