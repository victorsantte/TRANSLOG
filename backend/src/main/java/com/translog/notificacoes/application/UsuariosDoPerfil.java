package com.translog.notificacoes.application;

import java.util.Collection;
import java.util.List;

public interface UsuariosDoPerfil {

    List<Long> ativos(Collection<Long> idsPerfis);
}
