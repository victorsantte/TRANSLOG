package com.translog.iam.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.iam.domain.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @Query("select u.id from Usuario u where u.ativo = true and u.perfil.id in :ids")
    List<Long> idsAtivosDosPerfis(@Param("ids") Collection<Long> ids);

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<Usuario> findByAtivoTrueAndPerfilNomeOrderByNomeAsc(String nome);
}
