# Plano do frontend — F0 descoberta

Branch `feat/frontend`. Nada de app foi criado. Backend, Figma e docs fora desta pasta não foram alterados.

## 1. Figma MCP — lido

Fonte: leitura só de leitura do arquivo `xtsdFi9X7hE5jM62bzRoMz` (TransLog-UI), sessão `762b2e80-ffe5-4f17-9fcd-ac0e9b675a10`. Nenhum nó foi editado. Code Connect não está publicado (`get_code_connect_map` devolveu `{}` no frame de prova).

O que o MCP lê:

- Estrutura: `get_metadata` (XML de frames e instâncias, sem código).
- Referência de layout: `get_design_context` devolve React com Tailwind e `className`. O texto da ferramenta manda converter para a stack do projeto e não instalar Tailwind. Variáveis vêm como `var(--nome, valor)`.
- Tokens resolvidos: `get_variable_defs` (nome → valor).
- Captura: `get_screenshot` (PNG; o lado maior cabe em até 65.536 px, padrão 1.024).
- Inspeção pontual: `use_figma` (`getNodeByIdAsync`). Devolve `fileKey`; não devolve versão nem data de modificação. A prova não mostrou cota nem rate limit.
- Também existem, e não foram o foco da prova: `get_comments`, `get_motion_context`, `get_figjam`, `search_design_system`, `get_libraries`, `whoami`, `download_assets`, `get_code_connect_suggestions`, `get_context_for_code_connect`, `list_file_shaders`.

Limites vistos no schema, não estourados na prova: `use_figma` até 50.000 caracteres de código; `get_design_context` pode devolver só metadados se a saída for grande, salvo `forceCode`.

Prova no frame `4:2789` (`Abas / Exemplo`, 320×40, página `01 Fundação`): três abas (Pedidos, Viagens, Ocorrências). Variáveis resolvidas: `texto/sobre-acao` `#ffffff`, `texto/primario` `#1b1916`, `acao/primaria` `#2a4fe8`, `borda/padrao` `#1b1916`, `superficie/card` `#ffffff`, `espacamento/16` `16`, `espacamento/8` `8`, `raio/6` `6`. Estilo `Rótulo mono`: Space Mono Bold 12/16. Sombra `Sombra dura botão 3/3`: offset (3, 3), radius 0.

Três frames do mapa conferidos pelo nome: `35:1523` Login (02, 1440×900), `76:1808` Viagens (06, 1440×900), `91:1837` Minha viagem (08, 390×844).

## 2. Front

Não existe pasta `frontend/`. O `README.md` diz que o frontend ainda não existe (NF-05, NF-06, NF-07). Não há `package.json`, gerenciador nem scripts. A decisão de “seguir o que há” não se aplica.

Node no ambiente: `v24.16.0`. npm: `11.13.0`.

## 3. Backend em dev

Evidência: `README.md`, `backend/docker-compose.yml`, `application.yml`, `application-dev.yml`.

- Infra: `cd backend && docker compose up -d`. PostgreSQL em `localhost:5433` (banco, usuário e senha `translog`). RabbitMQ em `localhost:5672`.
- API: `cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`. O perfil `dev` aplica `db/migration` e `db/dev`. Porta não está no YAML; o README publica Swagger e OpenAPI em `http://localhost:8080`.
- No fechamento, nada escutava a 8080. Subiu a infra com `docker compose up -d` e a API com o comando acima. Tomcat abriu a 8080 e `Started TranslogBackendApplication` em 7,7 s. Não há Actuator no `pom.xml`: `GET /actuator/health` responde 401 (o filtro de segurança), não um health. O equivalente que respondeu foi `GET /v3/api-docs` com 200.
- CORS no perfil `dev`: `http://localhost:5173` e `http://localhost:3000` (`ConfiguracaoWeb`, só `/api/**`). A origem padrão do Vite já está permitida. Proxy só faria falta se o dev server usar outra origem; não é preciso alterar o backend.

O backend em dev aceita CORS apenas de http://localhost:5173 e http://localhost:3000. Não use 127.0.0.1 para acessar o front em dev — a origem é tratada como diferente de localhost pelo navegador e o GET /me falha com erro de rede (não 401/403), causando sidebar vazia sem aviso claro até a correção do diagnóstico.

