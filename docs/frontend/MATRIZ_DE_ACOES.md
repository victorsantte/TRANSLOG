# Matriz de ações

Linhas das telas do núcleo. Cada frame declara quantas instâncias interativas o Figma mostra.

## Login

Figma: 1 instâncias interativas

| ID | Frame | Elemento | Perfis | Endpoint | Permissão | Estado | Teste |
|---|---|---|---|---|---|---|---|
| TL-LOGIN-ENTRAR | Login | Entrar | Todos | POST /api/v1/auth/login | pública | funciona | src/testes/menus.test.ts |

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
| TL-INICIO-CONSTRUCAO | Início | Em construção | Operacional | — | autenticado | em construção | src/testes/menus.test.ts |
