package com.translog.financeiro.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import com.translog.testes.CenarioDeViagem;

/** RN-14 só barra o início quando a flag está ligada. */
@TestPropertySource(properties = "translog.fiscal.exigir-antes-de-iniciar=false")
class InicioSemExigenciaFiscalTest extends CenarioDeViagem {

    @Test
    void comFlagDesligadaIniciaSemCteNemMdfe() throws Exception {
        Mundo m = mundo();
        Recursos r = recursos(m);
        String pedido = pedido(m, "SECA", "200", "2", DESTINO_A);
        String id = criarViagem(m, r, pedido).get("id").asString();

        enviar(post("/api/v1/viagens/" + id + "/iniciar"), m.operacional(), null).andExpect(status().isOk());
    }
}
