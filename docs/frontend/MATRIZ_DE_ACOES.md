# Matriz de ações

Linhas das telas do núcleo. Cada frame declara quantas instâncias interativas o Figma mostra.

## Login

Figma: 2 instâncias interativas

| ID               | Frame        | Elemento            | Perfis | Endpoint                                      | Permissão | Estado   | Teste                |
| ---------------- | ------------ | ------------------- | ------ | --------------------------------------------- | --------- | -------- | -------------------- |
| TL-LOGIN-ENTRAR  | Login        | Entrar              | Todos  | POST /api/v1/auth/login                       | pública   | funciona | e2e/percurso.spec.ts |
| TL-LOGIN-ESQUECI | Login (erro) | Esqueci minha senha | Todos  | POST /api/v1/auth/senha/solicitar-redefinicao | pública   | funciona | e2e/acesso.spec.ts   |

## Sem permissão

Figma: 1 instâncias interativas

| ID                      | Frame         | Elemento | Perfis | Endpoint | Permissão   | Estado | Teste              |
| ----------------------- | ------------- | -------- | ------ | -------- | ----------- | ------ | ------------------ |
| TL-SEM-PERMISSAO-VOLTAR | Sem permissão | Voltar   | Todos  | —        | autenticado | navega | e2e/botoes.spec.ts |

## Erro

Figma: 0 instâncias interativas

| ID             | Frame | Elemento       | Perfis | Endpoint | Permissão   | Estado | Teste              |
| -------------- | ----- | -------------- | ------ | -------- | ----------- | ------ | ------------------ |
| TL-ERRO-TENTAR | Erro  | Tentar de novo | Todos  | —        | autenticado | navega | e2e/botoes.spec.ts |

## Início

Figma: 0 instâncias interativas

| ID                   | Frame  | Elemento      | Perfis      | Endpoint | Permissão   | Estado        | Teste                      |
| -------------------- | ------ | ------------- | ----------- | -------- | ----------- | ------------- | -------------------------- |
| TL-INICIO-CONSTRUCAO | Início | Em construção | Operacional | —        | autenticado | em construção | src/testes/viagens.test.ts |

## Shell

Figma: 3 instâncias interativas

| ID                   | Frame          | Elemento                       | Perfis | Endpoint                           | Permissão             | Estado          | Teste                |
| -------------------- | -------------- | ------------------------------ | ------ | ---------------------------------- | --------------------- | --------------- | -------------------- |
| TL-SHELL-SINO        | Barra superior | Sino com contador, sem central | Todos  | GET /api/v1/notificacoes/nao-lidas | NOTIFICACAO_CONSULTAR | mostra contador | e2e/percurso.spec.ts |
| TL-SHELL-MINHA-CONTA | Barra superior | Minha conta                    | Todos  | GET /api/v1/me                     | autenticado           | funciona        | e2e/acesso.spec.ts   |
| TL-SHELL-SAIR        | Barra superior | Sair                           | Todos  | —                                  | autenticado           | encerra sessão  | e2e/percurso.spec.ts |

Esqueci minha senha abre a recuperação. O código de redefinição sai só no log do servidor, então o e2e cobre o erro de código inválido e a navegação, não a troca completa. Minha conta edita e-mail e telefone. Nome e perfil ficam só leitura porque PUT /me/contato não os aceita. A ajuda da senha diz só o tamanho de 8 a 72 caracteres.

## Viagens

Figma: 8 instâncias interativas

