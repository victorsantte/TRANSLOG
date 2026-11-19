package com.translog.testes;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import com.translog.financeiro.domain.ChaveDeAcesso;

/** Gera chaves de 44 dígitos válidas para testes (modelo nas posições 20-21). */
public final class ChavesFiscais {

    private static final AtomicInteger SEQ = new AtomicInteger();

    public static String proxima(String modelo) {
        String entropia = UUID.randomUUID().toString().replaceAll("\\D", "")
                + String.format(Locale.ROOT, "%010d", SEQ.incrementAndGet());
        StringBuilder base = new StringBuilder(43);
        for (int i = 0; i < 43; i++) {
            char digito = entropia.charAt(i % entropia.length());
            if (!Character.isDigit(digito)) {
                digito = (char) ('0' + (i % 10));
            }
            base.append(digito);
        }
        base.setCharAt(20, modelo.charAt(0));
        base.setCharAt(21, modelo.charAt(1));
        String corpo = base.toString();
        return corpo + ChaveDeAcesso.digitoVerificador(corpo);
    }

    private ChavesFiscais() {
    }
}