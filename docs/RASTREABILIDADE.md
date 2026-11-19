# Rastreabilidade dos requisitos

Fonte: `docs/translog-especificacao.md`. Versão base funcional do backend. O frontend em React não faz parte desta entrega.

| Requisito | Onde | Status |
|---|---|---|
| RF-01 | `iam` (usuário, perfil, permissão, JWT) | Completo |
| RF-02 | `iam.application.SenhaService` | Completo |
| RF-03 | `comercial` (cliente, contato, contrato) | Completo |
| RF-04 | `comercial.domain.RegraPrecificacao` e tabela de frete | Completo |
| RF-05 | `wms` pedido com status `AGUARDANDO_CONSOLIDACAO` | Completo |
| RF-06 | edição e cancelamento; bloqueio quando `EM_ROTA` (RN-03) | Completo |
| RF-07 | `wms` CD, doca, posição, lote e movimentação | Completo |
| RF-08 | `wms` avaria com justificativa e trilha | Completo |
| RF-09 | `viagens` consolidação e RN-04 | Completo |
| RF-10 | ordem sugerida por vizinho mais próximo e reordenação manual | Completo |
| RF-11 | consulta de viagens com filtros | Completo |
| RF-12 | `frota.domain` aptidão e bloqueio | Completo |
| RF-13 | cadastro de veículo e documentos; consulta simulada | Completo |
| RF-14 | `frota.domain.PlanoManutencao` e rotina diária | Completo |
| RF-15 | ordem de serviço e baixa de estoque | Completo |
| RF-16 | `motoristas.domain` aptidão na montagem da viagem | Completo |
| RF-17 | cadastro de motorista, CNH e exame | Completo |
| RF-18 | jornada, descanso e limite de horas | Completo |
| RF-19 | `rastreabilidade` ocorrência, trilha e SLA (sem GPS; fora de escopo) | Completo |
| RF-20 | `financeiro` faturamento ao concluir a viagem; avaria sem cobrança | Completo |
| RF-21 | lançamentos filtrados por status, tipo e período | Completo |
| RF-22 | `EspelhoFiscalService` para viagem `PLANEJADA` | Parcial |
| RF-23 | chave, XML, vínculo pedido/viagem e status do espelho | Parcial |
| RF-24 | CIOT único, vale-pedágio e pendência no checklist | Completo |
| RF-25 | `DashboardService` e fila RabbitMQ | Parcial |
| RF-26 | `NotificacaoService` e `RotinaDeAlertas` | Completo |
| RF-27 | `RelatorioService` PDF e XLSX | Completo |
| RF-28 | `log_auditoria` com autor, data e operação | Completo |
| RN-01 | só Administração gerencia usuários | Completo |
| RN-02 | precificação só Financeiro e Diretoria | Completo |
| RN-03 | pedido `EM_ROTA` não é editado | Completo |
| RN-04 | `viagens.domain.CapacidadeDaViagem` | Completo |
| RN-05 | `FechamentoDeViagem` | Completo |
| RN-06 | compatibilidade de cargas na consolidação | Completo |
| RN-07 | veículo e motorista aptos ao iniciar | Completo |
| RN-08 | avaria pendente impede o fechamento | Completo |
| RN-09 | cancelar pedido ou viagem devolve a carga à fila | Completo |
| RN-10 | veículo vencido ou bloqueado não viaja | Completo |
| RN-11 | veículo com OS aberta não é liberado | Completo |
| RN-12 | `motoristas.domain` inaptidão | Completo |
| RN-13 | `GatilhoDeFaturamento` e multa só no atraso de entrega | Completo |
| RN-14 | espelho na viagem planejada; CT-e e MDF-e antes de iniciar quando a flag está ligada; MDF-e encerra na conclusão | Completo |
| RN-15 | `CalculadoraDeSla` e evento `AlertaDeSla` | Completo |
| RN-16 | `AcessoAosRelatorios` | Completo |
| RN-17 | trigger impede UPDATE, DELETE e TRUNCATE do log | Completo |
| NF-01 | JWT; rota sem credencial responde 401 ou 403 | Completo |
| NF-02 | motorista não vê dados de outro motorista | Completo |
| NF-03 | RabbitMQ, publicação `AFTER_COMMIT` | Completo |
| NF-04 | log imutável; partições de 2026-11 a 2027-10 e DEFAULT | Parcial |
| NF-05 | interface responsiva | Não implementado |
| NF-06 | Chrome, Firefox, Edge e Safari | Não implementado |
| NF-07 | fluxo do motorista em até 3 interações de tela | Não implementado |
| NF-08 | contextos separados; um contexto não abre repositório de outro | Completo |
| NF-09 | testes de domínio sem Spring, banco ou fila; gate JaCoCo em 100% | Completo |
| NF-10 | páginas e requisições em até 3 segundos | Não implementado |
| NF-11 | PostgreSQL; falha de faturamento desfaz a conclusão da viagem | Completo |
| NF-12 | disponibilidade de 99% | Não implementado |
| NF-13 | teste de carga | Não implementado |
| NF-14 | backup e restauração | Não implementado |

## Pendências

- RF-22: o espelho não gera nem baixa PDF. `EspelhoFiscal.anexarPdf` só guarda o id do arquivo. O checklist lista CIOT, vale-pedágio, partes, veículo, motorista, carga e frete, mas a pendência não impede a geração: o espelho nasce antes do CIOT e do vale (`DECISOES.md`).
- RF-23: a chave inválida ou duplicada é rejeitada e o espelho vai a `RETORNO_PARCIAL` ou `CONCLUIDO`. O documento não é vinculado à fatura, porque o faturamento só existe depois da conclusão da viagem.
- RF-25: o painel devolve indicadores (rentabilidade só para quem tem relatório financeiro). Não há gráficos nem tela inicial.
- NF-04: o log não é alterado nem apagado. Não há rotina que mantenha partições por 5 anos; partição nova é criada à mão.
- NF-05, NF-06 e NF-07: não há frontend.
- NF-10, NF-12, NF-13 e NF-14: não há medição de tempo de página, monitoramento de uptime, teste de carga nem rotina de backup.
