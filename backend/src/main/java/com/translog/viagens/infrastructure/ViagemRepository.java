package com.translog.viagens.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.viagens.domain.StatusViagem;
import com.translog.viagens.domain.Viagem;

public interface ViagemRepository extends JpaRepository<Viagem, Long>, JpaSpecificationExecutor<Viagem> {

    Optional<Viagem> findByPublicId(UUID publicId);

    boolean existsByCodigoViagem(String codigoViagem);

    boolean existsByIdVeiculoAndStatusIn(Long idVeiculo, Collection<StatusViagem> status);

    boolean existsByIdMotoristaAndStatusIn(Long idMotorista, Collection<StatusViagem> status);

    Optional<Viagem> findByIdMotoristaAndStatusIn(Long idMotorista, Collection<StatusViagem> status);

    @Query("select v.id from Viagem v where v.publicId = :publicId")
    Optional<Long> idPorPublicId(@Param("publicId") UUID publicId);

    @Query("select v from Viagem v join v.vinculos vp where vp.idPedido = :idPedido and vp.ativo = true")
    Optional<Viagem> findDoPedido(@Param("idPedido") Long idPedido);

    @Query("select distinct vp.viagem.id from VinculoPedido vp where vp.ativo = true and vp.idPedido in :ids")
    List<Long> idsDeViagensComPedidos(@Param("ids") Collection<Long> ids);
}
