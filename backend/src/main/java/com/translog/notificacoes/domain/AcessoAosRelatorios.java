package com.translog.notificacoes.domain;

import com.translog.comum.domain.AcessoNegadoException;

/** RN-16: indicador e relatório financeiros só para quem tem a permissão de relatório financeiro. */
public final class AcessoAosRelatorios {

    public static boolean veRentabilidade(boolean relatorioFinanceiro) {
        return relatorioFinanceiro;
    }

    public static void exigir(TipoRelatorio tipo, boolean relatorioOperacional, boolean relatorioFinanceiro) {
        boolean permitido = tipo.financeiro() ? relatorioFinanceiro : relatorioOperacional;
        if (!permitido) {
            throw new AcessoNegadoException("Sem permissão para o relatório " + tipo);
        }
    }

    private AcessoAosRelatorios() {
    }
}
