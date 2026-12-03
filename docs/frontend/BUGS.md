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

BUG-06 só passa hoje porque o motorista `Motorista E2E SLA` já existe no banco local, deixado por uma execução anterior de sla.spec.ts; rodar `npx playwright test fiscal.spec.ts` sozinho em banco limpo deve falhar na linha 40.

BUG-02 está em `4cd2ec1`, o mesmo commit do comprovante. Os dois ficaram juntos porque o `git add` usou o caminho `MontarViagem*`, que não existe.