| ID                  | Frame                        | Elemento            | Perfis                                                | Endpoint                         | Permissão                            | Estado        | Teste                     |
| ------------------- | ---------------------------- | ------------------- | ----------------------------------------------------- | -------------------------------- | ------------------------------------ | ------------- | ------------------------- |
| TL-VIAGENS-LISTA    | Viagens (consulta)           | Lista               | Diretoria, Financeiro, Gestão, Operacional | GET /api/v1/viagens              | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | funciona      | e2e/percurso.spec.ts      |
| TL-VIAGENS-PAGINA   | Viagens (consulta)           | Paginação           | Diretoria, Financeiro, Gestão, Operacional | GET /api/v1/viagens              | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | funciona      | e2e/percurso.spec.ts      |
| TL-VIAGEM-MONTAR    | Montar viagem                | Criar viagem        | Operacional                                           | POST /api/v1/viagens             | VIAGEM_GERENCIAR                     | funciona      | e2e/viagens.spec.ts       |
| TL-VIAGEM-INICIAR   | Viagem — Detalhe — Planejada | Iniciar             | Operacional                                           | POST /api/v1/viagens/{id}/iniciar | VIAGEM_GERENCIAR                    | funciona      | e2e/viagens.spec.ts       |
| TL-VIAGEM-FINALIZAR | Viagem — Detalhe — Planejada | Finalizar           | Operacional                                           | POST /api/v1/viagens/{id}/finalizar | VIAGEM_GERENCIAR                 | desabilitado  | e2e/viagens.spec.ts       |
| TL-VIAGEM-CANCELAR  | Viagem — Detalhe — Planejada | Cancelar            | Operacional                                           | POST /api/v1/viagens/{id}/cancelar | VIAGEM_GERENCIAR                  | funciona      | e2e/viagens.spec.ts       |
| TL-VIAGEM-GESTAO    | Viagem — Detalhe (Consulta)  | Iniciar, finalizar e cancelar | Gestão                                      | POST /api/v1/viagens/{id}/iniciar | VIAGEM_GERENCIAR                    | removido      | e2e/viagens.spec.ts       |
| TL-VIAGEM-MAPA      | Viagem — Detalhe             | Mapa                | Operacional, Gestão, Diretoria, Financeiro            | —                                | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | indisponível  | e2e/viagens.spec.ts       |

Administração não tem a permissão. O 403 da lista abre Sem permissão. O Motorista não abre `/viagens`: o RF-11 nomeia gestores e diretoria, e a viagem dele é `/motorista/viagem`. A API, se chamada, devolve só as viagens dele. Finalizar só existe com a viagem EM_ROTA (`Viagem.exigirStatus`). Não há POST /concluir. O mapa não é desenhado: parada e evento não trazem coordenadas.

## SLA e ocorrências

Figma: 1 instâncias interativas

| ID             | Frame             | Elemento        | Perfis                                      | Endpoint                                                                 | Permissão         | Estado   | Teste            |
| -------------- | ----------------- | --------------- | ------------------------------------------- | ------------------------------------------------------------------------ | ----------------- | -------- | ---------------- |
| TL-SLA-BUSCA   | SLA e ocorrências | Buscar pedidos  | Operacional, Gestão                         | GET /api/v1/pedidos                                                      | PEDIDO_GERENCIAR  | funciona | e2e/sla.spec.ts  |
| TL-SLA-TRILHA  | SLA e ocorrências | Trilha          | Operacional, Gestão                         | GET /api/v1/pedidos/{pedidoId}/rastreamento                              | VIAGEM_CONSULTAR  | funciona | e2e/sla.spec.ts  |
| TL-SLA-ACESSO  | SLA e ocorrências | Rota            | Diretoria, Financeiro, Motorista            | —                                                                        | —                 | removido | e2e/sla.spec.ts  |

A busca filtra a página de 20 já carregada. Os cards contam essa lista e dizem "nesta página". Pedido sem SLA responde 404 e a linha fica indisponível. A trilha funde o rastreamento com o atraso. Diretoria, Financeiro e Motorista não têm a rota.

## Custos da viagem

Figma: 4 instâncias interativas

| ID                     | Frame                       | Elemento            | Perfis                | Endpoint                                              | Permissão          | Estado   | Teste                          |
| ---------------------- | --------------------------- | ------------------- | --------------------- | ----------------------------------------------------- | ------------------ | -------- | ------------------------------ |
| TL-CUSTO-LISTA         | Custos da viagem            | Lista e totais      | Financeiro, Diretoria | GET /api/v1/viagens/{viagemId}/custos                 | CONTAS_CONSULTAR, FATURAMENTO_EMITIR ou RELATORIO_FINANCEIRO | funciona | src/testes/financeiroMoeda.test.tsx |
| TL-CUSTO-REGISTRAR     | Custos — Registrar          | Registrar custo     | Financeiro, Diretoria | POST /api/v1/viagens/{viagemId}/custos                | FISCAL_GERENCIAR   | funciona | src/testes/financeiroMoeda.test.tsx |
| TL-CUSTO-DIESEL        | Custos — Calcular diesel    | Calcular diesel     | Financeiro, Diretoria | POST /api/v1/viagens/{viagemId}/custos/diesel-estimado | FISCAL_GERENCIAR  | funciona | src/testes/financeiroMoeda.test.tsx |
| TL-CUSTO-REALIZADO     | Custos — Informar realizado | Informar realizado  | Financeiro, Diretoria | PUT /api/v1/viagens/{viagemId}/custos/{idCusto}/realizado | FISCAL_GERENCIAR | funciona | src/testes/financeiroMoeda.test.tsx |

