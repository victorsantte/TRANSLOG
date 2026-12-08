package com.translog.rastreabilidade.infrastructure.mongo;

import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.translog.rastreabilidade.domain.PosicaoViagem;

public interface PosicaoViagemRepository extends MongoRepository<PosicaoViagem, String> {

    List<PosicaoViagem> findByIdViagemOrderByCapturadoEmAsc(UUID idViagem);
}
