# Bugs

Débito conhecido do front. Não é lacuna de API nem divergência de frame. Baixo risco fica registrado para revisão futura, sem correção agora. O BUG-01 é inalcançável na UI normal: o `required` do HTML bloqueia o envio antes.

| ID      | Frame                                   | Perfil    | Causa classificada                                              | Teste de regressão                                      | Arquivos alterados                          |
| ------- | --------------------------------------- | --------- | --------------------------------------------------------------- | ------------------------------------------------------- | ------------------------------------------- |
| BUG-01  | Registrar problema (92:1896) | Motorista | front confunde erro de validação do servidor com falha de rede | e2e/entrega.spec.ts, comprovante com nome e documento vazios | frontend/src/paginas/MinhaViagemPainel.tsx |
| BUG-02  | Montar viagem (76:3165, 76:3322, 76:3501) | Operacional | três estados próprios foram tratados como o 422 genérico do POST | src/testes/montarViagem.test.tsx | 4cd2ec1: frontend/src/paginas/Viagem.tsx, frontend/src/paginas/regrasMontagem.ts |

| BUG-03  | Montar viagem — Excedido e Incompatibilidade (76:3322, 76:3501) | Operacional | motivo de bloqueio de Criar viagem é só visual, sem aria-describedby ligando a faixa ao botão | nenhum | frontend/src/paginas/Viagem.tsx |
| BUG-04  | Motorista — Visão do próprio (63:3770) | Motorista | CPF, vínculo e status já vinham em GET /motoristas/meu e a tela só mostrava nome e chip | src/testes/meusDados.test.tsx | frontend/src/paginas/Motoristas.tsx |
| BUG-05  | Montar viagem (76:3165) | Operacional | ABERTO, não investigado a fundo: overflow horizontal em 390px (scrollWidth 505 vs clientWidth 390), presente antes de qualquer seleção de estado, não causado pela faixa Atenção | nenhum | nenhum — só constatado durante a verificação visual da linha 28 de DIVERGENCIAS_FIGMA.md |
| BUG-06  | n/a — e2e/fiscal.spec.ts | n/a — infra de teste | fiscal.spec.ts:40 exige o motorista `Motorista E2E SLA`, que só sla.spec.ts:76 cria; não é dependência de agendamento: playwright.config.ts fixa `workers: 1` e não usa `fullyParallel`, então a ordem é alfabética e fiscal roda ANTES de sla — em banco limpo a falha é determinística, não intermitente | nenhum | nenhum — só constatado |

| BUG-07  | n/a — Armazem.tsx (avarias) | Operacional | N+1: refetch de `GET /pedidos` (size 100) dispara um `GET /pedidos/{id}/avarias` por pedido do CD, sem paginação da segunda chamada; tempo cresce linearmente com o número de pedidos do CD | e2e/jornada-mestra.spec.ts:399-401 (timeout de 15 s só nessa asserção) | nenhum — só constatado |

| BUG-08  | n/a — Pedidos.tsx (combo de clientes) | Operacional | combo carrega só os 100 primeiros clientes de `GET /clientes`, sem busca nem paginação; mitigado no teste com `sort: ['id,desc']` (o mais recente sempre cai na primeira página), mas cliente fora dos 100 mais recentes fica inacessível na tela | e2e/jornada-mestra.spec.ts:306 (`selectOption` do cliente novo) | frontend/src/paginas/Pedidos.tsx |

| BUG-09  | n/a — Armazem.tsx (combo de posições) | Operacional | combo "Posição de destino" pede só a página 0 de `GET /centros-distribuicao/{id}/posicoes` com `size: 100`, mas o backend limita a 20, e sem ordenação a posição recém-criada caía fora; `operacao.spec.ts:80` falhava de forma determinística. Mitigado com `sort: ['id,desc']`; posição fora das 20 mais recentes continua inacessível no combo | e2e/operacao.spec.ts:80 | frontend/src/paginas/Armazem.tsx |

BUG: Armazem.tsx (~422-441) refaz GET /pedidos (size: 100) e, a cada refetch após
registrar avaria, dispara 1 GET /pedidos/{id}/avarias por pedido retornado — padrão
N+1, sem paralelização nem paginação da segunda chamada. Tempo de resposta cresce
linearmente com o número de pedidos do CD. Causou timeout real (>5s) em
e2e/jornada-mestra.spec.ts:397 após o CD acumular pedidos de execuções anteriores.
Risco: degradação perceptível em produção conforme o CD cresce, não é só
flakiness de teste.

Constatado no código: as chamadas da segunda etapa saem em `Promise.all`
(Armazem.tsx:427), então já são paralelas; o que não existe é paginação/filtro por CD
no servidor — o `filter(item.idCd === idCd)` é feito no cliente depois de paginar os
100 pedidos mais recentes (Armazem.tsx:426).

BUG-08: Combo de clientes em Pedidos.tsx (linhas 63, 240) carrega só os primeiros
100 registros via GET /clientes, sem campo de busca nem paginação adicional.
Mitigado para fins de teste com sort: ['id,desc'] (cliente mais recente sempre na
primeira página), mas o problema de fundo persiste: qualquer cliente fora dos 100
mais recentes fica inacessível pelo combo. Risco real em produção conforme a base
de clientes cresce.

BUG-06 só passa hoje porque o motorista `Motorista E2E SLA` já existe no banco local, deixado por uma execução anterior de sla.spec.ts; rodar `npx playwright test fiscal.spec.ts` sozinho em banco limpo deve falhar na linha 40.

BUG-02 está em `4cd2ec1`, o mesmo commit do comprovante. Os dois ficaram juntos porque o `git add` usou o caminho `MontarViagem*`, que não existe.