Os valores usam `formatarMoeda`. A rota é `/viagens/:id/custos` porque o contrato exige `viagemId`.

## Minha viagem

Figma: 8 instâncias interativas

| ID                  | Frame               | Elemento           | Perfis    | Endpoint                                                        | Permissão            | Estado       | Teste                           |
| ------------------- | ------------------- | ------------------ | --------- | --------------------------------------------------------------- | -------------------- | ------------ | ------------------------------- |
| TL-MVIAGEM-VER      | Minha viagem        | Viagem atual       | Motorista | GET /api/v1/motorista/minha-viagem                              | OCORRENCIA_REGISTRAR | funciona     | e2e/motorista.spec.ts           |
| TL-MVIAGEM-INICIAR  | Minha viagem        | Iniciar viagem     | Motorista | POST /api/v1/viagens/{id}/iniciar                               | VIAGEM_GERENCIAR     | desabilitado | src/testes/minhaViagem.test.tsx |
| TL-MVIAGEM-ENTREGAR | Entrega — Confirmar | Confirmar entrega  | Motorista | POST /api/v1/motorista/minha-viagem/pedidos/{pedidoId}/entregar | OCORRENCIA_REGISTRAR | funciona     | e2e/motorista.spec.ts           |
| TL-MVIAGEM-PROBLEMA | Registrar problema  | Registrar problema | Motorista | POST /api/v1/pedidos/{pedidoId}/ocorrencias                     | OCORRENCIA_REGISTRAR | funciona     | e2e/motorista.spec.ts           |
| TL-ENTREGA-ABRIR    | Entrega — Detalhe   | Ver entrega        | Motorista | GET /api/v1/motorista/minha-viagem                              | OCORRENCIA_REGISTRAR | funciona     | e2e/entrega.spec.ts             |
| TL-ENTREGA-REGISTRO | Entrega — Confirmar | Confirmar entrega  | Motorista | POST /api/v1/motorista/minha-viagem/pedidos/{pedidoId}/entregar | OCORRENCIA_REGISTRAR | funciona     | e2e/entrega.spec.ts             |
| TL-ENTREGA-FOTO     | Erro ao enviar — Foto | Enviar foto de novo | Motorista | POST /api/v1/ocorrencias/{id}/comprovantes                   | OCORRENCIA_REGISTRAR | funciona     | e2e/entrega.spec.ts             |
| TL-ENTREGA-ULTIMA   | Entrega concluída — Última entrega | Voltar para minha viagem | Motorista | GET /api/v1/motorista/minha-viagem                 | OCORRENCIA_REGISTRAR | funciona     | e2e/entrega.spec.ts             |
| TL-PROBLEMA-FOTO    | Registrar problema — Foto pendente | Enviar foto de novo | Motorista | POST /api/v1/ocorrencias/{id}/comprovantes                      | OCORRENCIA_REGISTRAR | funciona     | e2e/entrega.spec.ts             |
| TL-SESSAO-RELOGIN   | Minha viagem        | Entrar de novo     | Todos     | —                                                               | autenticado          | relogin      | e2e/motorista.spec.ts           |

Iniciar fica visível e desabilitado: o endpoint existe, mas exige VIAGEM_GERENCIAR, que só o Operacional tem. Não há refresh token. Perto do fim das 8 horas o botão Entrar de novo apaga a sessão.

## Dashboard

Figma: 0 instâncias interativas

| ID          | Frame     | Elemento    | Perfis            | Endpoint              | Permissão            | Estado   | Teste              |
| ----------- | --------- | ----------- | ----------------- | --------------------- | -------------------- | -------- | ------------------ |
| TL-DASH-VER | Dashboard | Indicadores | Gestão, Diretoria | GET /api/v1/dashboard | DASHBOARD_VISUALIZAR | funciona | e2e/acesso.spec.ts |

