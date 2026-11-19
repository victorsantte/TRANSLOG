package com.translog.frota.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.frota.domain.StatusVeiculo;
import com.translog.frota.domain.Veiculo;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long> {

    Optional<Veiculo> findByPublicId(UUID publicId);

    List<Veiculo> findByStatus(StatusVeiculo status);

    boolean existsByPlaca(String placa);

    boolean existsByPlacaAndIdNot(String placa, Long id);

    boolean existsByRenavam(String renavam);

    boolean existsByRenavamAndIdNot(String renavam, Long id);

    boolean existsByChassi(String chassi);

    boolean existsByChassiAndIdNot(String chassi, Long id);
}
