# Divergências com o Figma

Registro de conflito entre o frame e o que o front pode fazer com a API atual.

| Frame | Figma | Front | Motivo | Correção sugerida |
|---|---|---|---|---|
| Relatórios (node 82:6850, página 07) | Formulário Gerar e uma lista de três relatórios anteriores, cada um com Baixar | Só o relatório gerado na sessão, com nota | `GET /api/v1/relatorios` responde 405; não há listagem | Quando existir GET de listagem, mostrar o histórico. Até lá, a nota explica que a lista do frame não aparece |
| Rótulo mono | Espaço 4, que no frame de prova vira 0,48 px | `letter-spacing: 0.48px` | `docs/design/TOKENS.md` não registra o espaço | O Figma vence: o CSS usa 0,48 px |
| Chip de estado / Faturamento | Pendente, Emitido e Cancelado | Os três estados | `TOKENS.md` só lista Pendente e Cancelado | O set do Figma vence; Emitido entra no chip |
| nenhum | componente ausente | Skeleton mínimo: raio, espaçamento, tom neutro, pulso com prefers-reduced-motion e tamanhos de linha de texto, card e linha de tabela | Item 4 do protocolo | Adicionar os sets à página 01 |
| nenhum | componente ausente | Estado vazio mínimo: ícone da biblioteca, título e descrição por props, sem copy fixa | Item 4 do protocolo | Adicionar os sets à página 01 |
