# Progresso

| Etapa | Estado | Nota |
|---|---|---|
| F0 | descoberta | Documentos desta pasta. Tag `front-F0-ok`. |
| F1 | fundação | Scaffold, tokens, 37 sets e a barra lateral. Página `/_dev/componentes` só em dev. |
| F2 | | |
| F3 | | |

`npm run verificar` cobre lint, formatação, typecheck, testes e build.

Scripts que existem e não ficam verdes porque ainda não cobrem o caso:

| Script | O que não cobriu |
|---|---|
| `e2e` | nenhum fluxo de negócio |
| `visual` | comparação pixel a pixel com `media/barra.png`, `media/modal.png` e `media/chip.png` |
| `check:contrato` | diff do schema gerado com `/v3/api-docs` ao vivo |
| `check:matriz` | `MATRIZ_DE_ACOES.md` ainda sem linhas |
| `check:tokens` | compara o CSS com `TOKENS.md` |
| `check:figma-cobertura` | confere os 37 sets no código |