Rentabilidade por rota só aparece para quem tem RELATORIO_FINANCEIRO e só se o payload trouxer a chave. Gestão não vê.

## Início

Figma: 0 instâncias interativas

| ID               | Frame  | Elemento           | Perfis      | Endpoint            | Permissão                            | Estado   | Teste              |
| ---------------- | ------ | ------------------ | ----------- | ------------------- | ------------------------------------ | -------- | ------------------ |
| TL-INICIO-STATUS | Início | Viagens por status | Operacional | GET /api/v1/viagens | VIAGEM_CONSULTAR ou VIAGEM_GERENCIAR | funciona | e2e/acesso.spec.ts |

O início não chama GET /dashboard. A contagem usa page.totalElements.

## Notificações

Figma: 1 instâncias interativas

| ID            | Frame        | Elemento         | Perfis | Endpoint                            | Permissão             | Estado   | Teste              |
| ------------- | ------------ | ---------------- | ------ | ----------------------------------- | --------------------- | -------- | ------------------ |
| TL-NOTIF-LIDA | Notificações | Marcar como lida | Todos  | POST /api/v1/notificacoes/{id}/lida | NOTIFICACAO_CONSULTAR | funciona | e2e/acesso.spec.ts |

## Minha conta

Figma: 2 instâncias interativas

| ID               | Frame       | Elemento       | Perfis | Endpoint               | Permissão   | Estado   | Teste              |
| ---------------- | ----------- | -------------- | ------ | ---------------------- | ----------- | -------- | ------------------ |
| TL-CONTA-CONTATO | Minha conta | Salvar contato | Todos  | PUT /api/v1/me/contato | autenticado | funciona | e2e/acesso.spec.ts |
| TL-CONTA-SENHA   | Minha conta | Alterar senha  | Todos  | PUT /api/v1/me/senha   | autenticado | funciona | e2e/acesso.spec.ts |

## Usuários

Figma: 6 instâncias interativas

| ID                   | Frame    | Elemento                     | Perfis        | Endpoint                            | Permissão         | Estado          | Teste             |
| -------------------- | -------- | ---------------------------- | ------------- | ----------------------------------- | ----------------- | --------------- | ----------------- |
| TL-USUARIOS-NOVO     | Usuários | Novo usuário                 | Administração | POST /api/v1/usuarios               | USUARIO_GERENCIAR | funciona        | e2e/admin.spec.ts |
| TL-USUARIOS-BUSCAR   | Usuários | Buscar                       | Administração | GET /api/v1/usuarios                | USUARIO_GERENCIAR | filtra a página | e2e/admin.spec.ts |
| TL-USUARIOS-EDITAR   | Usuários | Editar                       | Administração | PUT /api/v1/usuarios/{id}           | USUARIO_GERENCIAR | funciona        | e2e/admin.spec.ts |
| TL-USUARIOS-INATIVAR | Usuários | Inativar                     | Administração | POST /api/v1/usuarios/{id}/inativar | USUARIO_GERENCIAR | funciona        | e2e/admin.spec.ts |
| TL-USUARIOS-INATIVO  | Usuários | Inativar de conta já inativa | Administração | POST /api/v1/usuarios/{id}/inativar | USUARIO_GERENCIAR | desabilitado    | e2e/admin.spec.ts |
| TL-USUARIOS-PAGINA   | Usuários | Paginação                    | Administração | GET /api/v1/usuarios                | USUARIO_GERENCIAR | funciona        | e2e/admin.spec.ts |

A confirmação diz "Esta ação não pode ser desfeita pelo sistema". `AtualizarUsuarioRequest` não tem `ativo` nem `status`. Busca, perfil e status filtram a página carregada.

## Auditoria

Figma: 4 instâncias interativas

