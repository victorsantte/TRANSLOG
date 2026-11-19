package com.translog.notificacoes.infrastructure;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import com.translog.notificacoes.application.DadosDoDashboard;
import com.translog.notificacoes.application.DadosDoDashboard.LinhaRelatorio;
import com.translog.notificacoes.application.DadosDoDashboard.Numeros;
import com.translog.notificacoes.application.DadosDoDashboard.Periodo;
import com.translog.notificacoes.application.FontesDeAlerta;
import com.translog.notificacoes.application.FontesDeAlerta.Documento;
import com.translog.notificacoes.application.FontesDeAlerta.Pendencia;

/** Leitura simples (SQL) para alertas, KPIs e relatórios. Não usa repositório de outro contexto. */
@Component
public class ConsultaOperacional implements FontesDeAlerta, DadosDoDashboard {

    private final JdbcClient jdbc;

    public ConsultaOperacional(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Documento> documentos() {
        List<Documento> lista = new ArrayList<>();
        lista.addAll(jdbc.sql("""
                SELECT id_documento, tipo, data_vencimento FROM documento_veiculo
                """).query((rs, n) -> new Documento(rs.getLong(1), "documento_veiculo", rs.getString(2),
                rs.getDate(3).toLocalDate())).list());
        lista.addAll(jdbc.sql("""
                SELECT id_documento, tipo, data_validade FROM documento_motorista
                """).query((rs, n) -> new Documento(rs.getLong(1), "documento_motorista", rs.getString(2),
                rs.getDate(3).toLocalDate())).list());
        return lista;
    }

    @Override
    public List<Pendencia> manutencoes() {
        return jdbc.sql("""
                SELECT id_plano, descricao, status FROM plano_manutencao
                WHERE status IN ('VENCIDO', 'PROXIMO_VENCIMENTO')
                """).query((rs, n) -> new Pendencia(rs.getLong(1), "plano_manutencao",
                rs.getString(2) + " (" + rs.getString(3) + ")")).list();
    }

    @Override
    public List<Pendencia> pecasAbaixoDoMinimo() {
        return jdbc.sql("""
                SELECT id_peca, codigo, quantidade_estoque, estoque_minimo FROM peca
                WHERE quantidade_estoque < estoque_minimo
                """).query((rs, n) -> new Pendencia(rs.getLong(1), "peca",
                rs.getString(2) + ": " + rs.getInt(3) + " (mínimo " + rs.getInt(4) + ")")).list();
    }

    @Override
    public Numeros numeros(Periodo periodo) {
        Timestamp ini = Timestamp.from(periodo.inicio().atStartOfDay().toInstant(ZoneOffset.UTC));
        Timestamp fim = Timestamp.from(periodo.fim().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
        BigDecimal receita = jdbc.sql("""
                SELECT COALESCE(SUM(valor_total), 0) FROM faturamento
                WHERE status = 'EMITIDO' AND data_emissao >= :ini AND data_emissao < :fim
                """).param("ini", ini).param("fim", fim).query(BigDecimal.class).single();
        BigDecimal custo = jdbc.sql("""
                SELECT COALESCE(SUM(valor_realizado), 0) FROM custo_viagem
                WHERE valor_realizado IS NOT NULL AND data_lancamento >= :ini AND data_lancamento < :fim
                """).param("ini", ini).param("fim", fim).query(BigDecimal.class).single();
        int veiculos = contar("SELECT count(*) FROM veiculo");
        int disponiveis = contar("SELECT count(*) FROM veiculo WHERE status = 'DISPONIVEL'");
        int entregas = jdbc.sql("""
                SELECT count(*) FROM sla_acompanhamento
                WHERE status = 'CONCLUIDO' AND data_entrega_real >= :ini AND data_entrega_real < :fim
                """).param("ini", ini).param("fim", fim).query(Long.class).single().intValue();
        int noPrazo = jdbc.sql("""
                SELECT count(*) FROM sla_acompanhamento
                WHERE status = 'CONCLUIDO' AND entregue_no_prazo AND data_entrega_real >= :ini
                  AND data_entrega_real < :fim
                """).param("ini", ini).param("fim", fim).query(Long.class).single().intValue();
        Map<String, Long> porStatus = new LinkedHashMap<>();
        jdbc.sql("SELECT status, count(*) FROM viagem GROUP BY status ORDER BY status")
                .query((rs, n) -> porStatus.put(rs.getString(1), rs.getLong(2))).list();
        return new Numeros(receita, custo, veiculos, disponiveis, entregas, noPrazo, porStatus);
    }

    private int contar(String sql) {
        return jdbc.sql(sql).query(Long.class).single().intValue();
    }

    @Override
    public List<LinhaRelatorio> linhas(String tipoRelatorio, Periodo periodo) {
        List<LinhaRelatorio> linhas = new ArrayList<>();
        linhas.add(new LinhaRelatorio("periodo", periodo.inicio() + " a " + periodo.fim()));
        Numeros n = numeros(periodo);
        switch (tipoRelatorio) {
            case "OPERACIONAL" -> n.viagensPorStatus().forEach((s, q) -> linhas.add(new LinhaRelatorio(s, q.toString())));
            case "FINANCEIRO" -> {
                linhas.add(new LinhaRelatorio("receita_frete", n.receitaFrete().toPlainString()));
                linhas.add(new LinhaRelatorio("custo_viagens", n.custoViagens().toPlainString()));
            }
            case "FROTA" -> {
                linhas.add(new LinhaRelatorio("veiculos", Integer.toString(n.veiculos())));
                linhas.add(new LinhaRelatorio("disponiveis", Integer.toString(n.veiculosDisponiveis())));
            }
            case "SLA" -> {
                linhas.add(new LinhaRelatorio("entregas", Integer.toString(n.entregasConcluidas())));
                linhas.add(new LinhaRelatorio("no_prazo", Integer.toString(n.entregasNoPrazo())));
            }
            default -> linhas.add(new LinhaRelatorio("tipo", tipoRelatorio));
        }
        return linhas;
    }
}
