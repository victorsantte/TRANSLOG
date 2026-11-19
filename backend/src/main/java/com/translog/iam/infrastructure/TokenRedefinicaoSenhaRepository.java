package com.translog.iam.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.iam.domain.TokenRedefinicaoSenha;
import com.translog.iam.domain.Usuario;

public interface TokenRedefinicaoSenhaRepository extends JpaRepository<TokenRedefinicaoSenha, Long> {

    List<TokenRedefinicaoSenha> findByUsuarioAndUtilizadoFalseOrderByIdDesc(Usuario usuario);
}
