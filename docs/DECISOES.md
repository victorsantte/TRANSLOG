# Premissas e decisões

Fonte da verdade: `docs/translog-especificacao.md`. Convenções e decisões D1-D11: `.cursor/rules/translog.mdc` (não repetidas aqui).

## Conferência do documento (Etapa 1)

28 RF (RF-01 a RF-28), 14 NF (NF-01 a NF-14), 17 RN (RN-01 a RN-17) e 61 tabelas no dicionário. Contagens conferem com o esperado.

## Versões

| Item | Versão |
|---|---|
| Java (LTS mais recente suportada pelo Spring Boot) | 25 |
| Spring Boot | 4.1.2 |
| Maven (wrapper) | 3.10.1 |
| springdoc-openapi-starter-webmvc-ui | 3.2.0 |
| JaCoCo | 0.8.16 |
| PostgreSQL (docker-compose e Testcontainers) | 17 |
| RabbitMQ (docker-compose e Testcontainers) | 4 (management) |

Hibernate, Flyway, JUnit 5, Mockito e Testcontainers vêm geridos pelo Spring Boot.

## Decisões

- Maven com wrapper em `backend/`; artefato `com.translog:translog-backend`.
- JaCoCo gera relatório no `verify` (`backend/target/site/jacoco`) e falha o build se linhas ou ramos de qualquer pacote `com.translog.*.domain` ficarem abaixo de 100% (critério 1.9). Sem exclusões.
- Entidades JPA podem carregar anotações JPA (simplificação aceita).
- `ddl-auto: none`; o esquema vem só de migrações Flyway (`db/migration`, ainda vazio nesta etapa).
- Perfil `dev` aponta para o `docker-compose.yml` (PostgreSQL e RabbitMQ locais, credenciais de desenvolvimento `translog`/`translog`).
- Spring Security com a configuração padrão do Boot por enquanto; a autenticação do documento fica para a etapa de IAM.
- O teste de contexto usa Testcontainers (PostgreSQL e RabbitMQ), então `./mvnw verify` exige Docker em execução.

## Etapa 2 - banco de dados

- Migrations Flyway em `backend/src/main/resources/db/migration`: V1 IAM e base (13 tabelas), V2 comercial e WMS (14), V3 frota e motoristas (11), V4 viagens e rastreabilidade (9), V5 financeiro e notificações (14) = 61 tabelas. V6 carrega os municípios e V7 traz os seeds. Não há ciclo de FK, então nenhuma FK foi adiada.
- Convenções: PK `BIGINT GENERATED ALWAYS AS IDENTITY`; `version BIGINT NOT NULL DEFAULT 0`; `public_id UUID DEFAULT gen_random_uuid()`; todas as FKs com `ON DELETE RESTRICT`; um índice por FK (exceto quando já coberta por PK ou UNIQUE); domínios controlados viram `CHECK (col IN (...))`.
- Decisões D1 a D8 e D10 aplicadas onde o documento ainda estava como antes (ver `INCONGRUENCIAS.md`). D9 e D11 ficam para as etapas de regra de negócio.
- `endereco.codigo_ibge` é NOT NULL desde o início (o "NULL durante a migração" do documento só vale para uma base com dados anteriores).
- CHECKs adicionais que o dicionário descreve só no texto da coluna ("obrigatório quando...") e que foram reproduzidos: `pedido_transporte.id_tomador` (quando o tomador não é remetente nem destinatário), `ordem_servico.id_plano` (obrigatório se PREVENTIVA, nulo se CORRETIVA), `motorista.motivo_inaptidao` e `empresa_terceirizada`, `plano_manutencao` (km e data da última manutenção juntos ou ambos nulos), `escala_descanso.horas_descanso_cumpridas` (se liberado), `documento_fiscal` (protocolo e data de autorização se AUTORIZADO; XML obrigatório para CT-e e MDF-e). Regras que dependem da data atual ou de outras tabelas ficam na aplicação.
- `log_auditoria`: particionada por mês em UTC, com 12 partições (2026-11 a 2027-10) e partição DEFAULT, sem rotina automática. Imutável (RN-17) por trigger que bloqueia UPDATE e DELETE (nível de linha, herdado pelas partições) e TRUNCATE (nível de comando, criado em cada partição). Novas partições devem ser criadas à mão, com o trigger de TRUNCATE. Descartar partição antiga (retenção) continua permitido.
- Índices únicos parciais em `viagem`: `ux_viagem_veiculo_ativa` e `ux_viagem_motorista_ativa` (status PLANEJADA ou EM_ROTA).
- Municípios: o dataset do IBGE estava acessível (API de localidades), então `db/data/municipios_ibge.csv` traz os 5.571 municípios, carregados pela migration Java `V6__CargaMunicipios`. Códigos vêm direto do IBGE; nada foi inventado. O documento cita cerca de 5.570 linhas.
- Seeds (V7): 7 perfis (nomes do documento), 20 permissões e `perfil_permissao` básicos (Diretoria herda todas as do Financeiro), e uma `regra_jornada` padrão (direção 10h, jornada 12h, descanso 11h, vigência desde 2026-01-01; valores editáveis, premissa). Sem setor, usuário nem dados de demonstração.
- Mapeamento provisório de atores para os 7 perfis (D9, a refinar na etapa de IAM): SysAdmin e RH para Administração; coordenador de armazém para Operacional; gestor de logística para Gestão; mecânico para Manutenção.
- Dados de demonstração ficam fora das migrations, na pasta `backend/src/main/resources/db/dev` (vazia por enquanto).
- Teste `MigracoesFlywayTest` (Testcontainers, sem Spring): 61 tabelas, seeds e municípios; UPDATE, DELETE e TRUNCATE em `log_auditoria` falham; o índice parcial impede o mesmo veículo (e o mesmo motorista) em duas viagens ativas. Está em três métodos na mesma classe, com um único container.

