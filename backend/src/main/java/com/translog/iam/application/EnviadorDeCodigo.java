package com.translog.iam.application;

/** Entrega do código de redefinição de senha ao usuário (nesta versão, apenas log; sem SMTP). */
public interface EnviadorDeCodigo {

    void enviar(String email, String codigo);
}
