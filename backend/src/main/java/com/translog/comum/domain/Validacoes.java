package com.translog.comum.domain;

import java.math.BigDecimal;

/** Validações simples e reutilizáveis de entrada nas entidades de domínio (violação gera HTTP 422). */
public final class Validacoes {

    public static <T> T obrigatorio(T valor, String campo) {
        if (valor == null) {
            throw new RegraDeNegocioException(campo + " é obrigatório");
        }
        return valor;
    }

    public static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new RegraDeNegocioException(campo + " é obrigatório");
        }
        return valor.trim();
    }

    public static String textoOuVazio(String valor) {
        return valor == null ? "" : valor.trim();
    }

    public static String padrao(String valor, String regex, String mensagem) {
        if (valor == null || !valor.matches(regex)) {
            throw new RegraDeNegocioException(mensagem);
        }
        return valor;
    }

    public static BigDecimal positivo(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() <= 0) {
            throw new RegraDeNegocioException(campo + " deve ser maior que zero");
        }
        return valor;
    }

    public static BigDecimal naoNegativo(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0) {
            throw new RegraDeNegocioException(campo + " não pode ser negativo");
        }
        return valor;
    }

    public static int inteiroPositivo(Integer valor, String campo) {
        if (valor == null || valor <= 0) {
            throw new RegraDeNegocioException(campo + " deve ser maior que zero");
        }
        return valor;
    }

    private Validacoes() {
    }
}
