package db.migration;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Carrega os municipios do IBGE a partir de db/data/municipios_ibge.csv (codigo_ibge,nome,uf). */
public class V6__CargaMunicipios extends BaseJavaMigration {

    private static final String ARQUIVO = "/db/data/municipios_ibge.csv";

    @Override
    public void migrate(Context context) throws Exception {
        Connection conexao = context.getConnection();
        try (InputStream in = getClass().getResourceAsStream(ARQUIVO);
                BufferedReader leitor = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                PreparedStatement insert = conexao.prepareStatement(
                        "INSERT INTO municipio (codigo_ibge, nome, uf) VALUES (?, ?, ?)")) {
            leitor.readLine();
            String linha;
            while ((linha = leitor.readLine()) != null) {
                if (linha.isBlank()) {
                    continue;
                }
                String[] campos = linha.split(",", 3);
                insert.setString(1, campos[0]);
                insert.setString(2, campos[1]);
                insert.setString(3, campos[2]);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }
}