## Etapa 3 - contexto IAM e base comum

- Pacotes `com.translog.comum` e `com.translog.iam`, cada um com `api`, `application`, `domain` e `infrastructure`. Entidades JPA ficam em `domain`.
- Autenticação: login por e-mail e senha (BCrypt), JWT HS256 só de acesso (sem refresh), validade de 60 min. Segredo em `TRANSLOG_JWT_SECRET` (mínimo 32 bytes; há um padrão só para desenvolvimento). Claims: e-mail, perfil, permissões efetivas e estabelecimentos.
- Autorização por permissões do perfil (`perfil_permissao`), via `@PreAuthorize("hasAuthority(...)")`. Diretoria recebe também as permissões do Financeiro, calculado no login (`PoliticaDePermissoes`). Mudanças de perfil valem a partir do próximo login. 401 sem credencial e 403 sem permissão, ambos em ProblemDetail.
- Em endpoint com corpo, a validação do corpo (400) acontece antes da checagem de permissão (403) do `@PreAuthorize`; o teste de 403 usa corpo válido.
- Estabelecimentos: o usuário só lista os vinculados em `usuario_estabelecimento`; a lista também vai no token (`UsuarioAutenticado.podeAcessarEstabelecimento`).
- Usuários (RN-01): só quem tem `USUARIO_GERENCIAR` cria, edita e inativa; não há exclusão. E-mail em minúsculas e único. O próprio usuário altera e-mail, telefone e senha em `/api/v1/me` (senha exige a atual).
- Recuperação de senha: código de 8 caracteres, válido por 15 min (`codigo-redefinicao-minutos`), uso único; só o hash BCrypt é gravado. O "envio" é uma linha de log INFO (`LogEnviadorDeCodigo`), sem SMTP. A solicitação responde 202 mesmo se o e-mail não existir, para não revelar contas.
- Administrador inicial: como os seeds não criam usuário nem setor, `CriadorDoAdministrador` cria o setor "Administração" e o administrador quando `translog.bootstrap.admin-email` e `admin-senha` estão definidos e não há usuários. No perfil `dev`: `admin@translog.local` / `Admin@12345`. Em produção a propriedade fica vazia.
- Auditoria (RF-28, RN-17): `Auditor.registrar(RegistroAuditoria)` é o único ponto de escrita em `log_auditoria` (`JdbcClient`, pois a tabela é particionada e imutável). `SanitizadorAuditoria` mascara como `[PROTEGIDO]` qualquer chave com senha, hash, token, cpf ou cnh (e `numero` de `documento_motorista`). A consulta `GET /api/v1/auditoria` é somente leitura e exige `AUDITORIA_CONSULTAR` (Administração e Diretoria).
- Motorista só acessa os próprios dados (NF-02): regra reutilizável `AcessoAosProprios` (permitido se tem a permissão ampla ou se o id é o dono do recurso).
- Base comum: `TratadorDeErros` (ProblemDetail; 400 validação, 404, 409 conflito ou versão otimista, 422 regra de negócio), paginação por `Pageable` com `PageSerializationMode.VIA_DTO`, CORS para `/api/**` só se `translog.cors.origens-permitidas` estiver definido (dev: localhost 5173 e 3000), OpenAPI com esquema `bearer-jwt` (docs liberadas sem autenticação).
- Armazenamento de arquivos: `ArmazenamentoArquivos` grava em disco (`translog.armazenamento.diretorio`, padrão `storage`, fora do git) com nome UUID e registra em `arquivo` (nome original, MIME, tamanho, SHA-256). Arquivo vazio é recusado. Ainda sem endpoint HTTP; será usado nas etapas seguintes.
- Testes: unitários de domínio (herança Diretoria-Financeiro, inativação, expiração do código, sanitização, acesso aos próprios) com 100% de linhas e ramos em `iam.domain` e `comum.domain` já só com os unitários; integração (`IamIntegracaoTest`, Testcontainers) cobre 401, 403, login, recuperação de senha, auditoria e OpenAPI. O gate automático do JaCoCo continua para a Etapa 9.

## Etapa 4 - comercial, frota e motoristas

Pacotes `com.translog.comercial`, `com.translog.frota` e `com.translog.motoristas` (api, application, domain, infrastructure). Os contextos não acessam repositórios uns dos outros. A aptidão devolve `Aptidao(apto, motivos)` (em `comum.domain`) e é exposta aos viagens pelas interfaces `VeiculoAptoParaViagem` e `MotoristaAptoParaViagem`.

### Comercial (RF-03, RF-04, RN-02)

