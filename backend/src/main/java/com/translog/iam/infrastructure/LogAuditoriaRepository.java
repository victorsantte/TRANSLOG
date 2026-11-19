package com.translog.iam.infrastructure;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Acesso à tabela log_auditoria. Só expõe inserção e consulta: não há operação de alteração ou
 * exclusão (RN-17); o banco também bloqueia por trigger.
 */
@Repository
public class LogAuditoriaRepository {

    public record Filtro(String entidade, Long idRegistro, Long idUsuario, Instant de, Instant ate) {
    }

    public record Linha(Long id, String entidade, Long idRegistro, String operacao, String valoresAnteriores,
            String valoresNovos, String ipOrigem, Instant dataRegistro, Long idUsuario) {
    }

    private final JdbcClient jdbc;

    public LogAuditoriaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void inserir(String entidade, Long idRegistro, String operacao, String valoresAnteriores,
            String valoresNovos, String ipOrigem, Long idUsuario) {
        jdbc.sql("""
                INSERT INTO log_auditoria
                    (entidade, id_registro, operacao, valores_anteriores, valores_novos, ip_origem, id_usuario)
                VALUES (:entidade, :idRegistro, :operacao, CAST(:anteriores AS jsonb), CAST(:novos AS jsonb),
                        :ip, :idUsuario)
                """)
                .param("entidade", entidade)
                .param("idRegistro", idRegistro)
                .param("operacao", operacao)
                .param("anteriores", valoresAnteriores)
                .param("novos", valoresNovos)
                .param("ip", ipOrigem)
                .param("idUsuario", idUsuario)
                .update();
    }

    public Page<Linha> consultar(Filtro filtro, Pageable pageable) {
        List<String> condicoes = new ArrayList<>();
        Map<String, Object> parametros = new HashMap<>();
        if (filtro.entidade() != null) {
            condicoes.add("entidade = :entidade");
            parametros.put("entidade", filtro.entidade());
        }
        if (filtro.idRegistro() != null) {
            condicoes.add("id_registro = :idRegistro");
            parametros.put("idRegistro", filtro.idRegistro());
        }
        if (filtro.idUsuario() != null) {
            condicoes.add("id_usuario = :idUsuario");
            parametros.put("idUsuario", filtro.idUsuario());
        }
        if (filtro.de() != null) {
            condicoes.add("data_registro >= :de");
            parametros.put("de", filtro.de().atOffset(ZoneOffset.UTC));
        }
        if (filtro.ate() != null) {
            condicoes.add("data_registro <= :ate");
            parametros.put("ate", filtro.ate().atOffset(ZoneOffset.UTC));
        }
        String where = condicoes.isEmpty() ? "" : " WHERE " + String.join(" AND ", condicoes);

        Long total = jdbc.sql("SELECT count(*) FROM log_auditoria" + where)
                .params(parametros).query(Long.class).single();
        List<Linha> linhas = jdbc.sql("""
                SELECT id_log, entidade, id_registro, operacao, valores_anteriores::text AS anteriores,
                       valores_novos::text AS novos, ip_origem, data_registro, id_usuario
                FROM log_auditoria""" + where + """
                 ORDER BY data_registro DESC, id_log DESC
                LIMIT :limite OFFSET :deslocamento
                """)
                .params(parametros)
                .param("limite", pageable.getPageSize())
                .param("deslocamento", pageable.getOffset())
                .query((rs, n) -> new Linha(rs.getLong("id_log"), rs.getString("entidade"),
                        rs.getLong("id_registro"), rs.getString("operacao"), rs.getString("anteriores"),
                        rs.getString("novos"), rs.getString("ip_origem"),
                        rs.getObject("data_registro", OffsetDateTime.class).toInstant(), rs.getLong("id_usuario")))
                .list();
        return new PageImpl<>(linhas, pageable, total);
    }
}