Seed `V100__demonstracao.sql` (senha no comentário da linha 1: admin `Admin@12345`; os demais `Demo@12345`) e `V101` (só janelas). Os 7 perfis têm usuário:

| Perfil | E-mail |
|---|---|
| Administração | admin@translog.local |
| Diretoria | diretoria@translog.local |
| Financeiro | financeiro@translog.local |
| Gestão | gestao@translog.local |
| Operacional | operacional@translog.local |
| Manutenção | manutencao@translog.local |
| Motorista | motorista@translog.local e motorista2@translog.local |

Nenhum perfil ficou sem usuário de demonstração. Nada foi criado no banco.

## 4. Autenticação

`POST /api/v1/auth/login` (`AuthController`, schema `LoginRequest`): corpo `{ "email", "senha" }`, os dois obrigatórios. Resposta 200 `LoginView`: `accessToken`, `tokenType` (`Bearer`), `expiresIn` (segundos), `perfil`, `permissoes`. `JwtEmissorDeToken` emite só access token; não há refresh. Fora do perfil `dev`, `jwt-expiracao-minutos` continua 60. No perfil `dev` o valor é 480 (`application-dev.yml`); o login do motorista devolveu `expiresIn` 28800 e o `exp` do JWT ficou 480 minutos depois do `iat`. Credencial inválida: 401, ProblemDetail.

`GET /api/v1/me` (`ContaView`): `usuario` (`id`, `nome`, `email`, `telefone`, `ativo`, `dataCriacao`, `perfil`, `setor`, `estabelecimentoIds`) e `permissoes` efetivas (`UsuarioService.minhaConta`). Não devolve `motoristaId`. O vínculo de motorista é `GET /api/v1/motoristas/meu`. Estabelecimentos também vão no JWT (`claim` `estabelecimentos`), junto com `permissoes`, `perfil` e `email`.

## 5. Convenções

- Paginação: `default-page-size` 20, `max-page-size` 100. Query `page`, `size`, `sort`. Corpo `content` + `page` (`size`, `number`, `totalElements`, `totalPages`).
- Erro: ProblemDetail (`TratadorDeErros`). 400 com mapa `erros`; 401 “Não autenticado”; 403 “Sem permissão para esta operação”; 404; 409; 422.
- Correlation id: nenhuma ocorrência no código Java.
- Upload: `multipart` até 10 MB por arquivo e 12 MB por request. Downloads binários: comprovante, evidência de avaria, arquivo de relatório, PDF do espelho.
- Datas da API em UTC; a tela mostra America/Recife. Moeda em real na UI.

## 6. OpenAPI e matriz

`docs/api/openapi.yaml` contra a tabela de endpoints de `docs/PERMISSOES.md`: 142 métodos presentes no YAML, 0 ausentes, 0 paths do YAML fora da matriz.

Com a API no ar, o mesmo YAML contra `GET /v3/api-docs`: 142 operações dos dois lados, nenhuma rota ou método só de um lado, nenhum `required` diferente, nenhum `enum` diferente. A única diferença de contrato: no YAML `EntregaDaViagem.endereco` aponta para `EnderecoEntregaView` (logradouro, número, complemento, bairro, cidade, UF, CEP). No documento ao vivo aponta para `EnderecoView`, que também tem `id`, `latitude`, `longitude` e `codigoIbge`. Nenhum dos dois schema marca campos como obrigatórios.

## 7. Telas e API

As 103 linhas do mapa estão em `FIGMA_INDEX.md`. A maioria das rotas tem o endpoint correspondente nessa matriz. Lacunas em `PENDENCIAS_API.md`. Onde faltar campo, a tela degrada; o backend não será alterado.

## Stack confirmada

Não há front para herdar. Stack confirmada: React, TypeScript, Vite, React Router, TanStack Query, `openapi-typescript` + `openapi-fetch`, Vitest + Testing Library, Playwright, sem biblioteca de UI. A referência do Figma é React com Tailwind; o front usa CSS variables e CSS Modules, sem Tailwind. Tokens vêm das variáveis do Figma; `docs/design/TOKENS.md` é espelho, não fonte.

## Riscos

- `GET /me` não traz `motoristaId`.
- `destinatario`, `endereco` e `janelaEntrega` não estão em `required` no schema da entrega.
- Custos, espelho, documentos, CIOT e vale-pedágio são por `viagemId`.
- O Figma da Minha viagem mostra 2 entregas; o seed tem 1. A segunda não tem endereço no seed.
- Não há correlation id para amarrar o “Tentar de novo” a um rastro do servidor.