- Cadastro do cliente: `POST /api/v1/clientes` cria cliente, contatos, um contrato e uma tabela de frete numa única transação. O cliente só é salvo com ao menos uma tabela de frete válida (ativa e com ao menos uma regra); sem isso, 422. A exclusão da última tabela também é recusada. CNPJ e número do contrato são únicos (409). O CNPJ aceita o formato alfanumérico (12 posições + 2 dígitos).
- Permissões (D9): criar cliente exige `CLIENTE_GERENCIAR` e `PRECIFICACAO_GERENCIAR` (Financeiro e Diretoria), pois já nasce com contrato e tabela de frete (RN-02). Gestão (só `CLIENTE_GERENCIAR`) edita apenas dados cadastrais e contatos. Contratos, tabelas e regras exigem `PRECIFICACAO_GERENCIAR`. O cálculo (simulação) aceita também `FATURAMENTO_EMITIR`.
- Contrato: SLA em horas (maior que zero), percentual de alerta (padrão 20%, D11) e de multa entre 0 e 100.
- Seleção da regra (`CalculadoraDeFrete`, o documento não dá o algoritmo): entre as tabelas ativas e vigentes na data (padrão: hoje), usa a de vigência iniciada mais recentemente; dentro dela, a primeira regra cujas UFs de origem e destino coincidem e cuja faixa de peso (mínimo e máximo inclusivos) contém o peso. Se nenhuma servir, 422. A vigência do contrato não entra na escolha, só a da tabela.
- Fórmulas (premissa): FIXO = `valor_base`; POR_KM = `valor_por_km` x km; POR_KG = `valor_por_kg` x kg; MISTO = `valor_base` + POR_KM + POR_KG. Ad valorem (em todos os tipos) = valor da mercadoria x `percentual_ad_valorem` / 100. Total = frete + ad valorem. Arredondamento HALF_UP com duas casas. Valores monetários ausentes valem zero e cada tipo exige o seu valor maior que zero.
- Ao alterar uma tabela, as regras enviadas substituem as atuais.

### Frota (RF-12 a RF-15, RN-10, RN-11)

- Placa (padrão antigo ou Mercosul), RENAVAM e chassi são únicos (409). Veículo terceirizado exige proprietário (422). O veículo é identificado pelo `public_id` (UUID) na API.
- Documentos (IPVA e licenciamento): a situação é calculada pelo vencimento: vencido quando a data já passou (VENCIDO), PENDENTE quando vence em até 30 dias, senão REGULAR. Registrar o mesmo tipo e exercício atualiza o vencimento.
- Validação de documentos com dados simulados (`SimuladoConsultaDocumentosVeiculo`, sem DETRAN): o último dígito do RENAVAM define o cenário (0 a 4: em dia, 200 dias; 5 a 7: vencem em 15 dias, PENDENTE; 8 e 9: vencidos há 20 dias). O resultado é gravado como documentos do veículo. A troca por um órgão real exige apenas outra implementação da porta `ConsultaDocumentosVeiculo`.
- Plano de manutenção: `km_proxima` e `data_proxima` são NOT NULL no dicionário mesmo quando o critério usa só uma dimensão; a dimensão que o critério não usa recebe um valor-limite que nunca vence (data 9999-12-31 ou km 2.147.483.647; a API devolve nulo para ela). Km e data da última manutenção devem vir juntos. Status: VENCIDO quando o km atual ultrapassa o km da próxima ou a data da próxima já passou; PROXIMO_VENCIMENTO a 1.000 km ou 30 dias do vencimento; senão EM_DIA. Atualizar o km do veículo e a rotina diária recalculam o status.
- Aptidão do veículo (RN-10, RN-11, RF-12): inapto, com todos os motivos listados, se estiver BLOQUEADO, em MANUTENCAO ou INATIVO, se tiver documento IPVA ou licenciamento vencido, se tiver plano de manutenção VENCIDO (incluído por RF-12), OS aberta (ABERTA ou EM_ANDAMENTO) ou OS aberta com defeito crítico. EM_VIAGEM não é bloqueio de aptidão aqui (a etapa de viagens trata a disponibilidade). Ausência de documentos cadastrados não bloqueia (o documento não diz que bloqueia).
- Bloqueio manual exige motivo. Defeito crítico na OS bloqueia o veículo automaticamente. RN-11: o bloqueio só sai por `/liberar` e é recusado enquanto houver OS aberta; concluir a OS não libera sozinho um veículo BLOQUEADO (a liberação é uma ação explícita), mas devolve a DISPONIVEL o veículo em MANUTENCAO se não restar outra OS aberta. Abrir uma OS não crítica coloca o veículo DISPONIVEL em MANUTENCAO.
- OS: número `OS-AAAAMMDD-` + 6 caracteres aleatórios (único). A OS preventiva exige o plano do mesmo veículo; concluí-la atualiza o plano (km e data da última manutenção passam a ser o km atual e hoje; recalcula a próxima). Cancelar uma OS não devolve peças ao estoque (não há devolução no documento).
- Peças: a baixa acontece ao registrar o item na OS; estoque insuficiente é 422 e o estoque nunca fica negativo (a coluna também tem CHECK). Item só em OS aberta. O custo unitário do item é o da peça no momento da baixa.
- Permissões: leituras para qualquer usuário autenticado; escritas de veículo exigem `FROTA_GERENCIAR` (Gestão e Manutenção); planos, OS e peças exigem `MANUTENCAO_GERENCIAR` (Manutenção).

### Motoristas (RF-16 a RF-18, RN-12)

