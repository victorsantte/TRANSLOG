# Incongruências do documento

Registro de contradições reais do documento que impediram a implementação, conforme o protocolo de `.cursor/rules/translog.mdc`. Formato: o que era e pelo que foi alterado (de X para Y). O documento original em `docs/` não foi alterado.

## Resumo

- D1: `perfil_permissao.id_perfil` e `id_permissao` como chave primária auto-incremento → PK composta `(id_perfil, id_permissao)`, sem identity.
- D2: `lancamento_financeiro.id_custo` e `id_faturamento` ambos NOT NULL → ambos aceitam NULL, com CHECK de que RECEBER tem só faturamento e PAGAR tem só custo.
- D3: `evento_rastreamento.id_viagem` NOT NULL → aceita NULL.
- D4: `custo_viagem.consumo_diesel_litros` NOT NULL → aceita NULL.
- D5: `plano_manutencao.intervalo_km` e `intervalo_dias` NOT NULL → aceitam NULL, exigidos conforme o critério.
- D6: `documento_motorista.categoria` NOT NULL → NULL, obrigatória só quando o tipo é CNH.
- D7: CHECKs de CPF/CNPJ e aspas curvas corrompidos na conversão → CPF de 11 dígitos, CNPJ de 12 alfanuméricos + 2 dígitos, aspas retas e a mesma lógica.
- D8: `parada_viagem.sequencia` NULL obrigatório quando PENDENTE e NOT NULL quando CONCLUIDA → pode ser preenchida em qualquer status; só é obrigatória quando CONCLUIDA.
- D10: definição de `espelho_fiscal` como "viagem concluída" → espelho gerado para viagem PLANEJADA.
- Início da viagem sempre exigia CT-e e MDF-e e ignorava a flag → a RN-14 só vale com `translog.fiscal.exigir-antes-de-iniciar` true (o padrão continua true).
- O dicionário lista `espelho_fiscal.status = CANCELADO` e nenhum RF descreve a transição → ao cancelar a viagem PLANEJADA, o espelho vigente passa a CANCELADO.
- O espelho era gerado mesmo com CIOT, vale-pedágio ou dados obrigatórios de partes, veículo, motorista e carga pendentes → com pendência bloqueante o espelho não é gerado e a resposta lista cada item. Frete não calculado continua só aviso.

## Etapa 2 - migrations (decisões D1 a D8 e D10 aplicadas)

| Decisão | Tabela.coluna | De (dicionário) | Para (migration) |
|---|---|---|---|
| D1 | `perfil_permissao` | `id_perfil` e `id_permissao` como "chave primária (auto-incremento)" | PK composta `(id_perfil, id_permissao)`, sem identity. Em `usuario_estabelecimento` o documento já traz PK composta: decisão ignorada. |
| D2 | `lancamento_financeiro.id_custo`, `id_faturamento` | ambos NOT NULL | ambos aceitam NULL, com CHECK: RECEBER exige só `id_faturamento`; PAGAR exige só `id_custo` |
| D3 | `evento_rastreamento.id_viagem` | NOT NULL | NULL |
| D4 | `custo_viagem.consumo_diesel_litros` | NOT NULL | NULL |
| D5 | `plano_manutencao.intervalo_km`, `intervalo_dias` | NOT NULL | NULL, com CHECK conforme `criterio`: KM exige `intervalo_km`; TEMPO exige `intervalo_dias`; KM_OU_TEMPO exige os dois |
| D6 | `documento_motorista.categoria` | NOT NULL | NULL, obrigatória apenas quando `tipo = 'CNH'` (CHECK) |
| D7 | `parte.documento`, `proprietario_veiculo.documento` | CHECK corrompido na conversão do documento | `(tipo_pessoa = 'F' AND documento ~ '^[0-9]{11}$') OR (tipo_pessoa = 'J' AND documento ~ '^[0-9A-Z]{12}[0-9]{2}$')` |
| D7 | CHECKs com aspas curvas (`contrato_cliente`, `lote_carga`, `movimentacao_interna`, `avaria`, `viagem`, `parada_viagem`, `veiculo`, `ordem_servico`, `sla_acompanhamento`, `ciot`, `documento_fiscal`, `lancamento_financeiro`) | aspas curvas e aspas/parênteses sobrando | aspas retas, sintaxe corrigida, mesma lógica |
| D8 | `parada_viagem.sequencia` | NULL obrigatório quando PENDENTE; NOT NULL quando CONCLUIDA | pode ser preenchida em qualquer status; só obrigatória quando CONCLUIDA |
| D10 | `espelho_fiscal` (definição) | "espelho gerado para uma viagem concluída" | gerado para viagem PLANEJADA (RF-22/RN-14); sem efeito no esquema |

## Etapa 7 - correções

| O que era | Pelo que foi alterado |
|---|---|
| `ViagemService.iniciar` sempre exigia CT-e e MDF-e e ignorava `translog.fiscal.exigir-antes-de-iniciar` | a RN-14 só vale com a flag true (o padrão continua true). Com false, a viagem inicia sem esses documentos |
| o dicionário lista `espelho_fiscal.status = CANCELADO` e nenhum RF descreve a transição | ao cancelar a viagem PLANEJADA, o espelho vigente passa a CANCELADO |
| o espelho era gerado mesmo com CIOT, vale-pedágio ou dados obrigatórios de partes, veículo, motorista e carga pendentes | com pendência bloqueante o espelho não é gerado e a resposta lista cada item; frete não calculado continua só aviso |
