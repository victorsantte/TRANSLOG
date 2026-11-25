# Divergências com o Figma

Registro de conflito entre o frame e o que o front pode fazer com a API atual.

| Frame | Figma | Front | Motivo | Correção sugerida |
|---|---|---|---|---|
| Relatórios (node 82:6850, página 07) | Formulário Gerar e uma lista de três relatórios anteriores, cada um com Baixar | Só o relatório gerado na sessão, com nota | `GET /api/v1/relatorios` responde 405; não há listagem | Quando existir GET de listagem, mostrar o histórico. Até lá, a nota explica que a lista do frame não aparece |
| Rótulo mono | Espaço 4, que no frame de prova vira 0,48 px | `letter-spacing: 0.48px` | `docs/design/TOKENS.md` não registra o espaço | O Figma vence: o CSS usa 0,48 px |
| Chip de estado / Faturamento | Pendente, Emitido e Cancelado | O chip permanece, com os três estados; o do meio já usa o rótulo Registrado | O sistema só registra e concilia. `TOKENS.md` lista Pendente e Cancelado, e o rótulo do meio no set nomeia uma ação que o produto não faz | Aplicado: o rótulo do meio é Registrado. O chip não foi removido |
| nenhum | componente ausente | Skeleton mínimo: raio, espaçamento, tom neutro, pulso com prefers-reduced-motion e tamanhos de linha de texto, card e linha de tabela | Item 4 do protocolo | Adicionar os sets à página 01 |
| nenhum | componente ausente | Estado vazio mínimo: ícone da biblioteca, título e descrição por props, sem copy fixa | Item 4 do protocolo | Adicionar os sets à página 01 |
| Início (Operacional), barra 41:2909 | O grupo Visão geral fica oculto. O menu visível é Pedidos, Armazém, Viagens, SLA e ocorrências e Motoristas | O menu também mostra Início | A rota inicial do perfil é /inicio. A regra não tira esse item | O código fica com a regra: Início permanece |
| Motorista — Visão do próprio, barra 63:3771 | Minha viagem e Meus dados, este com contador 3 | Só Minha viagem | A regra da F2 não inclui Meus dados | O código fica com a regra: só Minha viagem |
| Dashboard (Diretoria), barra 42:3582 | O grupo visível se chama Controle e só tem Auditoria | O grupo se chama Administração e tem Auditoria | A regra não renomeia o grupo | O código fica com a regra: grupo Administração |