| ID                    | Frame     | Elemento       | Perfis                   | Endpoint              | Permissão           | Estado   | Teste             |
| --------------------- | --------- | -------------- | ------------------------ | --------------------- | ------------------- | -------- | ----------------- |
| TL-AUDITORIA-LISTA    | Auditoria | Lista          | Administração, Diretoria | GET /api/v1/auditoria | AUDITORIA_CONSULTAR | funciona | e2e/admin.spec.ts |
| TL-AUDITORIA-ENTIDADE | Auditoria | Entidade       | Administração, Diretoria | GET /api/v1/auditoria | AUDITORIA_CONSULTAR | funciona | e2e/admin.spec.ts |
| TL-AUDITORIA-USUARIO  | Auditoria | Usuário        | Administração            | GET /api/v1/usuarios  | USUARIO_GERENCIAR   | funciona | e2e/admin.spec.ts |
| TL-AUDITORIA-DETALHE  | Auditoria | Antes × Depois | Administração, Diretoria | GET /api/v1/auditoria | AUDITORIA_CONSULTAR | funciona | e2e/admin.spec.ts |

O nome de quem alterou só aparece para quem lista usuários. A Diretoria vê o id.

## Clientes

Figma: 5 instâncias interativas

| ID                      | Frame    | Elemento     | Perfis                        | Endpoint                  | Permissão                                  | Estado          | Teste             |
| ----------------------- | -------- | ------------ | ----------------------------- | ------------------------- | ------------------------------------------ | --------------- | ----------------- |
| TL-CLIENTES-NOVO        | Clientes | Novo cliente | Financeiro, Diretoria         | POST /api/v1/clientes     | CLIENTE_GERENCIAR e PRECIFICACAO_GERENCIAR | funciona        | e2e/admin.spec.ts |
| TL-CLIENTES-NOVO-GESTAO | Clientes | Novo cliente | Gestão                        | POST /api/v1/clientes     | CLIENTE_GERENCIAR e PRECIFICACAO_GERENCIAR | removido        | e2e/admin.spec.ts |
| TL-CLIENTES-VER         | Clientes | Ver          | Financeiro, Diretoria, Gestão | GET /api/v1/clientes/{id} | autenticado                                | funciona        | e2e/admin.spec.ts |
| TL-CLIENTES-EDITAR      | Clientes | Editar dados | Financeiro, Diretoria, Gestão | PUT /api/v1/clientes/{id} | CLIENTE_GERENCIAR                          | funciona        | e2e/admin.spec.ts |
| TL-CLIENTES-BUSCAR      | Clientes | Buscar       | Financeiro, Diretoria, Gestão | GET /api/v1/clientes      | autenticado                                | filtra a página | e2e/admin.spec.ts |

## Cliente — Dados e contatos

Figma: 2 instâncias interativas

| ID                  | Frame                        | Elemento        | Perfis                        | Endpoint                           | Permissão         | Estado   | Teste                        |
| ------------------- | ---------------------------- | --------------- | ----------------------------- | ---------------------------------- | ----------------- | -------- | ---------------------------- |
| TL-CLIENTE-DADOS    | Cliente — Detalhe — Dados    | Salvar dados    | Financeiro, Diretoria, Gestão | PUT /api/v1/clientes/{id}          | CLIENTE_GERENCIAR | funciona | e2e/admin.spec.ts            |
| TL-CLIENTE-CONTATOS | Cliente — Detalhe — Contatos | Salvar contatos | Financeiro, Diretoria, Gestão | PUT /api/v1/clientes/{id}/contatos | CLIENTE_GERENCIAR | funciona | src/testes/comercial.test.ts |

## Cliente — Contratos e frete

Figma: 4 instâncias interativas

