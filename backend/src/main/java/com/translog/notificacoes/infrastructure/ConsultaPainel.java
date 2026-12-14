package com.translog.notificacoes.infrastructure;

import java.sql.Timestamp;
import java.time.ZonedDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ConsultaPainel {
    private final JdbcClient jdbc;

    public ConsultaPainel(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> ler(ZonedDateTime agora, int dias, Long usuario, boolean financeiro, boolean avisos) {
        var hoje = agora.toLocalDate();
        var inicio = hoje.minusDays(dias - 1L).atStartOfDay(agora.getZone());
        var ini = Timestamp.from(inicio.toInstant());
        var fim = Timestamp.from(agora.toInstant());
        var painel = new LinkedHashMap<String, Object>();
        painel.put("atualizado", agora.toInstant());
        painel.put("inicio", inicio.toLocalDate());
        painel.put("financeiro", financeiro);
        painel.put("viagens", jdbc.sql("""
                SELECT status, count(*) AS total FROM viagem
                WHERE data_criacao BETWEEN :ini AND :fim GROUP BY status
                """).param("ini", ini).param("fim", fim).query().listOfRows());
        painel.put("frota", jdbc.sql("""
                SELECT count(*) AS total, count(*) FILTER (WHERE status='DISPONIVEL') AS livres,
                  (SELECT count(*) FROM viagem WHERE status='EM_ROTA') AS rodando FROM veiculo
                """).query().singleRow());
        painel.put("entregas", jdbc.sql("""
                SELECT count(*) FILTER (WHERE data_entrega_real >= :ini) AS total,
                  count(*) FILTER (WHERE data_entrega_real >= :ini AND entregue_no_prazo) AS pontuais,
                  count(*) FILTER (WHERE data_entrega_real < :ini) AS anteriores,
                  count(*) FILTER (WHERE data_entrega_real < :ini AND entregue_no_prazo) AS pontuaisantes
                FROM sla_acompanhamento WHERE status='CONCLUIDO' AND data_entrega_real BETWEEN :antes AND :fim
                """).param("ini", ini).param("antes", Timestamp.from(inicio.minusDays(dias).toInstant()))
                .param("fim", fim).query().singleRow());
        painel.put("riscos", jdbc.sql("""
                WITH prazos AS (
                  SELECT p.numero_pedido AS pedido, c.nome_fantasia AS cliente,
                   extract(epoch FROM (s.prazo_limite - CAST(:agora AS timestamptz))) AS segundos,
                   ct.prazo_sla_horas AS horas, ct.percentual_alerta_sla AS limite
                  FROM sla_acompanhamento s JOIN pedido_transporte p USING(id_pedido)
                  JOIN cliente_embarcador c ON c.id_cliente=p.id_cliente
                  JOIN contrato_cliente ct ON ct.id_contrato=s.id_contrato
                  WHERE s.status <> 'CONCLUIDO' AND p.status NOT IN ('CANCELADO','ENTREGUE','DEVOLVIDO')
                )
                SELECT pedido, cliente, segundos, horas, count(*) OVER () AS total,
                    count(*) FILTER (WHERE segundos < 0) OVER () AS criticos
                FROM prazos WHERE segundos < 0 OR segundos < horas * 36.0 * limite
                ORDER BY segundos, pedido LIMIT 5
                """).param("agora", fim).query().listOfRows());
        painel.put("alertas", avisos ? jdbc.sql("""
                SELECT n.severidade, n.titulo, n.mensagem, n.data_criacao AS data
                FROM notificacao n JOIN notificacao_destinatario d USING(id_notificacao)
                WHERE d.id_usuario=:usuario ORDER BY n.data_criacao DESC, n.id_notificacao DESC LIMIT 3
                """).param("usuario", usuario).query().listOfRows() : List.of());
        if (financeiro) {
            var primeiro = hoje.withDayOfMonth(1).minusMonths(5);
            painel.put("margens", jdbc.sql(MARGENS)
                    .param("de", Timestamp.from(primeiro.atStartOfDay(agora.getZone()).toInstant()))
                    .param("fim", fim).query().listOfRows());
        } else {
            painel.put("semanas", jdbc.sql("""
                    WITH eventos AS (
                      SELECT data_criacao AS instante, 1 AS recebido FROM pedido_transporte
                        WHERE data_criacao BETWEEN :de AND :fim
                      UNION ALL
                      SELECT data_entrega_real, 0 FROM sla_acompanhamento
                        WHERE status='CONCLUIDO' AND data_entrega_real BETWEEN :de AND :fim
                    )
                    SELECT to_char(date_trunc('week', instante AT TIME ZONE 'America/Recife'),'YYYY-MM-DD') AS semana,
                      sum(recebido) AS recebidos, sum(1-recebido) AS entregues FROM eventos GROUP BY 1 ORDER BY 1
                    """).param("de", Timestamp.from(hoje.minusDays(hoje.getDayOfWeek().getValue()-1L)
                            .minusWeeks(7).atStartOfDay(agora.getZone()).toInstant()))
                    .param("fim", fim).query().listOfRows());
        }
        return painel;
    }

    // Rateia a receita líquida da fatura e o custo realizado da viagem pelo frete dos itens.
    private static final String MARGENS = """
            WITH itens AS (
              SELECT f.id_viagem, f.valor_total, i.valor_frete,
                to_char(f.data_emissao AT TIME ZONE 'America/Recife','YYYY-MM') AS mes,
                o.cidade || ' → ' || d.cidade AS rota,
                sum(i.valor_frete) OVER (PARTITION BY f.id_faturamento) AS base_fatura,
                sum(i.valor_frete) OVER (PARTITION BY f.id_viagem) AS base_viagem
              FROM faturamento f JOIN item_faturamento i USING(id_faturamento)
              JOIN pedido_transporte p ON p.id_pedido=i.id_pedido
              JOIN endereco o ON o.id_endereco=p.id_endereco_origem
              JOIN endereco d ON d.id_endereco=p.id_endereco_destino
              WHERE f.status='EMITIDO' AND f.data_emissao BETWEEN :de AND :fim
            ), custos AS (
              SELECT id_viagem, sum(valor_realizado) AS custo FROM custo_viagem GROUP BY id_viagem
            )
            SELECT mes, rota, round(sum(valor_total * valor_frete / nullif(base_fatura,0)
              - coalesce(custo,0) * valor_frete / nullif(base_viagem,0)),2) AS margem
            FROM itens LEFT JOIN custos USING(id_viagem)
            WHERE base_fatura > 0 GROUP BY mes, rota ORDER BY mes, rota
            """;
}