- CPF com dígitos verificadores, normalizado para 11 dígitos e único (409). Um usuário só tem um motorista, e o usuário deve existir e estar ativo. Terceirizado exige a empresa. O motorista é identificado pelo `public_id`.
- Documentos: CNH (exige categoria) e exame toxicológico, com validade; situação VALIDO ou VENCIDO calculada pela data. O vigente é o de maior validade do tipo. CNH, categoria e número só aparecem em `GET /{id}/documentos`, aberto a `MOTORISTA_GERENCIAR` ou ao próprio motorista; listagem e ficha trazem o CPF só para quem gerencia ou para o dono. Auditoria nunca grava CPF nem número de documento (sanitizador da Etapa 3).
- Aptidão (RF-16, RN-12): inapto se estiver inativo, marcado como INAPTO (com o motivo), sem CNH ou sem exame toxicológico válido (os dois são exigidos, a validade vale até o dia do vencimento inclusive), com limite diário de direção ou de jornada excedido (comparação estrita: igual ao limite ainda é permitido) ou com descanso em andamento.
- Janela de jornada: as últimas 24 h a partir de agora; se houver descanso encerrado e liberado (cumpriu o mínimo da regra), só contam os registros posteriores ao fim dele. Horas de direção usam as horas informadas ou o intervalo do registro; jornada soma os registros do tipo JORNADA.
- Regra de jornada padrão (seed da Etapa 2): direção 10 h, jornada 12 h, descanso 11 h. É editável em `/api/v1/regras-jornada` (`JORNADA_GERENCIAR`, Administração e Operacional); vale a regra do motorista ou, se não houver, a ativa mais recente.
- `registro_jornada.id_viagem` é NOT NULL, mas o contexto de viagens só chega na Etapa 5: o registro de jornada resolve a viagem pelo `public_id` por uma porta (`ResolvedorDeViagem`) a viagem inexistente dá 404. Na Etapa 5 o adaptador JDBC provisório foi substituído por `ResolvedorDeViagemPorRepositorio` (contexto de viagens).

### Rotinas diárias e demais

- `@Scheduled` (UTC), configurável por `translog.rotinas.recalculo-diario-cron`: frota às 03:10 (situação dos documentos e status dos planos) e motoristas às 03:15 (situação dos documentos). Também podem ser chamadas diretamente (`executar()`), como nos testes.
- Campos opcionais `defeitoCritico` (OS) e `principal` (contato) assumem falso quando omitidos.
- Testes: unitários de domínio (aptidão de veículo e motorista, uma verificação por motivo de bloqueio, calculadora de frete, baixa de peças) com 100% de linhas e ramos em `comercial.domain`, `frota.domain`, `motoristas.domain` (e `iam`/`comum`) só com os unitários; integração (Testcontainers) de cadastro completo de cliente, de veículo e de motorista. `IntegracaoBase` passou para `com.translog.testes` com os auxiliares de login e usuários.

## Etapa 5 - wms e viagens

Pacotes `com.translog.wms` e `com.translog.viagens` (api, application, domain, infrastructure). Os contextos continuam sem acessar repositórios uns dos outros: o viagens usa as interfaces `PedidosParaViagem`, `CentrosParaViagem`, `AvariasDosPedidos` (implementadas no wms), `VeiculoDaViagem` (frota, além de `VeiculoAptoParaViagem`), `MotoristaDaViagem` (motoristas, além de `MotoristaAptoParaViagem`) e eventos síncronos do Spring (`PedidoCancelado`, `PedidoAlterado`, `ViagemConcluida`), todos na mesma transação. Clientes e estabelecimentos são validados por `ConsultaClientes` e `ConsultaEstabelecimentos`.

### WMS (RF-05 a RF-08, RN-03)

- CD, docas e posições de estoque são CRUD simples (`ARMAZEM_GERENCIAR` escreve). Código de doca e de posição são únicos por CD (409). A exclusão de doca ou posição já usada em movimentação ou lote é recusada pelo banco (409). Posição guarda no máximo um lote e o lote não pode exceder `capacidade_max_kg` (igual é permitido).
- Endereços e partes (remetente, destinatário, tomador) chegam inline no pedido e são reaproveitados quando idênticos (partes pelo documento). O município é validado pelo código IBGE.
- Pedido de transporte: nasce AGUARDANDO_CONSOLIDACAO, com itens (peso, volume e valor declarado positivos), janela de entrega válida (início antes do fim e fim no futuro) e tipo de carga SECA, REFRIGERADA ou PERIGOSA. O número é `PT-AAAAMMDD-` + 6 caracteres aleatórios. O tomador REMETENTE ou DESTINATARIO dispensa a parte tomadora; EXPEDIDOR, RECEBEDOR e OUTRO a exigem.
- Transições (`StatusPedido`): AGUARDANDO_CONSOLIDACAO para CONSOLIDADO ou CANCELADO; CONSOLIDADO para EM_ROTA, CANCELADO ou de volta a AGUARDANDO_CONSOLIDACAO (viagem cancelada, premissa não escrita no documento); EM_ROTA para ENTREGUE, AVARIADO ou DEVOLVIDO. Os estados finais não saem. O pedido final (ENTREGUE, AVARIADO, DEVOLVIDO) é definido pela ocorrência da Etapa 6 (`registrarEntrega`, `registrarAvaria`, `registrarDevolucao`); finalizar a viagem não altera o status dos pedidos.
- Edição e cancelamento (RF-06, RN-03): permitidos até antes de EM_ROTA; EM_ROTA bloqueia origem, destino e itens (422). Editar um pedido CONSOLIDADO recalcula a viagem (RN-04 e RN-06 valem de novo; se estourar, 422 e nada é salvo). Cancelar um pedido de viagem PLANEJADA tira o pedido da viagem, recalcula peso, volume, percentual e roteiro (RN-09) e a viagem fica vazia se era o último pedido (não inicia, mas pode ser cancelada).
- Lote e movimentação interna (RF-07): o lote nasce RECEBIDO para pedido AGUARDANDO_CONSOLIDACAO ou CONSOLIDADO. RECEBIMENTO (guarda na posição de destino), TRANSFERENCIA (troca de posição, libera a anterior) e EXPEDICAO (libera a posição). Separação só de lote ARMAZENADO. Doca, posição e pedido devem ser do mesmo CD e a doca não pode estar INTERDITADA. Reproduz os CHECKs do banco: ARMAZENADO e EM_SEPARACAO têm posição; RECEBIDO e EXPEDIDO não; origem e destino da movimentação conforme o tipo. Observação vazia vira "Sem observação".
- Avaria (RF-08, RN-08): registrada para um lote do pedido, nasce PENDENTE e sem justificativa; evidência opcional por upload multipart (o arquivo vai para `ArmazenamentoArquivos` e a tabela `arquivo`, limite de 10 MB). `justificar` vale só para avaria PENDENTE (JUSTIFICADA) e `encerrar` para PENDENTE ou JUSTIFICADA (ENCERRADA); ambos exigem justificativa e gravam a data de tratamento. Só PENDENTE conta como pendência na finalização da viagem.
- Cadastro de avaria do WMS (Etapa 5, RF-08): operador escolhe explicitamente o lote vinculado via seletor, pré-selecionado com o lote mais recente (maior id) quando há múltiplos lotes no mesmo pedido; não há critério automático cego — decisão tomada em 28/11/2026, contexto: pedidos podem ter múltiplos lotes porque não há UNIQUE por pedido e 'Receber lote' pode repetir antes de EM_ROTA.

