# Permissões

Matriz real do sistema. Os perfis e as permissões vêm de `backend/src/main/resources/db/migration/V7__seeds_iam_e_jornada.sql`. O único ajuste posterior de `perfil_permissao` é `V102__financeiro_viagem_consultar.sql`. A Diretoria recebe, além das linhas próprias, todas as permissões do Financeiro. Todos os perfis recebem `NOTIFICACAO_CONSULTAR`.

A coluna de cada endpoint é a anotação `@PreAuthorize` do controller. Onde não há anotação, a rota exige apenas um JWT válido (`ConfiguracaoSeguranca`: qualquer outra rota é `authenticated`). `POST /api/v1/auth/**`, `/v3/api-docs/**` e `/swagger-ui/**` são públicos.

## Perfil × permissão

| Permissão | Diretoria | Administração | Financeiro | Gestão | Operacional | Manutenção | Motorista |
|---|---|---|---|---|---|---|---|
| USUARIO_GERENCIAR | | sim | | | | | |
| AUDITORIA_CONSULTAR | sim | sim | | | | | |
| CLIENTE_GERENCIAR | sim | | sim | sim | | | |
| PRECIFICACAO_GERENCIAR | sim | | sim | | | | |
| PEDIDO_GERENCIAR | | | | sim | sim | | |
| ARMAZEM_GERENCIAR | | | | | sim | | |
| VIAGEM_GERENCIAR | | | | | sim | | |
| VIAGEM_CONSULTAR | sim | | sim | sim | sim | | sim |
| FROTA_GERENCIAR | | | | sim | | sim | |
| MANUTENCAO_GERENCIAR | | | | | | sim | |
| MOTORISTA_GERENCIAR | | sim | | | sim | | |
| JORNADA_GERENCIAR | | sim | | | sim | | |
| OCORRENCIA_REGISTRAR | | | | | sim | | sim |
| FATURAMENTO_EMITIR | sim | | sim | | | | |
| CONTAS_CONSULTAR | sim | | sim | | | | |
| FISCAL_GERENCIAR | sim | | sim | | | | |
| RELATORIO_OPERACIONAL | sim | | sim | sim | | | |
| RELATORIO_FINANCEIRO | sim | | sim | | | | |
| DASHBOARD_VISUALIZAR | sim | | | sim | | | |
| NOTIFICACAO_CONSULTAR | sim | sim | sim | sim | sim | sim | sim |

## Endpoint × permissão × perfis

