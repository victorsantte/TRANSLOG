# TransLog

Plataforma de gestão de transportes e logística (TCC). Versão base funcional.

- `backend/`: API Java 25 / Spring Boot 4.1.2, PostgreSQL, RabbitMQ.
- `frontend/`: React (futuro).
- `docs/`: especificação (`translog-especificacao.md`), decisões (`DECISOES.md`), incongruências (`INCONGRUENCIAS.md`) e diagramas ER em `original/`.
- `.cursor/rules/translog.mdc`: convenções do projeto.

## Pré-requisitos

JDK 25 e Docker.

## Executar

```bash
cd backend
docker compose up -d   # se a porta 5432 estiver ocupada: POSTGRES_PORT=5433 docker compose up -d e SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/translog
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

- Swagger UI: http://localhost:8080/swagger-ui.html (liberado sem login; use o botão Authorize com o token de `POST /api/v1/auth/login`)
- RabbitMQ (painel): http://localhost:15672 (usuário e senha `translog`)

## Testes

```bash
cd backend
./mvnw verify
```

Os testes de integração usam Testcontainers (Docker em execução). O relatório de cobertura fica em `backend/target/site/jacoco/index.html`.

## Contextos de negócio (Etapa 4)

Clientes e tabelas de frete (`/api/v1/clientes`), frota e manutenção (`/api/v1/veiculos`, `/api/v1/ordens-servico`, `/api/v1/pecas`) e motoristas (`/api/v1/motoristas`, `/api/v1/regras-jornada`) estão no Swagger UI. A validação de documentos do veículo usa dados simulados (o último dígito do RENAVAM escolhe o cenário). Duas rotinas diárias recalculam a situação dos documentos e o status dos planos; o horário se muda com `translog.rotinas.recalculo-diario-cron`. As premissas ficam em `docs/DECISOES.md`.

## WMS e viagens (Etapa 5)

Armazém, pedidos, lotes e avarias (`/api/v1/centros-distribuicao`, `/api/v1/pedidos`, `/api/v1/lotes`, `/api/v1/avarias`) e viagens com roteiro (`/api/v1/viagens`) estão no Swagger UI. A exigência de CT-e e MDF-e para iniciar a viagem fica desligada em `translog.fiscal.exigir-antes-de-iniciar=false` até a Etapa 7. As premissas (compatibilidade de cargas, roteiro por vizinho mais próximo) ficam em `docs/DECISOES.md`.

## Autenticação (dev)

No perfil `dev` o administrador inicial é `admin@translog.local` / `Admin@12345`. Defina `TRANSLOG_JWT_SECRET` (mínimo 32 bytes) fora do desenvolvimento. O código de recuperação de senha aparece no log da aplicação.

## Rastreabilidade (Etapa 6)

Linha do tempo do pedido, ocorrências de entrega com comprovantes, SLA e o fluxo enxuto do motorista (`/api/v1/pedidos/{id}/rastreamento`, `/ocorrencias`, `/sla`, `/api/v1/motorista/minha-viagem`) estão no Swagger UI. A rotina de SLA roda a cada 5 minutos (`translog.rotinas.sla-cron`). As premissas (início do relógio do SLA, coordenadas omitidas, idempotência) ficam em `docs/DECISOES.md`.
