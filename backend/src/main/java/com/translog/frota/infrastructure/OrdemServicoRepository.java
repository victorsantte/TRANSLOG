package com.translog.frota.infrastructure;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.frota.domain.OrdemServico;
import com.translog.frota.domain.StatusOrdemServico;

public interface OrdemServicoRepository extends JpaRepository<OrdemServico, Long> {

    List<OrdemServico> findByVeiculoIdAndStatusIn(Long idVeiculo, Collection<StatusOrdemServico> status);

    boolean existsByVeiculoIdAndStatusIn(Long idVeiculo, Collection<StatusOrdemServico> status);

    boolean existsByVeiculoIdAndStatusInAndIdNot(Long idVeiculo, Collection<StatusOrdemServico> status, Long id);
}