| Método e caminho | Permissão exigida | Perfis |
|---|---|---|
| POST /api/v1/auth/login | pública | — |
| POST /api/v1/auth/senha/solicitar-redefinicao | pública | — |
| POST /api/v1/auth/senha/redefinir | pública | — |
| GET /api/v1/me | autenticado | todos |
| PUT /api/v1/me/contato | autenticado | todos |
| PUT /api/v1/me/senha | autenticado | todos |
| GET /api/v1/perfis | autenticado | todos |
| GET /api/v1/setores | autenticado | todos |
| GET /api/v1/estabelecimentos | autenticado | todos |
| GET /api/v1/usuarios | USUARIO_GERENCIAR | Administração |
| GET /api/v1/usuarios/{id} | autenticado | todos |
| POST /api/v1/usuarios | USUARIO_GERENCIAR | Administração |
| PUT /api/v1/usuarios/{id} | USUARIO_GERENCIAR | Administração |
| POST /api/v1/usuarios/{id}/inativar | USUARIO_GERENCIAR | Administração |
| GET /api/v1/auditoria | AUDITORIA_CONSULTAR | Diretoria, Administração |
| GET /api/v1/clientes | autenticado | todos |
| GET /api/v1/clientes/{id} | autenticado | todos |
| POST /api/v1/clientes | CLIENTE_GERENCIAR e PRECIFICACAO_GERENCIAR | Diretoria, Financeiro |
| PUT /api/v1/clientes/{id} | CLIENTE_GERENCIAR | Diretoria, Financeiro, Gestão |
| PUT /api/v1/clientes/{id}/contatos | CLIENTE_GERENCIAR | Diretoria, Financeiro, Gestão |
| POST /api/v1/clientes/{id}/contratos | PRECIFICACAO_GERENCIAR | Diretoria, Financeiro |
| PUT /api/v1/clientes/{id}/contratos/{idContrato} | PRECIFICACAO_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete | PRECIFICACAO_GERENCIAR | Diretoria, Financeiro |
| PUT /api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete/{idTabela} | PRECIFICACAO_GERENCIAR | Diretoria, Financeiro |
| DELETE /api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete/{idTabela} | PRECIFICACAO_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/clientes/{id}/frete/calcular | PRECIFICACAO_GERENCIAR, FATURAMENTO_EMITIR ou CLIENTE_GERENCIAR | Diretoria, Financeiro, Gestão |
| GET /api/v1/pedidos | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| GET /api/v1/pedidos/{id} | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| POST /api/v1/pedidos | PEDIDO_GERENCIAR | Gestão, Operacional |
| PUT /api/v1/pedidos/{id} | PEDIDO_GERENCIAR | Gestão, Operacional |
| POST /api/v1/pedidos/{id}/cancelar | PEDIDO_GERENCIAR | Gestão, Operacional |
| GET /api/v1/centros-distribuicao | autenticado | todos |
| GET /api/v1/centros-distribuicao/{id} | autenticado | todos |
| POST /api/v1/centros-distribuicao | ARMAZEM_GERENCIAR | Operacional |
| PUT /api/v1/centros-distribuicao/{id} | ARMAZEM_GERENCIAR | Operacional |
| GET /api/v1/centros-distribuicao/{id}/docas | autenticado | todos |
| POST /api/v1/centros-distribuicao/{id}/docas | ARMAZEM_GERENCIAR | Operacional |
| PUT /api/v1/docas/{id} | ARMAZEM_GERENCIAR | Operacional |
| DELETE /api/v1/docas/{id} | ARMAZEM_GERENCIAR | Operacional |
| GET /api/v1/centros-distribuicao/{id}/posicoes | autenticado | todos |
| POST /api/v1/centros-distribuicao/{id}/posicoes | ARMAZEM_GERENCIAR | Operacional |
| PUT /api/v1/posicoes-estoque/{id} | ARMAZEM_GERENCIAR | Operacional |
| DELETE /api/v1/posicoes-estoque/{id} | ARMAZEM_GERENCIAR | Operacional |
| GET /api/v1/lotes | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| GET /api/v1/lotes/{id} | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| POST /api/v1/lotes | ARMAZEM_GERENCIAR | Operacional |
| POST /api/v1/lotes/{id}/separacao | ARMAZEM_GERENCIAR | Operacional |
| GET /api/v1/lotes/{id}/movimentacoes | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| POST /api/v1/lotes/{id}/movimentacoes | ARMAZEM_GERENCIAR | Operacional |
| GET /api/v1/pedidos/{pedidoId}/avarias | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| POST /api/v1/pedidos/{pedidoId}/avarias | ARMAZEM_GERENCIAR | Operacional |
| POST /api/v1/avarias/{id}/justificar | ARMAZEM_GERENCIAR | Operacional |
| POST /api/v1/avarias/{id}/encerrar | ARMAZEM_GERENCIAR | Operacional |
| GET /api/v1/avarias/{id}/evidencia | PEDIDO_GERENCIAR, ARMAZEM_GERENCIAR ou VIAGEM_GERENCIAR | Gestão, Operacional |
| GET /api/v1/viagens | VIAGEM_GERENCIAR ou VIAGEM_CONSULTAR | Diretoria, Financeiro, Gestão, Operacional, Motorista |
| GET /api/v1/viagens/{id} | VIAGEM_GERENCIAR ou VIAGEM_CONSULTAR | Diretoria, Financeiro, Gestão, Operacional, Motorista |
| POST /api/v1/viagens | VIAGEM_GERENCIAR | Operacional |
| PUT /api/v1/viagens/{id}/roteiro | VIAGEM_GERENCIAR | Operacional |
| POST /api/v1/viagens/{id}/iniciar | VIAGEM_GERENCIAR | Operacional |
| POST /api/v1/viagens/{id}/finalizar | VIAGEM_GERENCIAR | Operacional |
| POST /api/v1/viagens/{id}/cancelar | VIAGEM_GERENCIAR | Operacional |
| GET /api/v1/veiculos | autenticado | todos |
| GET /api/v1/veiculos/aptos | autenticado | todos |
| GET /api/v1/veiculos/{id} | autenticado | todos |
| GET /api/v1/veiculos/{id}/aptidao | autenticado | todos |
| GET /api/v1/veiculos/{id}/planos | autenticado | todos |
| POST /api/v1/veiculos | FROTA_GERENCIAR | Gestão, Manutenção |
| PUT /api/v1/veiculos/{id} | FROTA_GERENCIAR | Gestão, Manutenção |
| PUT /api/v1/veiculos/{id}/km | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/bloquear | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/liberar | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/inativar | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/reativar | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/documentos | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/documentos/consultar | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/apolices | FROTA_GERENCIAR | Gestão, Manutenção |
| POST /api/v1/veiculos/{id}/planos | MANUTENCAO_GERENCIAR | Manutenção |
| GET /api/v1/ordens-servico | MANUTENCAO_GERENCIAR | Manutenção |
| GET /api/v1/ordens-servico/{id} | MANUTENCAO_GERENCIAR | Manutenção |
| POST /api/v1/ordens-servico | MANUTENCAO_GERENCIAR | Manutenção |
| POST /api/v1/ordens-servico/{id}/iniciar | MANUTENCAO_GERENCIAR | Manutenção |
| POST /api/v1/ordens-servico/{id}/itens | MANUTENCAO_GERENCIAR | Manutenção |
| POST /api/v1/ordens-servico/{id}/concluir | MANUTENCAO_GERENCIAR | Manutenção |
| POST /api/v1/ordens-servico/{id}/cancelar | MANUTENCAO_GERENCIAR | Manutenção |
| GET /api/v1/pecas | MANUTENCAO_GERENCIAR | Manutenção |
| GET /api/v1/pecas/{id} | MANUTENCAO_GERENCIAR | Manutenção |
| POST /api/v1/pecas | MANUTENCAO_GERENCIAR | Manutenção |
| PUT /api/v1/pecas/{id} | MANUTENCAO_GERENCIAR | Manutenção |
| GET /api/v1/motoristas | MOTORISTA_GERENCIAR | Administração, Operacional |
| GET /api/v1/motoristas/aptos | MOTORISTA_GERENCIAR ou VIAGEM_GERENCIAR | Administração, Operacional |
| GET /api/v1/motoristas/meu | autenticado | todos |
| GET /api/v1/motoristas/{id} | autenticado | todos |
| POST /api/v1/motoristas | MOTORISTA_GERENCIAR | Administração, Operacional |
| PUT /api/v1/motoristas/{id} | MOTORISTA_GERENCIAR | Administração, Operacional |
| POST /api/v1/motoristas/{id}/inapto | MOTORISTA_GERENCIAR | Administração, Operacional |
| POST /api/v1/motoristas/{id}/apto | MOTORISTA_GERENCIAR | Administração, Operacional |
| POST /api/v1/motoristas/{id}/inativar | MOTORISTA_GERENCIAR | Administração, Operacional |
| POST /api/v1/motoristas/{id}/reativar | MOTORISTA_GERENCIAR | Administração, Operacional |
| GET /api/v1/motoristas/{id}/documentos | autenticado | todos |
| POST /api/v1/motoristas/{id}/documentos | MOTORISTA_GERENCIAR | Administração, Operacional |
| GET /api/v1/motoristas/{id}/aptidao | MOTORISTA_GERENCIAR ou VIAGEM_GERENCIAR | Administração, Operacional |
| GET /api/v1/motoristas/{id}/jornada | autenticado | todos |
| POST /api/v1/motoristas/{id}/jornadas | JORNADA_GERENCIAR | Administração, Operacional |
| POST /api/v1/motoristas/{id}/descansos | JORNADA_GERENCIAR | Administração, Operacional |
| POST /api/v1/motoristas/{id}/descansos/{idEscala}/encerrar | JORNADA_GERENCIAR | Administração, Operacional |
| GET /api/v1/regras-jornada | JORNADA_GERENCIAR | Administração, Operacional |
| POST /api/v1/regras-jornada | JORNADA_GERENCIAR | Administração, Operacional |
| PUT /api/v1/regras-jornada/{id} | JORNADA_GERENCIAR | Administração, Operacional |
| GET /api/v1/pedidos/{pedidoId}/rastreamento | OCORRENCIA_REGISTRAR, VIAGEM_CONSULTAR, VIAGEM_GERENCIAR, PEDIDO_GERENCIAR ou RELATORIO_OPERACIONAL | Diretoria, Financeiro, Gestão, Operacional, Motorista |
| GET /api/v1/pedidos/{pedidoId}/ocorrencias | OCORRENCIA_REGISTRAR, VIAGEM_CONSULTAR, VIAGEM_GERENCIAR, PEDIDO_GERENCIAR ou RELATORIO_OPERACIONAL | Diretoria, Financeiro, Gestão, Operacional, Motorista |
| POST /api/v1/pedidos/{pedidoId}/ocorrencias | OCORRENCIA_REGISTRAR | Operacional, Motorista |
| POST /api/v1/ocorrencias/{id}/comprovantes | OCORRENCIA_REGISTRAR | Operacional, Motorista |
| GET /api/v1/comprovantes/{id}/arquivo | OCORRENCIA_REGISTRAR, VIAGEM_CONSULTAR, VIAGEM_GERENCIAR, PEDIDO_GERENCIAR ou RELATORIO_OPERACIONAL | Diretoria, Financeiro, Gestão, Operacional, Motorista |
| GET /api/v1/pedidos/{pedidoId}/sla | OCORRENCIA_REGISTRAR, VIAGEM_CONSULTAR, VIAGEM_GERENCIAR, PEDIDO_GERENCIAR ou RELATORIO_OPERACIONAL | Diretoria, Financeiro, Gestão, Operacional, Motorista |
| GET /api/v1/motorista/minha-viagem | OCORRENCIA_REGISTRAR | Operacional, Motorista |
| POST /api/v1/motorista/minha-viagem/pedidos/{pedidoId}/entregar | OCORRENCIA_REGISTRAR | Operacional, Motorista |
| GET /api/v1/viagens/{viagemId}/custos | CONTAS_CONSULTAR, FATURAMENTO_EMITIR ou RELATORIO_FINANCEIRO | Diretoria, Financeiro |
| POST /api/v1/viagens/{viagemId}/custos | FISCAL_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/viagens/{viagemId}/custos/diesel-estimado | FISCAL_GERENCIAR | Diretoria, Financeiro |
| PUT /api/v1/viagens/{viagemId}/custos/{idCusto}/realizado | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/faturamentos | CONTAS_CONSULTAR, FATURAMENTO_EMITIR ou RELATORIO_FINANCEIRO | Diretoria, Financeiro |
| GET /api/v1/faturamentos/{id} | CONTAS_CONSULTAR, FATURAMENTO_EMITIR ou RELATORIO_FINANCEIRO | Diretoria, Financeiro |
| POST /api/v1/faturamentos/{id}/cancelar | FATURAMENTO_EMITIR | Diretoria, Financeiro |
| GET /api/v1/lancamentos | CONTAS_CONSULTAR ou RELATORIO_FINANCEIRO | Diretoria, Financeiro |
| PUT /api/v1/lancamentos/{id}/liquidar | CONTAS_CONSULTAR ou RELATORIO_FINANCEIRO | Diretoria, Financeiro |
| POST /api/v1/viagens/{viagemId}/espelho-fiscal | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/viagens/{viagemId}/espelhos-fiscais | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/espelhos-fiscais/{id} | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/espelhos-fiscais/{id}/pdf | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/viagens/{viagemId}/documentos-fiscais | FISCAL_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/viagens/{viagemId}/documentos-fiscais | FISCAL_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/documentos-fiscais/{id}/cancelar | FISCAL_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/viagens/{viagemId}/ciot | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/viagens/{viagemId}/ciot | FISCAL_GERENCIAR | Diretoria, Financeiro |
| POST /api/v1/viagens/{viagemId}/vales-pedagio | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/viagens/{viagemId}/vales-pedagio | FISCAL_GERENCIAR | Diretoria, Financeiro |
| GET /api/v1/notificacoes | NOTIFICACAO_CONSULTAR | todos |
| GET /api/v1/notificacoes/nao-lidas | NOTIFICACAO_CONSULTAR | todos |
| POST /api/v1/notificacoes/{id}/lida | NOTIFICACAO_CONSULTAR | todos |
| GET /api/v1/dashboard | DASHBOARD_VISUALIZAR | Diretoria, Gestão |
| POST /api/v1/relatorios | RELATORIO_OPERACIONAL ou RELATORIO_FINANCEIRO | Diretoria, Financeiro, Gestão |
| GET /api/v1/relatorios/{id}/arquivo | RELATORIO_OPERACIONAL ou RELATORIO_FINANCEIRO | Diretoria, Financeiro, Gestão |