### Viagens (RF-09 a RF-11, RN-04 a RN-09)

- Criação (`POST /api/v1/viagens`, `VIAGEM_GERENCIAR`): pedidos AGUARDANDO_CONSOLIDACAO do mesmo CD da viagem (o CD deve estar ativo), mais veículo e motorista. Lista de pedidos repetidos é 422. Veículo ou motorista já em viagem PLANEJADA ou EM_ROTA é 409 (também garantido por índices únicos parciais do banco). Aptidão (RN-07, RN-10, RN-12) vem das interfaces e a mensagem junta todos os motivos do veículo e do motorista.
- RN-04: soma de peso e de volume contra a capacidade do veículo; igual à capacidade é permitido, 1 kg ou 0,001 m³ acima é 422. `capacidade_utilizada_pct` é o maior entre os percentuais de peso e de volume, com duas casas.
- RN-06 (premissa, o documento não detalha o critério): carga PERIGOSA só viaja com outras PERIGOSAS; peso é limitado pela RN-04, destinos diferentes são o objetivo da consolidação e a janela de entrega já é validada no pedido.
- Concorrência: os pedidos são travados (`SELECT ... FOR UPDATE`, em ordem de id) ao consolidar; quem chega depois enxerga CONSOLIDADO e recebe 409. Além do lock, o pedido e a viagem têm `@Version`, e `OptimisticLockingFailureException` também vira 409.
- Roteiro (RF-10, D8): paradas de COLETA (origens diferentes do CD) e depois de ENTREGA (destinos), cada endereço uma vez, ordenadas por vizinho mais próximo pela distância de Haversine em linha reta a partir do CD, sem retorno. Horários previstos a 60 km/h constantes. `sequencia_sugerida` guarda a ordem do sistema; `PUT /{id}/roteiro` recebe os ids de todas as paradas pendentes na nova ordem (nem a mais, nem a menos, sem repetição) e grava em `sequencia`, recalculando distância e horários. Ao iniciar, paradas sem ordem manual assumem a sugerida. Qualquer recálculo (RN-09, edição de pedido) volta ao roteiro sugerido e descarta a ordem manual.
- Início (RN-07, RN-14): só viagem PLANEJADA com ao menos um pedido ativo; revalida aptidão de veículo e motorista e consulta `DocumentosFiscaisDaViagem` (contexto financeiro, com `translog.fiscal.exigir-antes-de-iniciar=true`). Em seguida viagem e pedidos passam a EM_ROTA e o veículo a EM_VIAGEM (DISPONIVEL é exigido).
- Cancelamento: só viagem PLANEJADA; pedidos voltam a AGUARDANDO_CONSOLIDACAO, paradas ficam CANCELADA e veículo e motorista ficam livres.
- Finalização (RN-05, RN-08): viagem EM_ROTA; cada pedido ativo precisa de ocorrência final (ENTREGUE, AVARIA ou DEVOLUCAO) e nenhum pode ter avaria PENDENTE. RN-05 (avaria sem tratamento só barra pedido AVARIADO) está contida na RN-08 (nenhuma avaria pendente em nenhuma carga): são consistentes, vale a mais ampla e não há entrada em INCONGRUENCIAS.md. A ocorrência final vem de `OcorrenciasDaViagem`, implementada pela rastreabilidade (ENTREGUE, AVARIA e DEVOLUCAO são finais; ATRASO não; o adaptador JDBC provisório foi removido na Etapa 6). Ao concluir: viagem CONCLUIDA, veículo DISPONIVEL com `km_atual` somado da distância prevista arredondada (premissa: não há odômetro real), planos de manutenção recalculados e evento `ViagemConcluida` publicado. A liberação do motorista é implícita (não há status de motorista em viagem; a regra de viagem ativa deixa de se aplicar).
- Consulta (RF-11): lista paginada com filtros por cliente (viagens com algum pedido ativo do cliente), período (data de saída prevista, em UTC, `de` e `ate` inclusivos), status e motorista; detalhe com roteiro, pedidos, veículo e motorista. O perfil Motorista vê apenas as próprias viagens (a lista ignora o filtro de motorista; o detalhe de outra viagem dá 403). Leitura exige `VIAGEM_CONSULTAR` ou `VIAGEM_GERENCIAR`; escrita, `VIAGEM_GERENCIAR`.
- A viagem é identificada pelo `public_id`; o código é `VG-AAAAMMDD-` + 6 caracteres aleatórios.