## Etapas ajustadas

- F0: esta descoberta. Sem app e sem os scripts `verificar`, `e2e`, `visual`, `check:contrato`, `check:matriz`, `check:tokens`, `check:figma-cobertura`.
- F1: projeto Vite, cliente único gerado do YAML, login, 401, quatro estados, CSS variables e CSS Modules.
- F2: sessão a partir de `GET /me` (devolve `permissoes`), 403, constante da rota inicial. Operacional aponta para `/inicio`.
- F3 e F4: telas do índice cujo endpoint já existe, exceto a composição de `/inicio`.
- F5: `/inicio` deixa o texto "Em construção" e passa a compor `GET /viagens`, `GET /pedidos` e `GET /notificacoes`.

## Decisões da F0

1. O Operacional entra em `/inicio`, numa constante configurável. Até a F5 a página mostra "Em construção".
2. `/inicio` compõe `GET /api/v1/viagens`, `GET /api/v1/pedidos` e `GET /api/v1/notificacoes`. Contador só com `page.totalElements` de uma consulta filtrada por status. Os dois primeiros aceitam `status` e devolvem esse total (prova: `EM_ROTA` em viagens total 1; `EM_ROTA` e `AGUARDANDO_CONSOLIDACAO` em pedidos total 1 cada). Não se conta o tamanho de `content`.
3. SLA usa a página atual de `GET /pedidos` com tamanho 20 e, por linha, `GET /pedidos/{id}/sla`, no máximo 5 em paralelo, com cache. Os cards contam as linhas carregadas e dizem "nesta página". Listar SLA sem passar pedido a pedido fica como melhoria opcional.
4. O frame Relatórios (node 82:6850, página 07) desenha o formulário Gerar e uma lista de três relatórios anteriores com Baixar. `GET /api/v1/relatorios` respondeu 405, então a tela mostra só o relatório gerado na sessão, com nota. Divergência em `DIVERGENCIAS_FIGMA.md`.
5. Telefone do destinatário: omitido.
6. Stack da seção acima, confirmada. Referência do Figma em React + Tailwind; implementação em CSS variables e CSS Modules, sem Tailwind.
7. TTL no perfil `dev`: opção (i). `jwt-expiracao-minutos` 480 só em `application-dev.yml`. Evidência: `expiresIn` 28800 e `exp − iat` = 480 minutos. Refresh token fica para depois do MVP.
7. `GET /api/v1/motorista/minha-viagem` resolve a viagem pelo usuário do token (`AcessoDoMotorista.exigirMotoristaDoUsuario` chama `idPorUsuario`). O front não precisa de `motoristaId`. Prova: `motorista@translog.local` recebeu 200 com `codigo` `VG-DEMO-1` e `status` `EM_ROTA`; `motorista2@translog.local` recebeu 404, "Nenhuma viagem em andamento para o motorista".

## Armazenamento do token

O access token fica em `sessionStorage` (`frontend/src/api/sessao.ts`). Some ao fechar a aba. Um XSS na aba ainda lê o valor. Nunca entra em log.

## Sessão de 8 horas

Não existe `POST /api/v1/auth/refresh`. O perfil `dev` emite o access token por 480 minutos. O front lê o `exp` do JWT no cliente, sem validar a assinatura. Faltando 5 minutos ou menos, a casca mostra "Sua sessão acaba em breve" e o botão "Entrar de novo", que apaga o token e volta ao login. Se o `exp` já passou, o mesmo caminho ocorre sozinho. Um 401 da API também limpa a sessão. Não há renovação silenciosa.

## Diagnóstico no mobile

O painel continua no mobile, em dev. Abaixo de 768 px ele ocupa a largura da tela para o relatório poder ser copiado. Não há um segundo formato de dados: o relatório é o mesmo. Esconder o painel no telefone perderia o rastro justamente no fluxo do motorista.

## Decisões abertas

Nenhuma pendência bloqueia a F4. A opção (i) do TTL foi aplicada só no perfil `dev`.

Refresh token deixa de ser bloqueador. Vira melhoria futura, depois do MVP: não existe `POST /api/v1/auth/refresh`.