## Observações

- Administração autentica, mas não vê viagens nem pedidos. O perfil só tem `USUARIO_GERENCIAR`, `AUDITORIA_CONSULTAR`, `MOTORISTA_GERENCIAR`, `JORNADA_GERENCIAR` e `NOTIFICACAO_CONSULTAR`. `GET /api/v1/viagens` pede `VIAGEM_GERENCIAR` ou `VIAGEM_CONSULTAR`. `GET /api/v1/pedidos` pede `PEDIDO_GERENCIAR`, `ARMAZEM_GERENCIAR` ou `VIAGEM_GERENCIAR`.
- Diretoria vê viagens (`VIAGEM_CONSULTAR`) e o pedido dentro do detalhe da viagem, mas `GET /api/v1/pedidos` responde 403. Ela herda o Financeiro e não recebe `PEDIDO_GERENCIAR`, `ARMAZEM_GERENCIAR` nem `VIAGEM_GERENCIAR`.
- O motorista tem `VIAGEM_CONSULTAR`, e mesmo assim `ViagemService` devolve só as viagens do motorista ligado ao usuário. Sem esse vínculo, a lista vem vazia. Na demonstração, `motorista@translog.local` está em `VG-DEMO-1` e `motorista2@translog.local` não.
- `GET /api/v1/pedidos` não aceita `VIAGEM_CONSULTAR`. Quem só consulta viagem (Diretoria, Financeiro e Motorista) não lista pedidos, embora leia o pedido no detalhe da viagem.
- O Financeiro tem `VIAGEM_CONSULTAR` (somente leitura, `V102__financeiro_viagem_consultar.sql`) para listar e abrir viagens e operar custos e fiscal, que são por viagem, inclusive em viagens ainda não faturadas. Continua sem `VIAGEM_GERENCIAR`: não monta, inicia, finaliza, cancela nem reordena viagem. `ViagemService` só restringe por motorista o perfil Motorista, então o Financeiro vê todas as viagens.
- Gestão altera pedido e consulta viagem, mas não monta, inicia nem encerra viagem: falta `VIAGEM_GERENCIAR`, que só o Operacional tem.
- O relatório financeiro e a rentabilidade do dashboard passam da anotação. `AcessoAosRelatorios` só libera o tipo financeiro e a rentabilidade para quem tem `RELATORIO_FINANCEIRO`. Gestão abre o dashboard e os relatórios operacionais, sem a rentabilidade e sem o relatório financeiro.
- A ficha de CNH (`GET /api/v1/motoristas/{id}/documentos`) não tem `@PreAuthorize`. O serviço só entrega esses dados a quem tem `MOTORISTA_GERENCIAR` ou ao próprio motorista.
- Várias leituras (clientes, veículos, centros de distribuição, `GET /api/v1/usuarios/{id}`) não pedem permissão de perfil: qualquer JWT válido acessa.
- `GET /api/v1/motorista/minha-viagem` devolve, para cada entrega, apenas o nome (ou razão social) do destinatário, o endereço de entrega e a janela de entrega. Não inclui CPF/CNPJ, telefone, e-mail, tomador, remetente, valores de frete, multa, peso, itens, volume nem dados fiscais (minimização de dados — LGPD).

## Operação pela interface

Diretoria tem paridade de edição com Financeiro, inclusive CIOT, vale-pedágio e documentos fiscais. O gerenciamento da viagem continua no Operacional.

- GET /api/v1/motoristas/contas-disponiveis exige MOTORISTA_GERENCIAR e lista somente id e nome de contas Motorista ativas sem ficha.
- GET /api/v1/motoristas/{id}/historico-jornada exige JORNADA_GERENCIAR e retorna o descanso aberto e até 30 registros recentes.
- O motorista compartilha uma posição por toque durante a viagem. A trilha usa o vínculo do usuário autenticado. Não há coleta em segundo plano.

Execute com Node 24: `node --test frontend/scripts/verificar-banca.mjs`. Os testes rápidos não substituem o ensaio com os perfis.
