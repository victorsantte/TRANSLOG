# Pendências de teste

Padrão recorrente: >=3 testes e2e já apresentaram falha isolada e não reprodutível em execução única (placa duplicada, pedido em rota de teste concorrente, timeout de sessão) — sugere necessidade de isolamento de dados/estado entre testes (ex. dados únicos por execução, reset de sessão entre specs) como melhoria futura de infraestrutura de teste, fora do escopo atual.

Anotações para tratar depois. Nada daqui está corrigido.

## Placa repetida em `entrega.spec.ts`

Em 28/11/2026, a suíte e2e completa falhou uma vez em `e2e/entrega.spec.ts:476` (`falha só da foto do problema mantém a ocorrência`) com:

```text
{"detail":"Placa já cadastrada","instance":"/api/v1/veiculos","status":409,"title":"Conflito"}
```

A mesma spec, rodada em seguida sozinha, passou (9 testes). A suíte completa seguinte também passou, inclusive esse teste.

A placa do helper que prepara o veículo não é única por execução. O código faz `const n = Date.now() % 1000000` e envia `placa: ENT` + quatro dígitos de `n % 10000` (`frontend/e2e/entrega.spec.ts`, por volta da linha 160). São 10.000 placas possíveis. O banco de desenvolvimento não é limpo entre as execuções, então uma placa gravada numa run anterior volta como 409 quando o relógio cai no mesmo resto. Fora do escopo atual. Não corrigir agora.

Segundo sintoma da mesma raiz (dados de teste não isolados entre execuções): em 28/11/2026, `e2e/operacao.spec.ts:65` (`edição fica bloqueada no pedido em rota`) falhou uma vez ao não achar "Pedido em rota: este campo não pode mais ser alterado" no primeiro pedido EM_ROTA do banco compartilhado, e passou quando rodou sozinho.

Terceiro sintoma da mesma raiz: em 28/11/2026, `e2e/motorista.spec.ts:33` (`sessão perto de expirar pede novo login`) estourou o tempo da suíte completa à espera de "Entrar de novo", com 401 em `GET /api/v1/notificacoes/nao-lidas` e `GET /api/v1/motorista/minha-viagem`, e passou quando rodou sozinho.
