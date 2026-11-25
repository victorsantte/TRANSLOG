# Matriz de ações

Linhas das telas do núcleo. Cada frame declara quantas instâncias interativas o Figma mostra.

## Login

Figma: 2 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-LOGIN-ENTRAR | Login | Entrar | Todos | POST /api/v1/auth/login | pública | funciona | e2e/percurso.spec.ts |
| TL-LOGIN-ESQUECI | Login (erro) | Esqueci minha senha | Todos | POST /api/v1/auth/senha/solicitar-redefinicao | pública | funciona | e2e/acesso.spec.ts |

## Sem permissão

Figma: 1 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-SEM-PERMISSAO-VOLTAR | Sem permissão | Voltar | Todos | — | autenticado | navega | e2e/botoes.spec.ts |

## Erro

Figma: 0 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-ERRO-TENTAR | Erro | Tentar de novo | Todos | — | autenticado | navega | e2e/botoes.spec.ts |

## Início

Figma: 0 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-INICIO-CONSTRUCAO | Início | Em construção | Operacional | — | autenticado | em construção | src/testes/viagens.test.ts |

## Shell

Figma: 3 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-SHELL-SINO | Barra superior | Sino com contador, sem central | Todos | GET /api/v1/notificacoes/nao-lidas | NOTIFICACAO_CONSULTAR | mostra contador | e2e/percurso.spec.ts |
| TL-SHELL-MINHA-CONTA | Barra superior | Minha conta | Todos | GET /api/v1/me | autenticado | funciona | e2e/acesso.spec.ts |
| TL-SHELL-SAIR | Barra superior | Sair | Todos | — | autenticado | encerra sessão | e2e/percurso.spec.ts |

Esqueci minha senha abre a recuperação. O código de redefinição sai só no log do servidor, então o e2e cobre o erro de código inválido e a navegação, não a troca completa. Minha conta edita e-mail e telefone. Nome e perfil ficam só leitura porque PUT /me/contato não os aceita. A ajuda da senha diz só o tamanho de 8 a 72 caracteres.

## Viagens

Figma: 2 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-VIAGENS-LISTA | Viagens (consulta) | Lista | Diretoria, Financeiro, Gestão, Operacional, Motorista | GET /api/v1/viagens | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | funciona | e2e/percurso.spec.ts |
| TL-VIAGENS-PAGINA | Viagens (consulta) | Paginação | Diretoria, Financeiro, Gestão, Operacional, Motorista | GET /api/v1/viagens | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | funciona | e2e/percurso.spec.ts |

Administração não tem a permissão. O 403 da lista abre Sem permissão. O motorista recebe só as viagens dele; sem vínculo, a lista fica vazia.

## Minha viagem

Figma: 4 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-MVIAGEM-VER | Minha viagem | Viagem atual | Motorista | GET /api/v1/motorista/minha-viagem | OCORRENCIA_REGISTRAR | funciona | e2e/motorista.spec.ts |
| TL-MVIAGEM-INICIAR | Minha viagem | Iniciar viagem | Motorista | POST /api/v1/viagens/{id}/iniciar | VIAGEM_GERENCIAR | desabilitado | src/testes/minhaViagem.test.tsx |
| TL-MVIAGEM-ENTREGAR | Entrega — Confirmar | Confirmar entrega | Motorista | POST /api/v1/motorista/minha-viagem/pedidos/{pedidoId}/entregar | OCORRENCIA_REGISTRAR | funciona | e2e/motorista.spec.ts |
| TL-MVIAGEM-PROBLEMA | Registrar problema | Registrar problema | Motorista | POST /api/v1/pedidos/{pedidoId}/ocorrencias | OCORRENCIA_REGISTRAR | funciona | e2e/motorista.spec.ts |
| TL-SESSAO-RELOGIN | Minha viagem | Entrar de novo | Todos | — | autenticado | relogin | e2e/motorista.spec.ts |

Iniciar fica visível e desabilitado: o endpoint existe, mas exige VIAGEM_GERENCIAR, que só o Operacional tem. Não há refresh token. Perto do fim das 8 horas o botão Entrar de novo apaga a sessão.

## Dashboard

Figma: 0 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-DASH-VER | Dashboard | Indicadores | Gestão, Diretoria | GET /api/v1/dashboard | DASHBOARD_VISUALIZAR | funciona | e2e/acesso.spec.ts |

Rentabilidade por rota só aparece para quem tem RELATORIO_FINANCEIRO e só se o payload trouxer a chave. Gestão não vê.

## Início

Figma: 0 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-INICIO-STATUS | Início | Viagens por status | Operacional | GET /api/v1/viagens | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | funciona | e2e/acesso.spec.ts |

O início não chama GET /dashboard. A contagem usa page.totalElements.

## Notificações

Figma: 1 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-NOTIF-LIDA | Notificações | Marcar como lida | Todos | POST /api/v1/notificacoes/{id}/lida | NOTIFICACAO_CONSULTAR | funciona | e2e/acesso.spec.ts |

## Minha conta

Figma: 2 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-CONTA-CONTATO | Minha conta | Salvar contato | Todos | PUT /api/v1/me/contato | autenticado | funciona | e2e/acesso.spec.ts |
| TL-CONTA-SENHA | Minha conta | Alterar senha | Todos | PUT /api/v1/me/senha | autenticado | funciona | e2e/acesso.spec.ts |
