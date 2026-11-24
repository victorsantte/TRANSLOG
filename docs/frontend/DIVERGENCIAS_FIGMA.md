# Divergências com o Figma

Registro de conflito entre o frame e o que o front pode fazer com a API atual.

| Frame | Figma | Front | Motivo | Correção sugerida |
|---|---|---|---|---|
| Relatórios (node 82:6850, página 07) | Formulário Gerar e uma lista de três relatórios anteriores, cada um com Baixar | Só o relatório gerado na sessão, com nota | `GET /api/v1/relatorios` responde 405; não há listagem | Quando existir GET de listagem, mostrar o histórico. Até lá, a nota explica que a lista do frame não aparece |
| Rótulo mono | Espaço 4, que no frame de prova vira 0,48 px | `letter-spacing: 0.48px` | `docs/design/TOKENS.md` não registra o espaço | O Figma vence: o CSS usa 0,48 px |
| Chip de estado / Faturamento | Pendente, Emitido e Cancelado | O chip permanece, com os três estados; o do meio já usa o rótulo Registrado | O sistema só registra e concilia. `TOKENS.md` lista Pendente e Cancelado, e o rótulo do meio no set nomeia uma ação que o produto não faz | Aplicado: o rótulo do meio é Registrado. O chip não foi removido |
| nenhum | componente ausente | Skeleton mínimo: raio, espaçamento, tom neutro, pulso com prefers-reduced-motion e tamanhos de linha de texto, card e linha de tabela | Item 4 do protocolo | Adicionar os sets à página 01 |
| nenhum | componente ausente | Estado vazio mínimo: ícone da biblioteca, título e descrição por props, sem copy fixa | Item 4 do protocolo | Adicionar os sets à página 01 |
