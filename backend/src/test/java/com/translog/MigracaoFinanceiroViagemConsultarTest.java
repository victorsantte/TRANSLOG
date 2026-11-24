package com.translog;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Banco de desenvolvimento que já aplicou a V101 (db/dev) sobe com a V102 (db/migration) sem erro de validação,
 * e a linha do Financeiro existe uma única vez, mesmo reaplicando o SQL.
 */
@Testcontainers
class MigracaoFinanceiroViagemConsultarTest {

    private static final String[] LOCAIS = { "classpath:db/migration", "classpath:db/dev" };

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    private static Flyway flyway(String alvo) {
        return Flyway.configure().dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations(LOCAIS).target(alvo).load();
    }

    @Test
    void bancoComV101JaAplicadaAceitaAV102EALinhaFicaUnica() throws SQLException {
        flyway("101").migrate();
        assertThat(contar("SELECT max(version::int) FROM flyway_schema_history WHERE success")).isEqualTo(101);
        assertThat(linhas("Financeiro")).isZero();

        // Flyway 12: validate() isolado trata migração pendente como erro. A aplicação chama migrate(),
        // que ignora *:pending na validação prévia, aplica a V102 e só então passa em validate().
        Flyway completo = flyway("latest");
        assertThat(completo.migrate().migrationsExecuted).isEqualTo(1);
        completo.validate();

        assertThat(linhas("Financeiro")).isEqualTo(1);
        assertThat(linhas("Diretoria")).isEqualTo(1);
        assertThat(contar("SELECT count(*) FROM perfil_permissao pp JOIN perfil p ON p.id_perfil = pp.id_perfil "
                + "JOIN permissao m ON m.id_permissao = pp.id_permissao WHERE p.nome = 'Financeiro' "
                + "AND m.codigo IN ('VIAGEM_GERENCIAR','PEDIDO_GERENCIAR','ARMAZEM_GERENCIAR')")).isZero();

        try (Connection c = conexao(); Statement st = c.createStatement()) {
            st.execute("""
                    INSERT INTO perfil_permissao (id_perfil, id_permissao)
                    SELECT p.id_perfil, m.id_permissao FROM perfil p JOIN permissao m ON m.codigo = 'VIAGEM_CONSULTAR'
                    WHERE p.nome = 'Financeiro'
                    ON CONFLICT (id_perfil, id_permissao) DO NOTHING
                    """);
        }
        assertThat(linhas("Financeiro")).isEqualTo(1);
    }

    private static Connection conexao() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static long linhas(String perfil) throws SQLException {
        return contar("SELECT count(*) FROM perfil_permissao pp JOIN perfil p ON p.id_perfil = pp.id_perfil "
                + "JOIN permissao m ON m.id_permissao = pp.id_permissao WHERE p.nome = '" + perfil
                + "' AND m.codigo = 'VIAGEM_CONSULTAR'");
    }

    private static long contar(String sql) throws SQLException {
        try (Connection c = conexao(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
