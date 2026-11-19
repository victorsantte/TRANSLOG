package com.translog.iam.application;

import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.iam.infrastructure.UsuarioRepository;
import com.translog.notificacoes.application.UsuariosDoPerfil;

@Service
@Transactional(readOnly = true)
public class UsuariosDoPerfilAdaptador implements UsuariosDoPerfil {

    private final UsuarioRepository usuarios;

    public UsuariosDoPerfilAdaptador(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @Override
    public List<Long> ativos(Collection<Long> idsPerfis) {
        if (idsPerfis.isEmpty()) {
            return List.of();
        }
        return usuarios.idsAtivosDosPerfis(idsPerfis);
    }
}