### Testes

- Unitários (sem Spring nem banco): `wms.domain` e `viagens.domain` com 100% de linhas e ramos, cobrindo RN-04 a RN-09 e os casos de borda (exatamente na capacidade, 1 kg acima, pedido cancelado, avaria pendente, pedido EM_ROTA bloqueado, dois consolidando o mesmo pedido no domínio), além de `Localizacao`, `Validacoes` e as novas transições do `Veiculo`.
- Integração (`ViagensIntegracaoTest`, Testcontainers): fluxo criar, iniciar e finalizar (inclui jornada com viagem real, evento `ViagemConcluida`, avaria com evidência), RN-09 com recálculo, edição de pedido consolidado, cancelamento da viagem, RN-06, motorista inapto, duas consolidações concorrentes (um 201 e um 409), consulta com filtros e visão do motorista, armazém e OpenAPI.

## Etapa 6 - rastreabilidade

### Trilha, ocorrências e SLA (RF-19, RN-05, RN-08, RN-15)

- Integração entre contextos: o WMS publica `StatusDoPedidoAlterado` (síncrono, mesma transação) em toda mudança de status do pedido (registro, consolidação, liberação, início de rota, desfecho e cancelamento). A rastreabilidade escuta esse evento para a trilha (`evento_rastreamento`) e para o SLA. Ela fala com os outros contextos só por interfaces: `PedidosParaRastreabilidade` (WMS), `ViagensParaRastreabilidade` (viagens) e `ContratosParaSla` (comercial); `OcorrenciasDaViagem` (viagens) passou a ter a implementação real.
- Trilha: um registro por mudança de status, com usuário e viagem. O registro do pedido usa `status_anterior = 'NOVO'` (premissa: a coluna é NOT NULL e o pedido ainda não tinha status). A viagem só aparece quando o pedido já está vinculado a ela: o evento CONSOLIDADO sai antes da viagem existir e fica sem viagem. Não há eventos `ATUALIZACAO_SLA` da rotina, porque `evento_rastreamento.id_usuario` é NOT NULL e a rotina não tem usuário.
- Ocorrência: só com pedido e viagem EM_ROTA. ENTREGUE leva o pedido a ENTREGUE; AVARIA a AVARIADO e cria a avaria PENDENTE (RN-08) sobre o último lote do pedido, ou sobre um lote EXPEDIDO criado na hora quando a carga saiu sem lote registrado (premissa); DEVOLUCAO a DEVOLVIDO; ATRASO só registra e recalcula o SLA na hora. ENTREGUE, AVARIA e DEVOLUCAO publicam `DesfechoDeCargaRegistrado` (a Etapa 7 usa para faturar).
- Coordenadas: `latitude` e `longitude` são NOT NULL na tabela e opcionais no pedido da API. Informadas, vêm as duas (senão 422); omitidas, vale o destino do pedido (premissa). `descricao` é obrigatória.
- Idempotência: o pedido é travado (`FOR UPDATE`) e a ocorrência é única por pedido, viagem e tipo. Repetir devolve a ocorrência original com 200 (a primeira vez dá 201), sem repetir o efeito, o evento nem o comprovante. Consequência assumida: uma segunda ATRASO do mesmo pedido na viagem não cria registro novo.
- Comprovantes (foto, assinatura, documento): JPEG, PNG ou PDF no armazenamento de arquivos. `nome_recebedor` e `documento_recebedor` são obrigatórios em todo comprovante (colunas NOT NULL; máximos de 100 e 20 caracteres). Podem ser enviados junto da entrega (`entregar`) ou depois, em `/ocorrencias/{id}/comprovantes`.
- Acesso: registrar e anexar exigem `OCORRENCIA_REGISTRAR` (Operacional e Motorista); consultar aceita também `VIAGEM_CONSULTAR`, `VIAGEM_GERENCIAR`, `PEDIDO_GERENCIAR` e `RELATORIO_OPERACIONAL`. O perfil Motorista só registra e lê pedidos das próprias viagens (403 nos demais).
- Motorista (NF-07): `GET /api/v1/motorista/minha-viagem` devolve a viagem PLANEJADA ou EM_ROTA do motorista com as entregas na ordem prevista; `POST .../pedidos/{pedidoId}/entregar` registra ENTREGUE numa chamada, com descrição, coordenadas e comprovante opcionais (sem arquivo, não há comprovante).
- SLA: um `sla_acompanhamento` por pedido, criado quando ele é consolidado em uma viagem. Premissa do início do relógio: o prazo limite é o instante da consolidação somado a `prazo_sla_horas` do contrato vigente do cliente nesse dia (havendo mais de um, o de início mais recente); a tabela não tem coluna de início. Sem contrato vigente, o pedido não tem SLA. O SLA é descartado quando o pedido volta a AGUARDANDO_CONSOLIDACAO (viagem cancelada) ou é cancelado, e começa de novo numa nova consolidação.
- Cálculo (`CalculadoraDeSla`): `tempo_restante_pct` é o tempo que falta sobre o prazo total, de 0 a 100, truncado em duas casas (nunca arredondado para cima). EM_RISCO quando o percentual é menor que `percentual_alerta_sla` (igual ainda é NO_PRAZO; contrato sem percentual usa 20%); VIOLADO só depois do prazo limite (no instante exato ainda não); CONCLUIDO no desfecho, com `data_entrega_real` e `entregue_no_prazo` (entrega até o limite, inclusive; avaria e devolução concluem mas nunca contam como no prazo) e `tempo_restante_pct` nulo.
- Rotina (`RotinaSla`, cron `translog.rotinas.sla-cron`, padrão a cada 5 minutos em UTC): recalcula os SLAs NO_PRAZO, EM_RISCO e VIOLADO e publica `AlertaDeSla` uma vez por mudança para EM_RISCO ou VIOLADO (D11). As linhas de SLA são lidas com trava de escrita, para a rotina e a entrega não se sobreporem.

