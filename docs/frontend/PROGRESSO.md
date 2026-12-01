# Progresso

| Etapa | Estado        | Nota                                                                                                                                 |
| ----- | ------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| F0    | descoberta    | Documentos desta pasta. Tag `front-F0-ok`.                                                                                           |
| F1    | fundação      | Scaffold, tokens, 37 sets e a barra lateral. Página `/_dev/componentes` só em dev.                                                   |
| F2    | núcleo        | Sessão por `GET /me`, token em sessionStorage (some ao fechar a aba; XSS na aba ainda lê), menu dos 7 perfis, diagnóstico só em dev. |
| F3    | esqueleto     | Login real com faixa crítica, shell de 264×72, lista de viagens em consulta e percurso dos 7 perfis.                                 |
| F4    | motorista     | Minha viagem pelo JWT, ações da API, sessão de 8 h sem refresh e diagnóstico no mobile. A entrega completa ficou para a F11 local. |
| F11   | concluída, com ressalvas | Conclusão da F4 do plano original, renumerada F11 para a cobertura. Entrega e problema em dois passos, com a faixa da foto do problema. O mapa sem coordenada continua de fora. Pendência de decisão de produto: exibição do telefone do destinatário ao motorista (ver MAPA_DE_TELAS.md:119 e PERMISSOES.md:190, LGPD) — aguardando decisão. |
| F5    | acesso        | Recuperação de senha, dashboards, início do operacional, notificações e minha conta.                                                 |
| F6    | administração | Usuários, auditoria, clientes, contratos e tabelas de frete.                                                                         |
| F7    | frota         | Veículos, manutenção, motoristas, jornada e a visão do próprio motorista.                                                            |
| F8    | operação      | Pedidos, pedido em rota, armazém, lotes, movimentação e avarias.                                                                     |
| F9    | financeiro    | Faturamento, lançamentos, liquidação e relatório da sessão. Nova fatura e dias de atraso ficam pendentes.                            |
| F10   | pendente      | Viagens: montar, detalhe, finalizar/cancelar e custos. Mapa sem coordenadas. Sem frame Nova nem Cancelada. Finalizar deixa faturamento e lançamento a receber no Motorista E2E Viagem. |
| F12   | concluída     | SLA e ocorrências: cards da página, busca, trilha e miniaturas. Tag `front-F12-ok` (`8ff7d73`).                                       |
| F13   | fiscal        | Bloco fiscal: espelho fiscal (geração, checklist de bloqueio 422, versionamento, regeneração e PDF), documentos fiscais com chave de 44 dígitos, CIOT e vale-pedágio. Tag `front-F13-ok` (`ba568d4`). |

`npm run verificar` cobre lint, formatação, typecheck, testes e build.

Scripts que existem e não ficam verdes porque ainda não cobrem o caso:

| Script                  | O que não cobriu                                                  |
| ----------------------- | ----------------------------------------------------------------- |
| `check:tokens`          | compara o CSS com `TOKENS.md` e a escala de padding, margin e gap |
| `check:figma-cobertura` | confere os 37 sets e, com `--etapa F2`, os frames marcados F2     |
