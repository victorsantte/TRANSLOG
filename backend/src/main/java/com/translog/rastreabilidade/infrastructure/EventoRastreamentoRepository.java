package com.translog.rastreabilidade.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.translog.rastreabilidade.domain.EventoRastreamento;

public interface EventoRastreamentoRepository extends JpaRepository<EventoRastreamento, Long> {

    List<EventoRastreamento> findByIdPedidoOrderByDataEventoAscIdAsc(Long idPedido);
}
