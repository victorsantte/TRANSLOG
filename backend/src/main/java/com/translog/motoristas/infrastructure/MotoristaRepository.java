package com.translog.motoristas.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.motoristas.domain.Motorista;

public interface MotoristaRepository extends JpaRepository<Motorista, Long> {

    Optional<Motorista> findByPublicId(UUID publicId);

    Optional<Motorista> findByIdUsuario(Long idUsuario);

    List<Motorista> findByAtivoTrue();

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, Long id);

    boolean existsByIdUsuario(Long idUsuario);

    boolean existsByIdUsuarioAndIdNot(Long idUsuario, Long id);

    @org.springframework.data.jpa.repository.Query("select m.idUsuario from Motorista m")
    java.util.Set<Long> idsVinculados();
}
