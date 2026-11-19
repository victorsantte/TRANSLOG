package com.translog.rastreabilidade.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.rastreabilidade.domain.Ocorrencia;

public interface OcorrenciaRepository extends JpaRepository<Ocorrencia, Long> {

    List<Ocorrencia> findByIdPedidoOrderByIdAsc(Long idPedido);

    List<Ocorrencia> findByIdViagemOrderByIdAsc(Long idViagem);
}
