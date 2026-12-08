# TransLog

Plataforma de gestão de transportes e logística (TCC). Versão base funcional do backend.

- `backend/`: API Java 25 / Spring Boot 4.1.2, PostgreSQL 17, MongoDB 7, RabbitMQ 4 e Flyway.
- `frontend/`: Vite + React + TypeScript, com testes unitários (Vitest) e E2E (Playwright) em `frontend/e2e/`.
- `docs/`: especificação, decisões, incongruências, rastreabilidade dos requisitos e o OpenAPI em `docs/api/openapi.yaml`.

## Pré-requisitos

- JDK 25
- Docker, para o `docker compose` e para os testes (Testcontainers)

O backend em dev aceita CORS apenas de http://localhost:5173 e http://localhost:3000. Não use 127.0.0.1 para acessar o front em dev — a origem é tratada como diferente de localhost pelo navegador e o GET /me falha com erro de rede (não 401/403), causando sidebar vazia sem aviso claro até a correção do diagnóstico.

## Subir a infraestrutura

```bash
cd backend
docker compose up -d
```

Sobe PostgreSQL (`localhost:5433`, banco `translog`, usuário e senha `translog`), RabbitMQ (`localhost:5672`; painel em http://localhost:15672, usuário e senha `translog`) e MongoDB (localhost:27017, usuário e senha translog, authSource=admin). No Mac a porta publicada é 5433; dentro do contêiner o PostgreSQL continua na 5432.

Se a 5432 do seu Mac estiver livre, pode voltar para 5432 (o mapeamento em `backend/docker-compose.yml` e a URL em `backend/src/main/resources/application-dev.yml`).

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

## Subir o frontend

```bash
cd frontend
npm install
npm run dev
```

Vite sobe em http://localhost:5173 — a mesma origem já liberada no CORS do backend (ver aviso em "Pré-requisitos"). Por padrão a app aponta para http://localhost:8080 sem precisar de nenhuma variável de ambiente; para mudar, crie `frontend/.env` com `VITE_API_URL=<url>` (não há `.env.example` no repositório).

Testes:

```bash
cd frontend
npm run test       # unitários (Vitest)
npm run e2e        # E2E (Playwright, sobe o Vite automaticamente na 5173)
npm run verificar  # portão de qualidade: lint, format, typecheck, test e build
```

`npm run verificar` não executa `e2e` nem `gerar:api` — rode-os separadamente quando relevante.

## Usuários de demonstração

Só existem depois da primeira subida com o perfil `dev`. As senhas estão no comentário de `backend/src/main/resources/db/dev/V100__demonstracao.sql`. A matriz completa está em `docs/PERMISSOES.md`.

| E-mail | Perfil | O que faz |
|---|---|---|
| admin@translog.local | Administração | Usuários, auditoria, motoristas e jornada. Não vê viagens nem pedidos. |
| diretoria@translog.local | Diretoria | O que o Financeiro faz, mais consulta de viagens, auditoria e dashboard. Não lista pedidos. |
| financeiro@translog.local | Financeiro | Clientes, precificação, faturamento, fiscal, contas e relatórios. |
| gestao@translog.local | Gestão | Consulta viagens, gerencia pedidos e frota, dashboard e relatório operacional. |
| operacional@translog.local | Operacional | Pedidos, armazém, viagens, motoristas, jornada e ocorrências. |
| manutencao@translog.local | Manutenção | Frota e manutenção (oficina, ordens de serviço e peças). |
| motorista@translog.local | Motorista | Só as próprias viagens e o registro de ocorrências. Na demonstração, a viagem `VG-DEMO-1`. |
| motorista2@translog.local | Motorista | O mesmo perfil. Na demonstração não está em `VG-DEMO-1`, então a lista de viagens vem vazia. |

O código de recuperação de senha aparece no log da aplicação.

## Documentação da API

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI ao vivo: http://localhost:8080/v3/api-docs
- Cópia exportada: `docs/api/openapi.yaml`

No Swagger, entre com `POST /api/v1/auth/login` e use o `accessToken` no botão Authorize.
