package com.translog.rastreabilidade.infrastructure.mongo;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.bson.UuidRepresentation;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.repository.support.MongoRepositoryFactory;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;

import com.translog.rastreabilidade.domain.PosicaoViagem;

/** Repositório Mongo contra um MongoDB real (Testcontainers); sem contexto Spring, só o template e o repositório. */
@Testcontainers
class PosicaoViagemRepositoryTest {

    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

    private static MongoClient cliente;

    private static final String BANCO = "translog";

    private static PosicaoViagemRepository repositorio;

    @BeforeAll
    static void preparar() {
        // Mesmo efeito de spring.mongodb.representation.uuid: standard (application-dev.yml): sem contexto
        // Spring aqui, a representação vem das MongoClientSettings usadas para abrir o cliente.
        cliente = MongoClients.create(MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(MONGO.getConnectionString()))
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .build());
        MongoTemplate template = new MongoTemplate(cliente, BANCO);
        repositorio = new MongoRepositoryFactory(template).getRepository(PosicaoViagemRepository.class);
    }

    @AfterAll
    static void fechar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    @Test
    void devolveAsTresPosicoesDaViagemEmOrdemCronologica() {
        UUID idViagem = UUID.randomUUID();
        UUID idMotorista = UUID.randomUUID();
        Instant base = Instant.parse("2026-12-07T10:00:00Z");

        PosicaoViagem primeira = new PosicaoViagem(idViagem, idMotorista, -8.05, -34.88, base, base.plusSeconds(1));
        PosicaoViagem segunda = new PosicaoViagem(idViagem, idMotorista, -8.06, -34.89, base.plusSeconds(60),
                base.plusSeconds(61));
        PosicaoViagem terceira = new PosicaoViagem(idViagem, idMotorista, -8.07, -34.90, base.plusSeconds(120),
                base.plusSeconds(121));

        repositorio.save(segunda);
        repositorio.save(terceira);
        repositorio.save(primeira);

        assertThat(repositorio.findByIdViagemOrderByCapturadoEmAsc(idViagem))
                .extracting(PosicaoViagem::getCapturadoEm)
                .containsExactly(primeira.getCapturadoEm(), segunda.getCapturadoEm(), terceira.getCapturadoEm());
    }

    @Test
    void viagemSemPosicoesDevolveListaVazia() {
        assertThat(repositorio.findByIdViagemOrderByCapturadoEmAsc(UUID.randomUUID())).isNotNull().isEmpty();
    }
}
