package com.translog.financeiro.domain;

import com.translog.comum.domain.RegraDeNegocioException;

/** Chave de acesso de documento fiscal eletrônico: 44 dígitos, o último é o dígito verificador módulo 11. */
public final class ChaveDeAcesso {

    public static final int TAMANHO = 44;

    /** Devolve a chave sem espaços; 422 se não tiver 44 dígitos ou se o dígito verificador não bater. */
    public static String validar(String chave) {
        String limpa = chave == null ? "" : chave.trim();
        if (!limpa.matches("\\d{" + TAMANHO + "}")) {
            throw new RegraDeNegocioException("A chave de acesso deve ter " + TAMANHO + " dígitos numéricos");
        }
        int esperado = digitoVerificador(limpa.substring(0, TAMANHO - 1));
        if (limpa.charAt(TAMANHO - 1) - '0' != esperado) {
            throw new RegraDeNegocioException("Dígito verificador da chave de acesso inválido");
        }
        return limpa;
    }

    /** Pesos de 2 a 9, da direita para a esquerda; resto menor que 2 vira 0 (DV = 11 - resto nos demais casos). */
    public static int digitoVerificador(String base43) {
        int soma = 0;
        int peso = 2;
        for (int i = base43.length() - 1; i >= 0; i--) {
            soma += (base43.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private ChaveDeAcesso() {
    }
}
