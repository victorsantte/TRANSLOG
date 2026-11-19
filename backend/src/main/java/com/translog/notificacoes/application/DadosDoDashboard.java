package com.translog.notificacoes.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DadosDoDashboard {

    record Periodo(LocalDate inicio, LocalDate fim) {
    }

    record Numeros(BigDecimal receitaFrete, BigDecimal custoViagens, int veiculos, int veiculosDisponiveis,
            int entregasConcluidas, int entregasNoPrazo, Map<String, Long> viagensPorStatus) {
    }

    record LinhaRelatorio(String coluna, String valor) {
    }

    Numeros numeros(Periodo periodo);

    List<LinhaRelatorio> linhas(String tipoRelatorio, Periodo periodo);
}
