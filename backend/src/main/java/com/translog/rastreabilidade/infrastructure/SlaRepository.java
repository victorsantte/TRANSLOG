package com.translog.rastreabilidade.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.rastreabilidade.domain.SlaPedido;
import com.translog.rastreabilidade.domain.StatusSla;

import jakarta.persistence.LockModeType;

/** As leituras que alteram o SLA travam a linha: a rotina de recálculo e a entrega nunca se atropelam. */
public interface SlaRepository extends JpaRepository<SlaPedido, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SlaPedido> findByIdPedido(Long idPedido);

    /** Leitura sem trava, para as consultas. */
    @Query("select s from SlaPedido s where s.idPedido = :idPedido")
    Optional<SlaPedido> consultarPorPedido(@Param("idPedido") Long idPedido);

    @Query("select s from SlaPedido s where s.idPedido in :ids")
    List<SlaPedido> consultarPorPedidos(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<SlaPedido> findByStatusInOrderByIdAsc(Collection<StatusSla> status);
}