| ID                  | Frame                                       | Elemento                                     | Perfis                        | Endpoint                                                                  | Permissão                                                       | Estado   | Teste                        |
| ------------------- | ------------------------------------------- | -------------------------------------------- | ----------------------------- | ------------------------------------------------------------------------- | --------------------------------------------------------------- | -------- | ---------------------------- |
| TL-CONTRATO-SALVAR  | Cliente — Detalhe — Contratos               | Salvar contrato                              | Financeiro, Diretoria         | PUT /api/v1/clientes/{id}/contratos/{idContrato}                          | PRECIFICACAO_GERENCIAR                                          | funciona | e2e/admin.spec.ts            |
| TL-CONTRATO-LEITURA | Cliente — Detalhe — Contratos               | Salvar contrato                              | Gestão                        | PUT /api/v1/clientes/{id}/contratos/{idContrato}                          | PRECIFICACAO_GERENCIAR                                          | removido | e2e/admin.spec.ts            |
| TL-FRETE-SALVAR     | Cliente — Tabela de frete                   | Salvar tabela                                | Financeiro, Diretoria         | PUT /api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete/{idTabela} | PRECIFICACAO_GERENCIAR                                          | funciona | e2e/admin.spec.ts            |
| TL-FRETE-LEITURA    | Cliente / Tabela de frete / Somente leitura | Salvar tabela                                | Gestão                        | PUT /api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete/{idTabela} | PRECIFICACAO_GERENCIAR                                          | removido | e2e/admin.spec.ts            |
| TL-FRETE-CALCULAR   | Cliente — Tabela de frete                   | Calcular                                     | Financeiro, Diretoria, Gestão | POST /api/v1/clientes/{id}/frete/calcular                                 | PRECIFICACAO_GERENCIAR, FATURAMENTO_EMITIR ou CLIENTE_GERENCIAR | funciona | e2e/admin.spec.ts            |
| TL-FRETE-FAIXA      | Cliente — Detalhe — Tabelas de frete        | Cadastre ao menos uma tabela de frete válida | Financeiro, Diretoria         | POST /api/v1/clientes/{id}/contratos/{idContrato}/tabelas-frete           | PRECIFICACAO_GERENCIAR                                          | funciona | src/testes/comercial.test.ts |

A faixa some para a Gestão. Contrato e tabela ficam desabilitados, com a nota "Somente leitura: contratos e frete são alterados pelo Financeiro". O 409 de e-mail ou CNPJ repetido aparece em faixa. O 400 vai para o campo do mapa `erros`.

## Veículos

Figma: 4 instâncias interativas

| ID                  | Frame            | Elemento        | Perfis             | Endpoint                            | Permissão       | Estado       | Teste             |
| ------------------- | ---------------- | --------------- | ------------------ | ----------------------------------- | --------------- | ------------ | ----------------- |
| TL-VEICULO-ABRIR    | Veículos         | Abrir           | Gestão, Manutenção | GET /api/v1/veiculos/{id}           | autenticado     | funciona     | e2e/frota.spec.ts |
| TL-VEICULO-BLOQUEAR | Bloquear veículo | Bloquear        | Gestão, Manutenção | POST /api/v1/veiculos/{id}/bloquear | FROTA_GERENCIAR | funciona     | e2e/frota.spec.ts |
| TL-VEICULO-LIBERAR  | Liberar veículo  | Liberar veículo | Gestão, Manutenção | POST /api/v1/veiculos/{id}/liberar  | FROTA_GERENCIAR | funciona     | e2e/frota.spec.ts |
| TL-VEICULO-MOTIVO   | Bloquear veículo | Motivo vazio    | Gestão, Manutenção | POST /api/v1/veiculos/{id}/bloquear | FROTA_GERENCIAR | desabilitado | e2e/frota.spec.ts |

O envio sem motivo não chama a API. O alerta diz "Informe o motivo."

## Manutenção

Figma: 3 instâncias interativas

| ID               | Frame                           | Elemento   | Perfis     | Endpoint                          | Permissão            | Estado   | Teste                    |
| ---------------- | ------------------------------- | ---------- | ---------- | --------------------------------- | -------------------- | -------- | ------------------------ |
| TL-PLANO-NOVO    | Manutenção — Planos preventivos | Novo plano | Manutenção | POST /api/v1/veiculos/{id}/planos | MANUTENCAO_GERENCIAR | funciona | src/testes/frota.test.ts |
| TL-PLANO-LEITURA | Veículo — Detalhe — Manutenção  | Novo plano | Gestão     | POST /api/v1/veiculos/{id}/planos | MANUTENCAO_GERENCIAR | removido | e2e/frota.spec.ts        |
| TL-ORDEM-NOVA    | Ordens de serviço               | Nova ordem | Manutenção | POST /api/v1/ordens-servico       | MANUTENCAO_GERENCIAR | funciona | e2e/frota.spec.ts        |
| TL-ORDEM-GESTAO  | Ordens de serviço               | Nova ordem | Gestão     | POST /api/v1/ordens-servico       | MANUTENCAO_GERENCIAR | removido | e2e/frota.spec.ts        |

A Gestão vê os planos no veículo, sem Novo plano e sem o link de ordens.