### Testes

- Unitários (sem Spring nem banco): `rastreabilidade.domain` com 100% de linhas e ramos: cálculo de SLA (limite exato, atraso, no prazo, alerta, truncamento), conclusão, efeito de cada tipo de ocorrência, coordenadas, duplicidade (idempotência), comprovante e trilha; mais o lote EXPEDIDO do WMS.
- Integração (`RastreabilidadeIntegracaoTest`, Testcontainers): ocorrência, pedido, trilha, SLA e fechamento da viagem de ponta a ponta (ENTREGUE, ATRASO, AVARIA e DEVOLUCAO, repetição sem duplicar, avaria pendente barrando a viagem); acesso do motorista e validações; rotina de SLA com alertas; cancelamento descartando o SLA; OpenAPI.

## Etapa 7 - financeiro

Pacote `com.translog.financeiro` (api, application, domain, infrastructure). O financeiro não acessa repositórios de outros contextos: usa `ContratosParaFaturamento`, `PedidosParaFinanceiro`, `ViagensParaFinanceiro`, `AtrasosDePedidos` e o evento síncrono `ViagemConcluida` (mesma transação: falha no listener desfaz a finalização).

### Faturamento (RF-20, RN-13)

- Gatilho na conclusão da viagem, um faturamento por cliente com pedidos ativos. Só gera quando todos os pedidos do cliente na viagem têm status definitivo (ENTREGUE, DEVOLVIDO ou AVARIADO). ENTREGUE e DEVOLVIDO entram na cobrança; AVARIADO é definitivo, mas não gera cobrança automática. Se só houver AVARIADO, não há faturamento.
- Frete pela `CalculadoraDeFrete` do contrato vigente na data de fim da viagem (UTC); multa de SLA = percentual do contrato sobre o frete dos pedidos ENTREGUES com SLA concluído após o prazo (`SlaPedido.atrasada()`). Total = frete menos multa.
- Um item por pedido cobrado; número `FAT-AAAAMMDD-` + 6 caracteres. Idempotência: `(id_viagem, id_cliente)` único; evento repetido não duplica. Lançamento a receber nasce com vencimento D+30 (premissa).
- Cancelamento (auditoria emissão/cancelamento): só EMITIDO; remove lançamentos RECEBER não liquidados; conflito se já liquidado.

### Custos e lançamentos (RF-20, RF-21, D2)

- Custos da viagem: estimado ao cadastrar, realizado uma vez; ao registrar realizado gera lançamento PAGAR (descrição truncada em 150 caracteres).
- Lançamentos: consulta com filtros por status, tipo e período de vencimento (`CONTAS_CONSULTAR` / `RELATORIO_FINANCEIRO`, RN-16). Liquidação manual informa data. Rotina (`RotinaLancamentos`, cron `translog.rotinas.lancamentos-cron`, 03:20 UTC) marca PENDENTE vencido como ATRASADO.

### Espelho fiscal (RF-22, D10)

- Gerado somente para viagem PLANEJADA; nova versão substitui a anterior (SUBSTITUIDO). CONCLUIDO (retorno fiscal completo) não substitui.
- Dados em JSON; checklist de pendências: CIOT, vale-pedágio, partes, veículo, motorista, carga e frete por pedido (premissa: itens exatos não listados no documento). O que bloqueia a geração e o PDF estão na seção "Espelho bloqueante, PDF e fatura".
- Status GERADO, RETORNO_PARCIAL ou CONCLUIDO conforme MDF-e + CT-e por pedido registrados.

### Documentos fiscais (RF-23)

- Registro manual: chave 44 dígitos com DV módulo 11; modelo coerente com o tipo; XML obrigatório para CT-e e MDF-e (multipart). Duplicata ou chave inválida → 409/422. Vínculos: NF-e (pai) → CT-e (filho), CT-e (pai) → MDF-e (filho). MDF-e encerra na conclusão da viagem.
- `DocumentosFiscaisDaViagem` implementado no financeiro: início exige MDF-e da viagem e CT-e de cada pedido quando `exigir-antes-de-iniciar=true`.

### CIOT e vale-pedágio (RF-24)

- Um CIOT por viagem (número único); vales múltiplos. CIOT encerra na conclusão da viagem. Ausência de CIOT ou de vale-pedágio é pendência bloqueante do espelho.

### Acesso (RN-16)

- Dados consolidados (faturamentos, custos da viagem, lançamentos): `FATURAMENTO_EMITIR`, `CONTAS_CONSULTAR`, `RELATORIO_FINANCEIRO` ou `FISCAL_GERENCIAR` conforme o endpoint; Gestão/Operacional sem essas permissões recebem 403.

### Testes

