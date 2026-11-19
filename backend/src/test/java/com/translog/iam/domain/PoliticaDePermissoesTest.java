package com.translog.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

class PoliticaDePermissoesTest {

    private static final Set<String> FINANCEIRO = Set.of("FATURAMENTO_EMITIR", "CONTAS_CONSULTAR");

    @Test
    void diretoriaHerdaAsPermissoesDoFinanceiro() {
        Set<String> efetivas = PoliticaDePermissoes.efetivas(Perfis.DIRETORIA, Set.of("DASHBOARD_VISUALIZAR"),
                FINANCEIRO);

        assertThat(efetivas).containsExactlyInAnyOrder("DASHBOARD_VISUALIZAR", "FATURAMENTO_EMITIR",
                "CONTAS_CONSULTAR");
    }

    @Test
    void outrosPerfisNaoHerdamDoFinanceiro() {
        Set<String> efetivas = PoliticaDePermissoes.efetivas(Perfis.GESTAO, Set.of("DASHBOARD_VISUALIZAR"),
                FINANCEIRO);

        assertThat(efetivas).containsExactly("DASHBOARD_VISUALIZAR");
    }

    @Test
    void financeiroMantemAsProprias() {
        assertThat(PoliticaDePermissoes.efetivas(Perfis.FINANCEIRO, FINANCEIRO, FINANCEIRO)).isEqualTo(FINANCEIRO);
    }
}