## Motoristas

Figma: 3 instâncias interativas

| ID                   | Frame                         | Elemento           | Perfis                     | Endpoint                               | Permissão           | Estado   | Teste             |
| -------------------- | ----------------------------- | ------------------ | -------------------------- | -------------------------------------- | ------------------- | -------- | ----------------- |
| TL-JORNADA-DESCANSO  | Motorista — Detalhe — Jornada | Registrar descanso | Administração, Operacional | POST /api/v1/motoristas/{id}/descansos | JORNADA_GERENCIAR   | funciona | e2e/frota.spec.ts |
| TL-MOTORISTA-MOTIVOS | Motorista — Detalhe           | Motivos            | Administração, Operacional | GET /api/v1/motoristas/{id}/aptidao    | MOTORISTA_GERENCIAR | funciona | e2e/frota.spec.ts |
| TL-MOTORISTA-CHIP    | Motorista — Visão do próprio  | Chip de aptidão    | Motorista                  | GET /api/v1/motoristas/meu             | autenticado         | funciona | e2e/frota.spec.ts |
| TL-MOTORISTA-LISTA   | Motorista — Visão do próprio  | Lista de motivos   | Motorista                  | GET /api/v1/motoristas/{id}/aptidao    | MOTORISTA_GERENCIAR | removido | e2e/frota.spec.ts |

## Pedidos

Figma: 4 instâncias interativas

| ID                 | Frame          | Elemento     | Perfis                | Endpoint                       | Permissão        | Estado       | Teste                        |
| ------------------ | -------------- | ------------ | --------------------- | ------------------------------ | ---------------- | ------------ | ---------------------------- |
| TL-PEDIDO-NOVO     | Pedidos        | Novo pedido  | Gestão, Operacional   | POST /api/v1/pedidos           | PEDIDO_GERENCIAR | funciona     | e2e/operacao.spec.ts         |
| TL-PEDIDO-CANCELAR | Pedido         | Cancelar     | Gestão, Operacional   | POST /api/v1/pedidos/{id}/cancelar | PEDIDO_GERENCIAR | funciona     | e2e/operacao.spec.ts         |
| TL-PEDIDO-EDITAR   | Pedido em rota | Editar       | Gestão, Operacional   | PUT /api/v1/pedidos/{id}       | PEDIDO_GERENCIAR | desabilitado | e2e/operacao.spec.ts         |
| TL-PEDIDO-JANELA   | Pedido — Novo  | Fim da janela | Gestão, Operacional  | POST /api/v1/pedidos           | PEDIDO_GERENCIAR | desabilitado | src/testes/operacao.test.ts  |
| TL-PEDIDO-PERIODO  | Pedidos        | Período      | Gestão, Operacional   | GET /api/v1/pedidos            | PEDIDO_GERENCIAR | removido     | src/testes/operacao.test.ts  |

Editar e cancelar ficam desabilitados quando o status não é anterior a EM_ROTA. O período não existe na consulta.

## Armazém

Figma: 4 instâncias interativas

| ID                  | Frame                         | Elemento         | Perfis      | Endpoint                                      | Permissão         | Estado   | Teste                        |
| ------------------- | ----------------------------- | ---------------- | ----------- | --------------------------------------------- | ----------------- | -------- | ---------------------------- |
| TL-LOTE-RECEBER     | Lotes e movimentação          | Receber lote     | Operacional | POST /api/v1/lotes                            | ARMAZEM_GERENCIAR | funciona | e2e/operacao.spec.ts         |
| TL-LOTE-MOVER       | Lotes e movimentação          | Movimentar lote  | Operacional | POST /api/v1/lotes/{id}/movimentacoes         | ARMAZEM_GERENCIAR | funciona | e2e/operacao.spec.ts         |
| TL-LOTE-GESTAO      | Lotes (Gestão, somente leitura) | Movimentar lote | Gestão     | POST /api/v1/lotes/{id}/movimentacoes         | ARMAZEM_GERENCIAR | removido | e2e/operacao.spec.ts         |
| TL-AVARIA-REGISTRAR | Avarias                       | Registrar avaria | Operacional | POST /api/v1/pedidos/{pedidoId}/avarias       | ARMAZEM_GERENCIAR | funciona | e2e/operacao.spec.ts         |
| TL-AVARIA-JUSTIFICAR | Avarias                      | Justificar       | Operacional | POST /api/v1/avarias/{id}/justificar          | ARMAZEM_GERENCIAR | funciona | e2e/operacao.spec.ts         |
| TL-AVARIA-ENCERRAR  | Avarias                       | Encerrar avaria  | Operacional | POST /api/v1/avarias/{id}/encerrar            | ARMAZEM_GERENCIAR | funciona | e2e/operacao.spec.ts         |
| TL-AVARIA-GESTAO    | Avarias (Gestão, somente leitura) | Ações        | Gestão      | POST /api/v1/avarias/{id}/justificar          | ARMAZEM_GERENCIAR | removido | e2e/operacao.spec.ts         |
| TL-AVARIA-FIM       | Avarias                       | Ação encerrada   | Operacional | POST /api/v1/avarias/{id}/encerrar            | ARMAZEM_GERENCIAR | removido | src/testes/operacao.test.ts  |

