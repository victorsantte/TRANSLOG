package com.translog.wms.infrastructure;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Tabela de referência do IBGE (somente leitura), usada para validar o código do município do endereço. */
@Component
public class ConsultaMunicipios {

    private final JdbcClient jdbc;

    public ConsultaMunicipios(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean existe(String codigoIbge) {
        return jdbc.sql("SELECT count(*) FROM municipio WHERE codigo_ibge = :codigo").param("codigo", codigoIbge)
                .query(Integer.class).single() > 0;
    }
}
