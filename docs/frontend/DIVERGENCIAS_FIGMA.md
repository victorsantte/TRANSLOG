# Divergências com o Figma

Registro de conflito entre o frame e o que o front pode fazer com a API atual.

| Frame | Figma | Front | Motivo | Correção sugerida |
|---|---|---|---|---|
| Relatórios (node 82:6850, página 07) | Formulário Gerar e uma lista de três relatórios anteriores, cada um com Baixar | Só o relatório gerado na sessão, com nota | `GET /api/v1/relatorios` responde 405; não há listagem | Quando existir GET de listagem, mostrar o histórico. Até lá, a nota explica que a lista do frame não aparece |
