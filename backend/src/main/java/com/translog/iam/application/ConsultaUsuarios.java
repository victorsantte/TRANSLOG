package com.translog.iam.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.infrastructure.UsuarioRepository;

/** Consulta de usuários para outros contextos (que não acessam o repositório do IAM). */
@Service
@Transactional(readOnly = true)
public class ConsultaUsuarios {

    private final UsuarioRepository usuarios;

    public ConsultaUsuarios(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    /** Garante que o usuário existe e está ativo, para ser vinculado a um motorista. */
    public void exigirAtivo(Long idUsuario) {
        var usuario = usuarios.findById(idUsuario)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
        if (!usuario.isAtivo()) {
            throw new RegraDeNegocioException("O usuário vinculado está inativo");
        }
    }
}
