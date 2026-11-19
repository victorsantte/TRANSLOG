# TransLog

Plataforma de gestão de transportes e logística (TCC). Versão base funcional do backend.

- `backend/`: API Java 25 / Spring Boot 4.1.2, PostgreSQL 17, RabbitMQ 4 e Flyway.
- `frontend/`: ainda não existe (NF-05, NF-06 e NF-07).
- `docs/`: especificação, decisões, incongruências, rastreabilidade dos requisitos e o OpenAPI em `docs/api/openapi.yaml`.

## Pré-requisitos

- JDK 25
- Docker, para o `docker compose` e para os testes (Testcontainers)

## Subir a infraestrutura

```bash
cd backend
docker compose up -d
```

Sobe PostgreSQL (`localhost:5432`, banco `translog`, usuário e senha `translog`) e RabbitMQ (`localhost:5672`; painel em http://localhost:15672, usuário e senha `translog`).

Se a porta 5432 já estiver ocupada:

```bash
POSTGRES_PORT=5433 docker compose up -d
```

e exporte `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/translog` antes de iniciar a API.

## Migrations e dados de demonstração

O Flyway aplica `backend/src/main/resources/db/migration` na subida da API. Não há comando separado.

O perfil `dev` também aplica `backend/src/main/resources/db/dev` (um usuário por perfil, um cliente com contrato e frete, dois veículos, dois motoristas, dois pedidos e uma viagem em rota). Os testes não usam esse perfil.

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Fora do desenvolvimento, defina `TRANSLOG_JWT_SECRET` com no mínimo 32 caracteres.

## Testes

```bash
cd backend
./mvnw verify
```

Exige Docker em execução. O `verify` falha se a cobertura de linhas ou de ramos de qualquer pacote `com.translog.*.domain` ficar abaixo de 100%. O relatório fica em `backend/target/site/jacoco/index.html`.

## Usuários de demonstração

Só existem depois da primeira subida com o perfil `dev`.

| E-mail | Senha | Perfil |
|---|---|---|
| admin@translog.local | Admin@12345 | Administração |
| diretoria@translog.local | Demo@12345 | Diretoria |
| financeiro@translog.local | Demo@12345 | Financeiro |
| gestao@translog.local | Demo@12345 | Gestão |
| operacional@translog.local | Demo@12345 | Operacional |
| manutencao@translog.local | Demo@12345 | Manutenção |
| motorista@translog.local | Demo@12345 | Motorista |
| motorista2@translog.local | Demo@12345 | Motorista |

O código de recuperação de senha aparece no log da aplicação.

## Documentação da API

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI ao vivo: http://localhost:8080/v3/api-docs
- Cópia exportada: `docs/api/openapi.yaml`

No Swagger, entre com `POST /api/v1/auth/login` e use o `accessToken` no botão Authorize.