- Unitários: `financeiro.domain` com 100% de linhas e ramos (chave, faturamento, gatilho, checklist, entidades).
- Integração (`FinanceiroIntegracaoTest`): viagem concluída → faturamento → receber; idempotência; rollback da finalização sem contrato vigente; AVARIADO sem cobrança; multa; rotina ATRASADO; OpenAPI. Testes de viagem e rastreabilidade passam a preparar documentos fiscais antes de iniciar.

## Etapa 8 - notificações, dashboard e relatórios

O alerta de SLA do RF-25, do RF-26 e da RN-15 é o mesmo evento `AlertaDeSla` que a rastreabilidade já publica (D11, percentual do contrato). A central não recalcula o SLA: só entrega a notificação. DESVIO_ROTA não tem telemetria: a origem é a ocorrência ATRASO (`DesvioDeRota`). Estoque abaixo do mínimo grava `notificacao.tipo_evento = OUTRO` e usa os perfis da regra MANUTENCAO_PENDENTE, porque `regra_notificacao` não tem tipo de estoque.

- RabbitMQ (NF-03): exchange `translog.eventos`, fila `translog.notificacoes`, uma retentativa (`max-attempts: 2`) e fila morta `translog.notificacoes.dlq`. A publicação ocorre em `AFTER_COMMIT`. O consumidor ignora mensagem repetida da mesma origem (tipo + entidade + id). No alerta de documento a entidade leva o vencimento (`tabela#aaaa-mm-dd`), então a chave inclui o prazo.
- Job diário (`translog.rotinas.alertas-cron`, 03:30 UTC): documentos de veículo e de motorista dentro da antecedência da regra, planos VENCIDO ou PROXIMO_VENCIMENTO e peças com estoque abaixo do mínimo. O mesmo prazo não alerta de novo. Renovação de documento de veículo atualiza a mesma linha (`data_vencimento`); a data nova entra na chave e volta a alertar. Renovação de documento de motorista grava outra linha e o histórico permanece; a linha nova alerta pelo id, e a antiga não repete o prazo já alertado.
- Dashboard (RF-25): rentabilidade = (frete emitido − custo realizado) / frete, em percentual; ociosidade = veículos DISPONIVEL / frota; OTIF = entregas concluídas no prazo / entregas concluídas; mais a contagem de viagens por status. Período = mês UTC corrente. Rentabilidade só com `RELATORIO_FINANCEIRO` (RN-16). O painel exige `DASHBOARD_VISUALIZAR`.
- Relatórios (RF-27): OPERACIONAL, FINANCEIRO, FROTA e SLA em PDF ou XLSX simples (tabela de linhas e período), gravados em `arquivo` e `relatorio_gerado`. FINANCEIRO exige `RELATORIO_FINANCEIRO`; os demais, `RELATORIO_OPERACIONAL`.
- Leituras de frota, SLA, viagem e faturamento para alerta e indicador usam SQL de leitura no contexto de notificações, sem repositório alheio.
- Regras iniciais na migração V8: documento (30 dias) para Manutenção e Operacional; manutenção para Manutenção; SLA para Gestão e Diretoria; desvio para Gestão.

## Etapa 9 - fechamento

- O fluxo principal está em `FluxoPrincipalTest`: cliente com frete, pedido, viagem, CT-e, MDF-e, CIOT e vale-pedágio, início, entrega, conclusão, faturamento e lançamento a receber. Os valores esperados são literais (frete 1000,50; capacidade 90% e, depois do cancelamento, 60%).
- Testes de domínio não usam Spring, banco nem fila. Integração usa Testcontainers.
- Dados de demonstração só no perfil `dev`: `backend/src/main/resources/db/dev/V100__demonstracao.sql`. O Flyway do perfil `dev` lê `classpath:db/migration` e `classpath:db/dev`. Os testes não usam esse perfil.
- O OpenAPI exportado fica em `docs/api/openapi.yaml`. A UI continua em `/swagger-ui.html`.
- Pendências que não couberam numa correção pequena: gráficos do dashboard (não há frontend), retenção automática de 5 anos do log (NF-04), NF-05 a NF-07 e NF-10, NF-12, NF-13 e NF-14. Detalhe em `docs/RASTREABILIDADE.md`.

## Espelho bloqueante, PDF e fatura

- RF-22, bloqueio: CIOT ausente, vale-pedágio ausente e dados obrigatórios de partes (documento, nome, cidade, UF e CEP), veículo (placa), motorista (nome) e carga (pedido na viagem, peso e valor da mercadoria) são pendências bloqueantes. Com qualquer uma delas o espelho não é gravado e a resposta 422 lista cada item. Frete não calculado é só aviso: o espelho é gerado e o aviso fica no checklist.
- RF-22, PDF: na geração bem-sucedida o backend grava um PDF com versão, código da viagem e checklist, pelo armazenamento de arquivos, e preenche `espelho_fiscal.id_arquivo_pdf`. A baixa é `GET /api/v1/espelhos-fiscais/{id}/pdf`.
- RF-23, fatura: a coluna é `documento_fiscal.id_faturamento`. CT-e e NF-e apontam para a fatura do cliente do pedido naquela viagem. MDF-e não tem pedido: aponta só quando a viagem tem uma única fatura; com várias, fica nulo. Premissa: o documento é registrado antes da conclusão e a fatura só nasce ao concluir a viagem, então no registro `id_faturamento` fica nulo e é preenchido quando a fatura passa a existir. Se a fatura já existir no momento do registro, o vínculo é feito na hora.
