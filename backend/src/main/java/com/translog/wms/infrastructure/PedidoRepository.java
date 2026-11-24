package com.translog.wms.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.wms.domain.PedidoTransporte;

import jakarta.persistence.LockModeType;

public interface PedidoRepository extends JpaRepository<PedidoTransporte, Long>,
        JpaSpecificationExecutor<PedidoTransporte> {

    Optional<PedidoTransporte> findByPublicId(UUID publicId);

    boolean existsByNumeroPedido(String numeroPedido);

    /** Trava os pedidos (em ordem de id, para evitar deadlock) enquanto a viagem é montada. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PedidoTransporte p where p.publicId in :ids order by p.id")
    List<PedidoTransporte> bloquearPorPublicId(@Param("ids") Collection<UUID> ids);

    @Query("select p.id from PedidoTransporte p where p.idCliente = :idCliente")
    List<Long> idsDoCliente(@Param("idCliente") Long idCliente);

    /** Carrega pedidos com destino e destinatário em um JOIN FETCH (evita N+1 no minha-viagem). */
    @Query("select p from PedidoTransporte p join fetch p.destino join fetch p.destinatario where p.id in :ids")
    List<PedidoTransporte> findAllComDestinoEDestinatarioPorIds(@Param("ids") Collection<Long> ids);
}
