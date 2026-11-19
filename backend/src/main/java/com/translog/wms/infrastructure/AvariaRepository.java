package com.translog.wms.infrastructure;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.wms.domain.Avaria;

public interface AvariaRepository extends JpaRepository<Avaria, Long> {

    List<Avaria> findByPedidoIdOrderByIdAsc(Long idPedido);

    @Query("select distinct a.pedido.id from Avaria a where a.status = com.translog.wms.domain.StatusAvaria.PENDENTE "
            + "and a.pedido.id in :ids")
    List<Long> pedidosComAvariaPendente(@Param("ids") Collection<Long> ids);
}