A Gestão vê a nota de somente leitura. Encerrada não tem ação. Pendente justifica; justificada encerra.

## Faturamento

Figma: 2 instâncias interativas

| ID                 | Frame         | Elemento | Perfis                | Endpoint                              | Permissão          | Estado   | Teste                     |
| ------------------ | ------------- | -------- | --------------------- | ------------------------------------- | ------------------ | -------- | ------------------------- |
| TL-FATURA-ABRIR    | Faturamento   | Abrir    | Diretoria, Financeiro | GET /api/v1/faturamentos/{id}         | RELATORIO_FINANCEIRO | funciona | e2e/financeiro.spec.ts    |
| TL-FATURA-CANCELAR | Faturamento   | Cancelar | Diretoria, Financeiro | POST /api/v1/faturamentos/{id}/cancelar | FATURAMENTO_EMITIR | funciona | src/testes/financeiro.test.ts |
| TL-FATURA-NOVA     | Faturamento   | Nova fatura | Diretoria, Financeiro | —                                   | FATURAMENTO_EMITIR | removido | e2e/financeiro.spec.ts    |

Não há POST de fatura nem lista de pedidos elegíveis. A tela não desenha Nova fatura.

## Lançamentos

Figma: 3 instâncias interativas

| ID                    | Frame        | Elemento              | Perfis                | Endpoint                               | Permissão        | Estado   | Teste                  |
| --------------------- | ------------ | --------------------- | --------------------- | -------------------------------------- | ---------------- | -------- | ---------------------- |
| TL-LANCAMENTO-LIQUIDAR | Lançamentos | Marcar como pago      | Diretoria, Financeiro | PUT /api/v1/lancamentos/{id}/liquidar  | CONTAS_CONSULTAR | funciona | e2e/financeiro.spec.ts |
| TL-LANCAMENTO-GESTAO  | Lançamentos  | Liquidar              | Gestão                | PUT /api/v1/lancamentos/{id}/liquidar  | CONTAS_CONSULTAR | removido | e2e/financeiro.spec.ts |
| TL-LANCAMENTO-DIAS    | Lançamentos  | Dias de atraso        | Diretoria, Financeiro | GET /api/v1/lancamentos                | CONTAS_CONSULTAR | indisponível | e2e/financeiro.spec.ts |

O status aparece com o texto da API. Não há Conciliado. Dias de atraso não vêm no payload.

## Relatórios

Figma: 2 instâncias interativas

| ID                | Frame      | Elemento | Perfis                | Endpoint                         | Permissão            | Estado   | Teste                     |
| ----------------- | ---------- | -------- | --------------------- | -------------------------------- | -------------------- | -------- | ------------------------- |
| TL-RELATORIO-GERAR | Relatórios | Gerar    | Diretoria, Financeiro | POST /api/v1/relatorios          | RELATORIO_FINANCEIRO | funciona | src/testes/financeiro.test.ts |
| TL-RELATORIO-BAIXAR | Relatórios | Baixar   | Diretoria, Financeiro | GET /api/v1/relatorios/{id}/arquivo | RELATORIO_FINANCEIRO | funciona | src/testes/financeiro.test.ts |

A Gestão não vê o tipo FINANCEIRO. A lista histórica do frame não existe.
