package com.translog.iam.application;

import java.util.Optional;

import com.translog.comum.domain.AutenticacaoException;
import com.translog.iam.domain.UsuarioAutenticado;

/** Acesso ao usuário e ao IP da requisição corrente. */
public interface UsuarioAtual {

    Optional<UsuarioAutenticado> autenticado();

    String ipOrigem();

    default UsuarioAutenticado exigir() {
        return autenticado().orElseThrow(() -> new AutenticacaoException("Autenticação necessária"));
    }
}
