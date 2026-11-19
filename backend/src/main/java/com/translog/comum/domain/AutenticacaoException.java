package com.translog.comum.domain;

/** Credencial ausente, inválida ou expirada (HTTP 401). */
public class AutenticacaoException extends RuntimeException {

    public AutenticacaoException(String mensagem) {
        super(mensagem);
    }
}
