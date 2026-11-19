package com.translog.iam.application;

import com.translog.iam.domain.UsuarioAutenticado;

public interface EmissorDeToken {

    TokenEmitido emitir(UsuarioAutenticado usuario);

    record TokenEmitido(String valor, long expiraEmSegundos) {
    }
}
