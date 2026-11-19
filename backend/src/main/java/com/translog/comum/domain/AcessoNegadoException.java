package com.translog.comum.domain;

/** Usuário autenticado sem permissão (HTTP 403). */
public class AcessoNegadoException extends RuntimeException {

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
