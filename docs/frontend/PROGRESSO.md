# Progresso

| Etapa | Estado        | Nota                                                                                                                                 |
| ----- | ------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| F0    | descoberta    | Documentos desta pasta. Tag `front-F0-ok`.                                                                                           |
| F1    | fundação      | Scaffold, tokens, 37 sets e a barra lateral. Página `/_dev/componentes` só em dev.                                                   |
| F2    | núcleo        | Sessão por `GET /me`, token em sessionStorage (some ao fechar a aba; XSS na aba ainda lê), menu dos 7 perfis, diagnóstico só em dev. |
| F3    | esqueleto     | Login real com faixa crítica, shell de 264×72, lista de viagens em consulta e percurso dos 7 perfis.                                 |
| F4    | motorista     | Minha viagem pelo JWT, ações da API, sessão de 8 h sem refresh e diagnóstico no mobile. A entrega completa ficou para a F11 local. |
| F11   | concluída, com ressalvas | Conclusão da F4 do plano original, renumerada F11 para a cobertura. Entrega e problema em dois passos, com a faixa da foto do problema. O mapa sem coordenada continua de fora. Decisão de produto: telefone do destinatário não é exibido ao motorista, por LGPD (minimização de dados, PERMISSOES.md:190). Fechado. |
| F5    | acesso        | Recuperação de senha, dashboards, início do operacional, notificações e minha conta.                                                 |
| F6    | administração | Usuários, auditoria, clientes, contratos e tabelas de frete.                                                                         |
| F7    | frota         | Veículos, manutenção, motoristas, jornada e a visão do próprio motorista.                                                            |
| F8    | operação      | Pedidos, pedido em rota, armazém, lotes, movimentação e avarias.                                                                     |
| F9    | concluída, com ressalvas | Faturamento, lançamentos, liquidação e relatório da sessão. Nova fatura bloqueada: sem POST /faturamentos no contrato. Dias de atraso bloqueado: sem dataVencimento em FaturamentoView nem ItemFaturamentoView. Ambos exigem schema novo no backend.                            |
| F10   | concluída, com ressalvas | Viagens: montar, detalhe, iniciar/finalizar/cancelar e custos. Mapa de percurso bloqueado porque EventoView não expõe coordenada (backend); o front não inventa ponto. Frames Nova/Cancelada não existem no Figma — Cancelada é status, não frame. Finalizar cria faturamento e lançamento a receber; não há DELETE (faturamento só cancela, lançamento só liquida), então o dado "Motorista E2E Viagem" fica no banco local e é limpo apagando o banco de dev. Tag `front-F10-ok`. |
| F12   | concluída     | SLA e ocorrências: cards da página, busca, trilha e miniaturas. Tag `front-F12-ok` (`8ff7d73`).                                       |
| F13   | concluída     | Bloco fiscal: espelho fiscal (geração, checklist de bloqueio 422, versionamento, regeneração e PDF), documentos fiscais com chave de 44 dígitos, CIOT e vale-pedágio. Tag `front-F13-ok` (`ba568d4`). |
| Rastreabilidade GPS | concluída, com ressalva | Backend em 7 commits (`bad47e0`, `8f6a1e4`, `7f40d02`, `9eed29b`, `d7bb6eb`, `653389b`, `0ae53d8`) + E2E. Ressalva: `PosicaoViagemRepositoryTest` e `PosicaoViagemIntegracaoTest` (Testcontainers) não reverificados nesta sessão — sandbox sem acesso de Docker via JVM (`/var/run/docker.sock`). O caminho real está coberto indiretamente por `e2e/entrega.spec.ts` contra backend + Mongo reais. |

`npm run verificar` cobre lint, formatação, typecheck, testes e build.

Achado de processo, registrado na 5.6 e fora do escopo dela: `verificar` não roda
`gerar:api`, então `schema.d.ts` pode ficar defasado do `openapi.yaml` sem que o
pipeline acuse — o tipo continua compilando porque nada o compara com o contrato.
Item separado proposto: um `check:api` que gere o schema em memória, passe
`prettier` (a saída crua do gerador não segue o estilo do repo) e falhe se divergir,
rodando antes do `typecheck`.

Scripts que existem e não ficam verdes porque ainda não cobrem o caso:

| Script                  | O que não cobriu                                                  |
| ----------------------- | ----------------------------------------------------------------- |
| `check:tokens`          | compara o CSS com `TOKENS.md` e a escala de padding, margin e gap |
| `check:figma-cobertura` | confere os 37 sets e, com `--etapa F2`, os frames marcados F2     |

## Regras de negócio confirmadas via E2E

| RN    | Onde foi provada          | O que o E2E mostrou                                                                                                                                                                                                 |
| ----- | ------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| RN-14 | `e2e/jornada-mestra.spec.ts` | `POST /viagens/{id}/iniciar` exige MDF-e e CT-e já registrados na viagem; sem eles responde 422 (`A viagem só pode iniciar com CT-e e MDF-e registrados (RN-14)`). A mensagem lista a pendência por documento e por pedido. |
| RN-15 | `e2e/entrega.spec.ts` | `GET` e `POST /motorista/viagens/{viagemId}/posicoes` de viagem de outro motorista respondem 403, e a trilha do dono permanece intacta. |

RN-14 confirmada: POST /viagens/{id}/iniciar exige documentos fiscais (MDF-e e
CT-e) já registrados na viagem — sem eles, 422. Descoberto empiricamente na
jornada-mestra.spec.ts, não documentado em openapi.yaml nem no Figma como
pré-condição. Ordem real do fluxo: montar viagem → registrar fiscal (Financeiro)
→ iniciar (Operacional).

Ressalva sobre "não documentado em openapi.yaml": o `summary` da operação
(`docs/api/openapi.yaml:1054`) cita "(RN-07, RN-14)", mas só declara `200` — não
há `422` na resposta nem a pré-condição em texto legível. No Figma não há
pré-condição equivalente. Origem no código: `RegrasDeInicio.java:27` e
`ViagemService.java:198` (flag `translog.fiscal.exigir-antes-de-iniciar`, padrão
`true`).

## RN-15

Motorista só acessa a trilha de GPS da própria viagem; `GET` ou `POST` sobre
viagem de outro motorista retorna 403. Confirmada via `e2e/entrega.spec.ts`,
que também verifica que a trilha do dono permanece intacta após a tentativa
alheia.
