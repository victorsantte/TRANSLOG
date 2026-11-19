# **1 DOCUMENTO DE DEFINIÇÃO DE ESCOPO (DDE)**

## 

## 1.1 INTRODUÇÃO

##  	No cenário econômico contemporâneo, a agilidade e a eficiência operacional tornaram-se pilares indispensáveis para a sustentabilidade das empresas no setor de logística e cadeia de suprimentos. Com o aumento expressivo no volume de transações e a exigência do mercado por entregas cada vez mais rápidas, operadores logísticos, transportadoras de carga fracionada e empresas de distribuição lidam diariamente com um ecossistema altamente complexo. Esse ambiente exige a orquestração simultânea e precisa de infraestruturas físicas (Centros de Distribuição), frotas próprias e terceirizadas, além da gestão de múltiplos contratos com clientes embarcadores.

## Para compreender a magnitude dos desafios enfrentados por esse setor, é fundamental contextualizar os processos e conceitos que regem a operação. No ambiente físico, a gestão do espaço, o recebimento e a movimentação de mercadorias dentro dos armazéns são viabilizados pelo *Warehouse Management System* (WMS \- Sistema de Gerenciamento de Armazém). Em paralelo, a relação comercial com os donos da carga (embarcadores) é pautada por rigorosos Acordos de Nível de Serviço (*Service Level Agreement* \- SLA), que estipulam prazos, condições de entrega e penalidades em caso de descumprimento.

## O grande gargalo tecnológico e administrativo enfrentado por muitas transportadoras, no entanto, reside na fragmentação do controle dessas operações. Em grande parte dos casos, a administração do WMS, a roteirização de frotas, a manutenção de veículos, o monitoramento da jornada dos motoristas e o faturamento financeiro são realizados de forma descentralizada. O uso de planilhas eletrônicas avulsas ou sistemas isolados cria graves abismos de comunicação entre a doca de carregamento, a oficina mecânica e a estrada.

As consequências diretas dessa desestruturação são severas: perda de rastreabilidade das mercadorias, ociosidade de veículos devido à ausência de manutenções preventivas, violações sistemáticas de SLAs e faturamentos imprecisos de frete. A literatura científica recente corrobora o impacto negativo dessa desorganização. Conforme aponta Novaes (2021), a falta de integração tecnológica e a descentralização de informações elevam drasticamente os custos operacionais, dificultando o controle logístico. Adicionalmente, pesquisas contemporâneas destacam que a superação dessas ineficiências exige o alinhamento de processos; para Ferigato (2023), apenas uma gestão verdadeiramente integrada, baseada em um fluxo de dados consolidado, é capaz de garantir o desempenho organizacional exigido pelo mercado.

## Diante da complexidade desse cenário, surge a necessidade de uma intervenção tecnológica robusta. A solução para essa problemática baseia-se na concepção de uma plataforma corporativa integrada, capaz de atuar como um ecossistema unificado. O objetivo central dessa abordagem é conectar a carga, o veículo, o motorista e o departamento financeiro de ponta a ponta. Ao centralizar a administração em um único ambiente sistêmico, busca-se mitigar as falhas de comunicação, assegurar o cumprimento dos acordos de serviço, otimizar as viagens consolidadas e automatizar o faturamento, proporcionando assim uma operação previsível, escalável e inteligente.

## 

## 1.2 VISÃO GERAL DO DOCUMENTO

Para que a transição do cenário logístico fragmentado para um ecossistema tecnológico integrado ocorra com sucesso, é imprescindível estabelecer bases estruturais sólidas. Sendo assim, a visão geral aqui apresentada detalha o escopo da futura plataforma web corporativa, uma ferramenta destinada à gestão unificada das operações de transportadoras, operadores logísticos e centros de distribuição.

Atuando como um verdadeiro "mapa" estrutural do projeto, as próximas seções estabelecem as diretrizes fundamentais que nortearão toda a concepção e a implementação do software. Ao longo do texto, o leitor encontrará as definições claras de escopo, os objetivos estratégicos e operacionais da solução, bem como o detalhamento dos entregáveis previstos. O conteúdo também mapeia os perfis de usuários, além de elencar as premissas e restrições, tanto de negócio quanto técnicas, que garantirão o desenvolvimento de uma aplicação segura e escalável.

Em suma, este arquivo consolida os requisitos essenciais para transformar as complexas necessidades operacionais do setor logístico e seus respectivos domínios (*Bounded Contexts*) em uma solução tecnológica robusta e funcional, servindo como referência central para a equipe de desenvolvimento e demais *stakeholders* envolvidos.

## 

## 1.3 IDENTIFICAÇÃO DO PROJETO 

Nome do Projeto: TransLog — Gestão de Transportes e Logística Integrada  
Autor(es): João Victor dos Santos Gomes

## 1.4 OBJETIVOS DO PROJETO  

## Objetivo Geral: Desenvolver uma plataforma web corporativa integrada para centralizar e gerenciar de ponta a ponta as operações de armazém, frotas, motoristas e faturamento de transportadoras e operadores logísticos.

Objetivos Específicos:

* Levantar e documentar os requisitos funcionais e não funcionais do sistema, mapeando as regras de negócio para todos os perfis de usuários (diretores, gestores, motoristas e equipe operacional).  
* Projetar a arquitetura de software da plataforma utilizando o conceito de Bounded Contexts (Domain-Driven Design), garantindo a divisão clara de responsabilidades entre os domínios de WMS, Frota, Financeiro e Identidade.  
* Desenvolver o módulo de Gestão de Cargas e Roteirização, permitindo o registro de pedidos, consolidação de cargas e o rastreamento do Acordo de Nível de Serviço (SLA) em tempo real.  
* Implementar a funcionalidade de Gestão Integrada de Frota e Recursos Humanos, automatizando o controle de manutenções preventivas, vencimento de documentações e o bloqueio de veículos ou motoristas inaptos.  
* Construir o módulo de Gestão Financeira e Inteligência de Dados, capaz de calcular custos operacionais, gerar faturamentos precisos de frete e exibir indicadores de desempenho (dashboards).  
* Validar a plataforma através de testes de integração entre os módulos, assegurando que a comunicação sistêmica resolva as falhas de troca de informações entre a doca, a oficina e a estrada.

## 1.5 JUSTIFICATIVA

O cenário logístico brasileiro é marcado pela forte dependência do modal rodoviário, o que torna a eficiência das transportadoras um fator determinante para a competitividade da economia. A CNT (2023) aponta que a matriz brasileira de transporte de cargas é menos equilibrada entre os modais do que a de países de dimensões semelhantes. A entidade também ressalta que rodovias em condições precárias elevam os custos logísticos das empresas, por meio de gastos adicionais com manutenção veicular, consumo excessivo de combustível e maior tempo de viagem. Esse diagnóstico é relevante porque, se parte considerável do custo do transporte rodoviário é estrutural e externa à empresa, as transportadoras dispõem de pouca margem para absorver desperdícios internos. A gestão integrada de frota, manutenção e rotas passa, então, a ser uma das poucas alavancas realmente ao alcance do operador logístico.

Nesse contexto, o principal problema (a "dor" central) está na forma como as operações são controladas. Na maioria das empresas, a gestão de armazéns (WMS), a roteirização, a frota, a jornada dos motoristas e o faturamento são administrados de maneira descentralizada, por meio de planilhas eletrônicas ou sistemas legados sem integração. Essa fragmentação gera falhas de comunicação entre a doca, a oficina e a estrada, resultando em perda de rastreabilidade, multas por atraso, ociosidade de veículos por falta de manutenção programada e faturamento incorreto. O peso financeiro dessa desorganização é ampliado pelo fato de que, segundo o ILOS (2022), os custos com transporte e armazenagem representam, em média, mais de 60% dos custos logísticos totais das empresas. Como esses são justamente os processos que mais sofrem com a falta de integração, qualquer ganho de eficiência nessas duas frentes tem efeito proporcionalmente grande no resultado final. Da mesma forma, operar de modo analógico impede a escalabilidade do negócio, pois o aumento do volume de cargas multiplica os erros operacionais.

A literatura recente reforça que a saída para esse quadro passa pela incorporação de recursos tecnológicos à gestão. Onofre, Vivaldini e Camargo (2025), em revisão sobre logística inteligente no transporte rodoviário de cargas, destacam que esse segmento ocupa posição central na movimentação de materiais e produtos e busca constantemente evoluir para atender às exigências do mercado. Segundo os autores, a adoção de sistemas de gestão integrados, aliada à automação de tarefas e à análise de dados, contribui para reduzir custos e erros, otimizar rotas e aumentar a eficiência das operações. Os mesmos autores ressaltam, contudo, que essa adoção traz desafios próprios às organizações. Esse ponto é importante para o projeto: o problema do setor não se resolve apenas com a existência de ferramentas, mas com a capacidade de integrá-las ao dia a dia de operadores, gestores e motoristas.

Essa visão é complementada por Rosa (2025), que analisou os benefícios e as aplicações das tecnologias de rastreamento no transporte de cargas. O autor evidencia que a rastreabilidade vai além de saber onde está o veículo. Ela se torna insumo para o monitoramento em tempo real das cargas, para o registro de eventos críticos e para a geração de indicadores que fortalecem a tomada de decisão baseada em dados. Rosa (2025) também observa que esses ganhos dependem da infraestrutura disponível, da cultura organizacional e da capacidade da empresa de usar os dados de forma estratégica. Os dados coletados não devem ficar isolados em uma única área: precisam ser conectados a manutenção, financeiro e atendimento ao cliente. Esse achado dialoga com as consequências descritas acima, já que a perda de rastreabilidade e os faturamentos imprecisos decorrem justamente de informações que não circulam entre os setores. Ele também antecipa um risco frequente em transportadoras, a resistência dos colaboradores habituados ao controle manual.

Em conjunto, as evidências apresentadas convergem em três pontos. O primeiro é o custo elevado do transporte rodoviário no Brasil, em parte estrutural. O segundo é o grande peso de transporte e armazenagem na estrutura de custos logísticos. O terceiro é a relação entre a integração das informações, a redução de custos e erros e a melhoria do desempenho operacional. Nesse cenário, o projeto justifica-se em duas dimensões. Na dimensão prática, propõe a transportadoras e operadores logísticos uma solução capaz de centralizar a informação sobre a carga, o veículo, o motorista e o financeiro, reduzindo custos operacionais, mitigando riscos trabalhistas e de frota e elevando o nível de serviço prestado aos embarcadores. Na dimensão acadêmica, contribui ao aplicar conceitos atuais de gestão logística e de engenharia de software a um problema real e recorrente do setor.

## 1.6 IDENTIFICAÇÃO DOS REQUISITOS 

Por convenção, os requisitos são referenciados pelo nome da subseção onde estão descritos, seguido do seu identificador, conforme o esquema abaixo:

* O requisito funcional \[Cadastro de Usuários.RF-01\] está localizado na subseção “Requisitos Funcionais”, dentro do bloco identificado como \[RF-01\].

* O requisito não funcional \[Disponibilidade.NF-04\] encontra-se na seção “Requisitos Não Funcionais de Confiabilidade”, no bloco identificado como \[NF-04\].

### **1.6.1 Prioridades dos Requisitos**

Os requisitos do sistema são classificados em três níveis de prioridade:

* Essencial: indispensável para o funcionamento do sistema. Sem ele, o sistema não opera. Deve ser obrigatoriamente implementado.

* Importante: afeta a qualidade do funcionamento. O sistema pode ser utilizado sem esse requisito, mas de forma insatisfatória. Sua implementação é recomendada.

* Desejável: não interfere nas funcionalidades básicas. O sistema funciona bem sem ele. Pode ser incluído em versões futuras, caso não haja tempo para implementá-lo na versão atual.

## 1.7 ESCOPO DO PRODUTO E ENTREGÁVEIS 

### **1.7.1 Funcionalidades Previstas**

O sistema TransLog será composto por um conjunto de módulos integrados, projetados para cobrir o fluxo completo da operação logística. As principais funcionalidades que o software deverá executar estão agrupadas por contexto de negócio:

1\. Identidade, Acesso e Auditoria (IAM)

* Autenticação segura de usuários com suporte a múltiplos perfis (Diretoria, Gestão, Operacional, Manutenção, Motorista).  
* Controle de permissões e restrições de acesso baseadas no perfil e no setor do usuário.  
* Registro automático de trilha de auditoria (logs) para as principais operações realizadas no sistema (ex: quem alterou o status da carga ou aprovou um pagamento).

2\. Gestão de Cargas e Armazém (WMS)

* Cadastro e recepção de pedidos de transporte oriundos de diferentes clientes embarcadores.  
* Gerenciamento de layout do Centro de Distribuição (WMS), mapeando docas, posições de estoque e lotes de transferência.  
* Registro de movimentação interna e controle de avarias de mercadorias no armazém.

3\. Roteirização e Operação de Transporte

* Montagem de viagens a partir da consolidação inteligente de cargas compatíveis.  
* Roteirização de entregas, otimizando a sequência de paradas.  
* Acompanhamento e rastreabilidade da carga em tempo real, com monitoramento dos prazos de Acordo de Nível de Serviço (SLA).  
* Registro de ocorrências de entrega (comprovantes, sinistros ou atrasos) via portal ou aplicativo do motorista.

4\. Gestão de Frota e Manutenção

* Cadastro completo de veículos e implementos, incluindo controle de documentação (IPVA, Licenciamento) e apólices de seguro.

 Geração e acompanhamento de cronogramas de manutenção preventiva.

* Abertura e gestão de Ordens de Serviço (OS) para a oficina e controle de estoque de peças/pneus.  
* Bloqueio automático (sistêmico) de veículos que apresentem defeitos críticos ou documentação/manutenção vencida.

5\. Gestão de Motoristas e Recursos Humanos

* Cadastro de motoristas próprios e terceirizados, com controle de validade de CNH e exames toxicológicos.  
* Controle de jornada de trabalho e gerenciamento de escalas de descanso legal.  
* Bloqueio automático de motoristas inaptos ou que tenham excedido o limite de horas de direção.

6\. Gestão Financeira e Faturamento

* Cadastro de clientes embarcadores com suas respectivas tabelas de frete e regras de precificação.  
* Cálculo automático do custo operacional estimado por viagem (pedágio, consumo de diesel, adiantamentos).  
* Geração e emissão do faturamento exato do frete após a conclusão do serviço.

7\. Comunicação e Inteligência de Dados

* Central de notificações (mensageria) para alertar sobre documentos vencidos, desvios de rota ou manutenções pendentes.  
* Geração de relatórios operacionais exportáveis (PDF e planilhas).  
* Disponibilização de um dashboard executivo interativo com indicadores de desempenho (KPIs), como rentabilidade por rota, ociosidade da frota e índice de entregas no prazo (OTIF).

### **1.7.2 Entregáveis**

1. Código-Fonte da Plataforma: Repositório versionado contendo o código-fonte completamente  documentado.  
2. Modelagem de Dados e Arquitetura: Diagramas de Entidade-Relacionamento (DER) estruturados em UML, mapeando a separação dos domínios (*Bounded Contexts*), e os esquemas do banco de dados relacional PostgreSQL.  
3. Protótipos de Interface (UI/UX): Mapeamento visual das telas (*Wireframes*) que definirão a interação dos diferentes perfis de usuários com o sistema web.  
4. Documentação Técnica da API: Especificação dos *endpoints* do sistema e instruções estruturais para a execução e configuração do ambiente local de desenvolvimento.

## 1.8 PREMISSAS E RESTRIÇÕES

### **1.8.1 Premissas** 

1. A infraestrutura física das transportadoras, oficinas e centros de distribuição possui conectividade contínua e estável à internet para suportar o acesso à plataforma web em tempo real.  
2. Os motoristas (próprios ou terceirizados) possuem dispositivos móveis (smartphones) com pacote de dados ativo e GPS funcional, requisitos básicos para o uso do aplicativo, atualização de status de entrega e rastreamento de SLA durante as viagens.  
3.  Existe viabilidade técnica, comercial e permissão de acesso a APIs ou serviços de terceiros para a validação automatizada de documentações críticas (validação de CNH, exames toxicológicos, situação de IPVA e Licenciamento).  
4. Os clientes embarcadores disponibilizam as solicitações de transporte, especificações de carga e tabelas de frete em formatos digitais ou integrações padronizadas, permitindo a alimentação automatizada do sistema.  
5. Os usuários finais das operações logísticas (coordenadores de armazém, mecânicos, motoristas e analistas) possuem letramento digital básico para interagir com o sistema no dia a dia.  
6. Haverá patrocínio e engajamento da diretoria para promover a transição cultural necessária, garantindo que as equipes abandonem as planilhas isoladas e adotem centralizadamente o sistema documentado.

### **1.8.2 Restrições** 

* Restrição Tecnológica de Back-end: O desenvolvimento das APIs e da lógica de negócios será obrigatoriamente realizado na linguagem Java, utilizando o framework Spring Boot.

* Restrição Tecnológica de Front-end: A interface gráfica do sistema será construída utilizando HTML, CSS, JavaScript e implementações baseadas na biblioteca React.

* Restrição de Plataforma: O sistema será desenvolvido inicialmente com foco exclusivo em ambiente web (navegadores), não contemplando a construção de aplicativos móveis nativos (iOS/Android) nesta fase do projeto.

* Prazo e Calendário Acadêmico: O ciclo completo do projeto (desenvolvimento, documentação e testes) deverá ser rigorosamente concluído dentro do prazo estipulado pela disciplina do Trabalho de Conclusão de Curso.

* Persistência e Arquitetura de Dados: O sistema utilizará um banco de dados relacional (PostgreSQL) para suportar a integridade transacional necessária aos módulos logísticos e financeiros, mantendo-se dentro de tecnologias com licença de código aberto.

## 1.9 CRITÉRIOS DE ACEITAÇÃO DO PROJETO

* Validação do Fluxo Core: O protótipo deve demonstrar com sucesso a execução de um ciclo logístico completo integrando pelo menos dois Bounded Contexts principais (ex: registro de um pedido no módulo de Cargas refletindo automaticamente no cálculo de custos do módulo Financeiro).  
* Comunicação API e Interface: A API back-end construída em Java/Spring Boot deve expor endpoints funcionais que sejam consumidos sem erros pela interface em React, permitindo que as principais operações de leitura e escrita (CRUD) sejam realizadas via tela.  
* Testes Unitários Estratégicos: O sistema deve possuir 100% de cobertura e de aprovação nos testes unitários (via JUnit) aplicados às classes de domínio e regras de negócio críticas. Isso garante a mitigação de falhas dos algoritmos de cálculo de faturamento e das lógicas de bloqueio de SLA e frota.  
* Persistência Relacional Integrada: O sistema deve executar inserções e consultas no banco PostgreSQL mantendo a integridade referencial dos dados entre as tabelas (sem dados "órfãos" ao excluir ou alterar status de viagens e clientes).  
* Estabilidade de Demonstração: A plataforma deve inicializar localmente em ambiente de desenvolvimento sem falhas críticas (crashes) e processar requisições sem lentidão excessiva durante a simulação da banca de defesa.

## 1.10 EXCLUSÕES DO ESCOPO 

* Aplicativos Móveis Nativos: Não será desenvolvido um aplicativo dedicado (Android/iOS) para o acompanhamento de motoristas. A interação mobile, se necessária, ocorrerá exclusivamente via navegador através da responsividade da interface web em React.  
* Telemetria de Hardware: O sistema não terá integração com dispositivos físicos de rastreamento de veículos (GPS via satélite, sensores de baú ou tacógrafos digitais). A rastreabilidade e a mudança de status das cargas serão atualizadas de forma manual pelos usuários ou simuladas na interface.  
* Emissão Fiscal Oficial: Não haverá comunicação direta com os webservices da Secretaria da Fazenda (SEFAZ) para a emissão de documentos fiscais reais com validade jurídica, como Conhecimento de Transporte Eletrônico (CT-e) ou Manifesto Eletrônico de Documentos Fiscais (MDF-e).  
* Validações em Órgãos Governamentais: A checagem de validade de CNH, IPVA ou exames toxicológicos não consumirá bases de dados reais do DETRAN ou governamentais, utilizando-se apenas dados simulados (mocks) para fins de demonstração da regra de negócio.  
* Liquidação Financeira e Integração Bancária: O escopo do módulo financeiro é estritamente gerencial. O sistema calculará os custos operacionais de frete e registrará o faturamento (contas a pagar e receber), porém não atuará como gateway de pagamento. Não haverá processamento de transações bancárias reais (PIX, cartão de crédito ou emissão automatizada de boletos via API bancária), sendo a liquidação física e conciliação bancária responsabilidades de sistemas externos à plataforma.  
* Roteirização por Inteligência Artificial: A definição de rotas não utilizará algoritmos avançados de Machine Learning para previsão de trânsito em tempo real, limitando-se a integrações simples com APIs públicas de mapas ou cálculos básicos de distância.

## 1.11 STAKEHOLDERS ENVOLVIDOS 

Organizadores: João Victor dos Santos Gomes  
Participantes: Diretoria, gestores de logística, coordenadores de armazém, equipe de manutenção de frota, motoristas, profissionais do setor financeiro e de recursos humanos.  
Administrador do sistema: João Victor dos Santos Gomes  
Professor orientador: Dennys Cavalcanti Carvalho

## 1.12 RISCOS INICIAIS 

* Resistência à Mudança dos Usuários: Dificuldade na transição cultural dos colaboradores (como motoristas e operadores de armazém) que estão habituados ao modelo de controle analógico ou descentralizado em planilhas, podendo gerar baixa adesão inicial ao uso do sistema.  
* Complexidade no Alinhamento de Múltiplos Perfis (SLA): Conflitos ou divergências nas regras de negócio e nos níveis de serviço (SLA) exigidos pelos diferentes clientes embarcadores, o que pode complexificar excessivamente a parametrização das tabelas de frete no sistema.  
* Erros Operacionais de Lançamento: Riscos associados a falhas humanas no registro inicial de dados por parte dos operadores (como cadastros incorretos de CNH, frotas ou mercadorias no WMS), comprometendo a precisão dos relatórios da diretoria e os bloqueios automáticos de segurança.  
* Expectativas Divergentes dos Stakeholders: Desalinhamento entre as necessidades operacionais diárias da equipe de campo (oficina e estrada) e os indicadores estratégicos cobrados pela diretoria, exigindo ajustes frequentes no escopo de visualização dos dashboards.

**2 DOCUMENTO DE ESPECIFICAÇÃO DE REQUISITOS (ERS)**

## 2.1 REQUISITOS FUNCIONAIS

Requisitos funcionais são as funções que usuários e clientes esperam que o software ofereça. Eles estão diretamente ligados às funcionalidades que o sistema deve fornecer. Segundo SOMMERVILLE ( 2018, p. 147\) , requisitos funcionais definem as funcionalidades específicas que um sistema de software deve realizar para atender às necessidades dos usuários e alcançar os objetivos do projeto.

**Contexto: Identidade e Acesso (IAM)**

* \[RF-01\] Controle de Acesso e Perfis de Usuários (IAM):  
  O sistema deve permitir a autenticação segura e restringir o acesso às funcionalidades com base nos perfis cadastrados (Diretoria, Administração, Financeiro, Gestão, Operacional, Manutenção, Motorista).

  Atores: Administrador do Sistema (*SysAdmin*), Todos os Usuários.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Ao realizar o login, o usuário é direcionado para a interface correspondente ao seu perfil e é impedido de acessar rotas não autorizadas.

* \[RF-02\] Recuperação de Senha e Gestão de Conta:  
  O sistema deve permitir que o usuário solicite redefinição de senha e atualize seus próprios dados cadastrais (e-mail, telefone, senha).

  Atores: Todos os Usuários.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: O usuário solicita redefinição de senha, recebe um link/código de verificação e consegue definir uma nova senha, que passa a ser exigida no próximo login.

**Contexto: Clientes e Contratos Comerciais**

* \[RF-03\] Cadastro de Clientes Embarcadores e Regras de Contrato:  
  O sistema deve permitir o cadastro de clientes embarcadores, incluindo dados cadastrais (razão social, CNPJ, contatos) e a inserção de suas respectivas tabelas de frete e regras de precificação.

  Atores: Perfil Financeiro, Gestores de Logística.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O usuário preenche os dados cadastrais do cliente embarcador e associa ao menos uma tabela de frete válida; o cliente é salvo e passa a ficar disponível para vinculação em pedidos de transporte.

* \[RF-04\] Parametrização de Tabela de Frete por Cliente:  
  O sistema deve permitir o cadastro, a edição e a exclusão de regras de precificação (tabelas de frete) vinculadas a cada cliente embarcador.

  Atores: Perfil Financeiro, Diretoria.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O usuário cria ou altera uma tabela de frete para um cliente específico e essa tabela passa a ser utilizada no cálculo automático de faturamento das próximas viagens desse cliente.

**Contexto: Pedidos de Transporte**

* \[RF-05\] Registro de Pedidos de Transporte:  
  O sistema deve permitir o cadastro de pedidos de transporte oriundos dos clientes embarcadores, registrando as informações da carga.

  Atores: Coordenadores de Armazém.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O usuário insere os dados da carga, e o pedido é salvo com status inicial informando que aguarda consolidação.

* \[RF-06\] Edição e Cancelamento de Pedidos de Transporte:  
  O sistema deve permitir a edição ou o cancelamento de um pedido de transporte enquanto este não tiver sido consolidado em uma viagem com status "Em Rota".

  Atores: Coordenadores de Armazém.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Pedidos com status anterior a "Em Rota" podem ser editados ou cancelados normalmente; pedidos já "Em Rota" têm a edição bloqueada pelo sistema.

**Contexto: Armazém (WMS)**

* \[RF-07\] Gestão de Layout do Armazém e Movimentações (WMS):  
  O sistema deve gerenciar o espaço do Centro de Distribuição, mapeando docas e posições de estoque, além de registrar a movimentação interna de cargas.

  Atores: Coordenadores de Armazém.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: O usuário altera a posição de estoque de um lote no sistema e essa mudança fica registrada na trilha de rastreabilidade da carga.

* \[RF-08\] Registro de Avarias de Mercadoria:  
  O sistema deve permitir o registro de avarias identificadas em mercadorias durante a movimentação ou armazenagem, vinculando a ocorrência ao pedido de transporte correspondente.

  Atores: Coordenadores de Armazém.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: O usuário registra uma avaria informando descrição e evidência (foto/observação); a ocorrência fica associada ao pedido e visível na trilha de rastreabilidade da carga.

**Contexto: Planejamento e Gestão de Viagens**

* \[RF-09\] Montagem de Viagens e Consolidação de Cargas:  
  O sistema deve permitir a consolidação inteligente de cargas compatíveis em uma única viagem, realizando a roteirização das entregas.

  Atores: Coordenadores de Armazém.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: A viagem é criada com sucesso, vinculando pedidos de transporte a um veículo e roteiro, desde que a capacidade máxima da frota selecionada não seja excedida.

* \[RF-10\] Otimização de Sequência de Paradas:  
  O sistema deve sugerir uma sequência de paradas para as entregas de uma viagem, com base em cálculos simples de distância entre os pontos, sem uso de algoritmos avançados de Machine Learning.

  Atores: Coordenadores de Armazém.

  Prioridade: ☐ Essencial ☐ Importante ☒ Desejável

- Critério de aceitação: Ao consolidar uma viagem com múltiplas entregas, o sistema apresenta uma ordem sugerida de paradas, que o usuário pode aceitar ou reorganizar manualmente.

* \[RF-11\] Consulta e Histórico de Viagens:  
  O sistema deve permitir a consulta de viagens (em andamento, concluídas ou canceladas) com filtros por cliente, período, status e motorista.

  Atores: Gestores de Logística, Diretoria.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: O usuário aplica ao menos um filtro de busca e o sistema retorna a lista de viagens correspondente, com acesso ao detalhamento de cada registro.

**Contexto: Frota e Manutenção**

* \[RF-12\] Gestão de Frota e Bloqueio Sistêmico:  
  O sistema deve cadastrar veículos e bloquear automaticamente a sua alocação caso apresentem defeitos críticos, documentação vencida (dados simulados) ou ordens de serviço pendentes.

  Atores: Equipe de Manutenção de Frota.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Ao tentar vincular um caminhão inativo ou com manutenção preventiva atrasada a uma viagem, o sistema exibe uma mensagem de erro e bloqueia a ação.

* \[RF-13\] Cadastro de Veículos e Documentação:  
  O sistema deve permitir o cadastro completo de veículos e implementos, incluindo dados de documentação (IPVA, licenciamento) e apólice de seguro.

  Atores: Equipe de Manutenção de Frota.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O usuário cadastra um veículo com seus dados obrigatórios e datas de vencimento de documentação; o veículo passa a constar na base disponível para alocação em viagens.

* \[RF-14\] Cronograma de Manutenção Preventiva:  
  O sistema deve gerar e acompanhar cronogramas de manutenção preventiva por veículo, com base em critérios como quilometragem ou tempo decorrido.

  Atores: Equipe de Manutenção de Frota.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O sistema calcula automaticamente a próxima data prevista de manutenção de cada veículo e sinaliza quando o prazo estiver próximo ou vencido.

* \[RF-15\] Gestão de Ordens de Serviço (OS) e Estoque de Peças:  
  O sistema deve permitir a abertura e o acompanhamento de Ordens de Serviço para a oficina, além do controle de estoque de peças e pneus utilizados nos reparos.

  Atores: Equipe de Manutenção de Frota.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: Ao abrir uma ordem de serviço e registrar a baixa de peças utilizadas, o estoque correspondente é decrementado automaticamente e a OS pode ser marcada como concluída.

**Contexto: Motoristas e Jornada**

* \[RF-16\] Controle de Motoristas e Validação de Jornada:  
  O sistema deve registrar motoristas e impedir a alocação daqueles que estiverem com a CNH vencida (via dados *mockados*) ou que tenham excedido a escala de descanso legal.

  Atores: Equipe de Recursos Humanos, Coordenadores de Armazém.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Apenas motoristas com documentação válida e descanso em dia aparecem na lista de seleção durante a montagem de uma viagem.

* \[RF-17\] Cadastro de Motoristas e Documentação:  
  O sistema deve permitir o cadastro de motoristas próprios e terceirizados, incluindo dados de CNH e exames toxicológicos com respectivas datas de validade.

  Atores: Equipe de Recursos Humanos.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O usuário cadastra um motorista com seus dados obrigatórios e datas de validade de CNH/exames; o motorista passa a constar na base disponível para alocação.

* \[RF-18\] Controle de Jornada e Escalas de Descanso:  
  O sistema deve registrar as horas trabalhadas e dirigidas por motorista, calculando o tempo de descanso legal restante conforme os limites definidos.

  Atores: Equipe de Recursos Humanos, Coordenadores de Armazém.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O sistema acumula as horas de jornada registradas para cada motorista e impede sua alocação em nova viagem caso o limite legal de horas tenha sido excedido.

**Contexto: Rastreabilidade e Ocorrências**

* \[RF-19\] Atualização de Rastreabilidade e Ocorrências:  
  O sistema deve permitir o registro de ocorrências de entrega (comprovantes, atrasos, avarias) em tempo real por meio de uma interface web responsiva, acompanhando o cumprimento do SLA.

  Atores: Motoristas, Equipe Operacional.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O motorista acessa a plataforma web pelo smartphone, atualiza o status de um pedido para "Entregue" e o sistema dispara um evento atualizando o rastreamento geral.

**Contexto: Financeiro e Faturamento**

* \[RF-20\] Cálculo de Custos e Faturamento de Fretes:  
  O módulo financeiro deve calcular de forma automática os custos operacionais (como pedágio e consumo de diesel) e gerar o faturamento exato da viagem concluída.

  Atores: Perfil Financeiro.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Com a carga marcada como entregue ou devolvido, o sistema lança os valores nas contas a receber do cliente com base na sua tabela de frete cadastrada. pedidos avariados não geram cobrança automática.

* \[RF-21\] Consulta de Contas a Pagar e Receber:  
  O sistema deve disponibilizar uma visão consolidada dos lançamentos financeiros (contas a pagar e a receber) gerados a partir do faturamento das viagens.

  Atores: Perfil Financeiro, Diretoria.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: O usuário acessa a tela financeira e visualiza os lançamentos filtrados por status (pendente, pago, recebido) e por período.

* \[RF-22\] Espelho Fiscal da Viagem:  
  O sistema deve gerar, para uma viagem planejada (ainda não iniciada), o espelho fiscal: relatório consolidado, em tela e em PDF, com os dados necessários ao CT-e e ao MDF-e, vinculado ao pedido, à viagem e à fatura.

  Atores: Perfil Financeiro, Diretoria.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Com pendência bloqueante, o espelho não é gerado e o checklist lista cada item; sem pendência bloqueante, o espelho é gerado com versão e pode ser exportado em PDF.

* \[RF-23\] Retorno dos Documentos Fiscais:  
  O sistema deve permitir registrar, para cada espelho, o retorno dos documentos emitidos manualmente no portal da SEFAZ (NF-e, CT-e e MDF-e): número, série, chave de acesso, protocolo, XML e PDF, vinculando-os ao pedido, à viagem e à fatura.

  Atores: Perfil Financeiro, Diretoria.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Ao registrar um documento com chave de acesso válida e única e o XML anexado, o sistema o vincula ao pedido, à viagem e à fatura, e o espelho passa a RETORNO\_PARCIAL (faltam documentos) ou CONCLUIDO (todos registrados).Chave inválida ou duplicada é rejeitada.

* \[RF-24\] CIOT e Vale-Pedágio da Viagem:  
  O sistema deve permitir registrar o CIOT e o vale-pedágio de uma viagem, usados no checklist do espelho.

  Atores: Perfil Financeiro, Diretoria.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: O usuário registra o CIOT e o vale-pedágio de uma viagem e, ao gerar o checklist do espelho fiscal, ambos são considerados; a ausência de qualquer um deles aparece como pendência no checklist.

**Contexto: Notificações, Dashboard e Relatórios**

* \[RF-25\] Dashboard Executivo e Central de Mensageria:  
  O sistema deve disponibilizar um painel gerencial com indicadores de desempenho (ex: rentabilidade, entregas no prazo) e notificar assincronamente (via RabbitMQ) sobre eventos críticos.

  Atores: Diretoria e Gestores de Logística.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de aceitação: O gestor logístico visualiza gráficos consolidados na tela inicial e recebe um alerta no sistema se uma carga estiver prestes a violar o prazo do SLA.

* \[RF-26\] Central de Notificações:  
  O sistema deve emitir notificações automáticas sobre eventos críticos, como documentos vencidos, desvios de rota e manutenções pendentes.

  Atores: Todos os Usuários (conforme perfil e relevância do evento).

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Ao ocorrer um evento crítico configurado (ex: vencimento de CNH em X dias), uma notificação é gerada e exibida ao(s) usuário(s) responsável(is) dentro da plataforma.

* \[RF-27\] Geração de Relatórios Exportáveis:  
  O sistema deve permitir a geração de relatórios operacionais e financeiros exportáveis nos formatos PDF e planilha.

  Atores: Diretoria, Gestores de Logística, Perfil Financeiro.

  Prioridade: ☐ Essencial ☐ Importante ☒ Desejável

- Critério de aceitação: O usuário seleciona um relatório e um período, e o sistema gera o arquivo correspondente (PDF ou planilha) disponível para download.

**Contexto: Auditoria**

* \[RF-28\] Trilha de Auditoria (Logs):  
  O sistema deve registrar automaticamente uma trilha de auditoria (log) das principais operações realizadas, incluindo autor, data/hora e a alteração efetuada (ex: mudança de status de carga, aprovação de pagamento, edição de cadastro crítico).

  Atores: SysAdmin, Diretoria.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de aceitação: Toda alteração em entidades críticas (cargas, faturamento, cadastros) gera um registro de log consultável, contendo usuário responsável, timestamp e a operação realizada.

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 

## 2.2 REQUISITOS NÃO FUNCIONAIS

## 

Os requisitos não funcionais representam atributos de qualidade que um software deve possuir, mesmo que não estejam diretamente ligados às funcionalidades principais. Eles indicam características esperadas em qualquer sistema profissionalmente desenvolvido, como desempenho, segurança, usabilidade e confiabilidade. Além disso, expressam restrições técnicas que o software precisa atender, garantindo que ele funcione de forma eficiente dentro de seu ambiente operacional.

**Contexto: Identidade, Acesso e Proteção de Dados**

* \[NF-01\] (Segurança e Autenticação):  
  O sistema deve proteger rotas privadas através de autenticação por tokens e armazenar todas as credenciais de usuários de forma criptografada.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Tentativas de acesso a endpoints protegidos sem credencial válida devem retornar código HTTP 401 ou 403\.

* \[NF-02\] (Segurança de Dados Pessoais — LGPD):  
  O sistema deve tratar os dados pessoais de motoristas (CNH, exames toxicológicos) e de usuários em conformidade com os princípios da Lei Geral de Proteção de Dados (LGPD), restringindo o acesso a esses dados apenas aos perfis autorizados.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Inspeção de código e de permissões confirmando que dados sensíveis não são expostos a perfis sem autorização (ex: motorista não visualiza dados de outro motorista).

**Contexto: Notificações e Comunicação Assíncrona**

* \[NF-03\] (Comunicação Assíncrona):  
  A plataforma deve suportar mensageria baseada em eventos para notificações e comunicação entre módulos, evitando gargalos de processamento.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de medição: Monitoramento do fluxo de eventos sendo enfileirados e consumidos sem bloqueio da thread principal.

**Contexto: Auditoria**

* \[NF-04\] (Auditabilidade e Retenção de Logs):  
  Os registros de auditoria (logs) gerados pelo sistema devem ser imutáveis após sua criação e mantidos por um período mínimo de 5 anos, para fins de rastreabilidade e conformidade.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de medição: Tentativa de alteração ou exclusão direta de um registro de log deve ser bloqueada ou impossibilitada via interface/API.

**Contexto: Interface e Experiência do Usuário**

* \[NF-05\] (Usabilidade e Responsividade):  
  A interface web deve adaptar-se automaticamente e manter a legibilidade em diferentes resoluções de tela e dispositivos (móveis e desktops).

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Simulação de resoluções variadas utilizando o DevTools dos navegadores sem apresentar quebra de layout.

* \[NF-06\] (Compatibilidade de Navegadores):  
  A interface web deve funcionar corretamente nos principais navegadores de mercado (Chrome, Firefox, Edge e Safari), garantindo consistência visual e funcional entre eles.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de medição: Testes manuais de renderização e funcionamento das telas principais nos navegadores citados.

* \[NF-07\] (Usabilidade para Baixo Letramento Digital):  
  A interface destinada a motoristas e operadores de campo deve priorizar simplicidade visual, poucos cliques por tarefa e linguagem direta, considerando o letramento digital básico desse público.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de medição: Teste de usabilidade com fluxo de atualização de status de entrega completado em no máximo 3 interações de tela.

**Contexto: Arquitetura e Qualidade de Código**

* \[NF-08\] (Arquitetura e Manutenibilidade):  
  O código-fonte do sistema deve ser modularizado seguindo princípios de design orientado a domínio, garantindo baixo acoplamento entre os diferentes contextos de negócio.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Inspeção estrutural do projeto atestando a independência das classes de domínio em relação à infraestrutura.

* \[NF-09\] (Testabilidade):  
  O código-fonte deve ser estruturado de forma a permitir a criação de testes unitários e de integração isolados, sem dependência direta de infraestrutura externa (banco real, filas).

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Inspeção estrutural confirmando uso de interfaces/mocks para dependências externas nas classes de domínio testadas.

**Contexto: Plataforma, Desempenho e Dados**

* \[NF-10\] (Desempenho):  
  O tempo de carregamento inicial das páginas e das requisições principais não deve exceder 3 segundos em redes de banda larga padrão.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de medição: Teste de performance utilizando ferramentas de medição (ex: Lighthouse, GTmetrix).

* \[NF-11\] (Confiabilidade e Persistência):  
  As transações envolvendo dados críticos operacionais e financeiros devem respeitar rigorosamente as propriedades ACID (Atomicidade, Consistência, Isolamento e Durabilidade).

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Testes de integração validando o rollback automático de transações em caso de erro sistêmico.

* \[NF-12\] (Disponibilidade):  
  A plataforma deve manter disponibilidade mínima de 99% em horário comercial, considerando que a operação logística (roteirização, bloqueio de frota, SLA) depende de acesso contínuo ao sistema.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Monitoramento de uptime durante período de simulação/homologação, registrando indisponibilidades não planejadas.

* \[NF-13\] (Escalabilidade):  
  A  arquitetura do sistema deve suportar o aumento do volume de dados (pedidos, viagens, veículos) sem degradação significativa de desempenho, dado o caráter corporativo da solução, com uma transportadora por implantação e múltiplos estabelecimentos (matriz e filiais)

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

- Critério de medição: Testes de carga simulando aumento progressivo de registros no banco, avaliando o tempo de resposta das principais consultas.

* \[NF-14\] (Integridade e Backup de Dados):  
  O sistema deve garantir mecanismos de backup periódico do banco de dados, permitindo a restauração de informações operacionais e financeiras em caso de falha.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

- Critério de medição: Execução de rotina de backup e teste de restauração validando a integridade dos dados recuperados.

## 2.3 REGRAS DE NEGÓCIO

As regras de negócio definem os limites, comportamentos e restrições que regem o funcionamento da aplicação, garantindo conformidade com os objetivos organizacionais e legais. Abaixo estão listadas as principais regras aplicáveis ao sistema:

**Contexto: Identidade e Acesso (IAM)**

* \[RN-01\] Restrição de Criação de Perfis:  
  Apenas usuários com o perfil "Administrador do Sistema" (*SysAdmin*) têm permissão para cadastrar, editar ou inativar contas de funcionários no sistema.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Clientes e Contratos Comerciais**

* \[RN-02\] Gestão de Tabelas de Frete:  
  Apenas usuários autenticados com os perfis de "Perfil Financeiro" ou "Diretoria" podem inserir ou alterar regras de precificação e contratos de clientes embarcadores.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Pedidos de Transporte**

* \[RN-03\] Rastreabilidade e Bloqueio de Edição:  
  Após um pedido de transporte assumir o status de "Em Rota", seus dados de origem, destino e itens não podem mais ser excluídos ou alterados sistemicamente.

  Prioridade: ☐ Essencial ☒ Importante ☐ Desejável

**Contexto: Planejamento e Gestão de Viagens**

* \[RN-04\] Limite de Capacidade de Frota:  
  Durante a consolidação de cargas no armazém (WMS), o somatório do peso e volume dos pedidos não pode ultrapassar a capacidade máxima do veículo selecionado.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-05\] Fechamento Operacional de Viagem:  
  Uma viagem roteirizada só será finalizada no sistema se todas as cargas a ela vinculadas tiverem uma ocorrência registrada (entregue, avariada ou devolvida). Para AVARIADO, não pode haver avaria PENDENTE

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-06\] Compatibilidade de Cargas na Consolidação:  
  Apenas cargas com características compatíveis (tipo, peso, destino, janela de tempo) podem ser consolidadas em uma mesma viagem. O tipo de carga é um domínio fechado (SECA, REFRIGERADA ou PERIGOSA) e é um dos critérios de compatibilidade avaliados na consolidação

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-07\] Dupla Validação para Início de Viagem:  
  Uma viagem só pode ser iniciada se, simultaneamente, o veículo e o motorista designados estiverem aptos.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-08\] Bloqueio de Fechamento de Viagem com Avaria Pendente:  
  Uma viagem não pode ser finalizada caso existam avarias registradas sem tratamento (justificativa ou encerramento) associadas a alguma de suas cargas.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-09\] Reversão de Status em Caso de Cancelamento:  
  Caso um pedido de transporte já vinculado a uma viagem seja cancelado antes do status "Em Rota", a viagem deve recalcular automaticamente sua capacidade utilizada, liberando o espaço correspondente.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Frota e Manutenção**

* \[RN-10\] Bloqueio Sistêmico de Veículos:  
  O sistema deve impedir a alocação em viagens de veículos que possuam ordens de serviço pendentes na oficina ou documentação (IPVA/Licenciamento) com status de vencida.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-11\] Vínculo entre Ordem de Serviço e Liberação de Veículo:  
  Um veículo com Ordem de Serviço aberta e não concluída não pode ter seu bloqueio removido, mesmo que a documentação esteja regular.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Motoristas e Jornada**

* \[RN-12\] Inaptidão de Motoristas:  
  É estritamente proibido designar motoristas para uma viagem caso estejam com a CNH/Exames vencidos ou tenham excedido os limites legais da escala de descanso.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Financeiro e Faturamento**

* \[RN-13\] Liberação de Faturamento:  
  A rotina de cálculo final e a emissão do faturamento do frete nas contas a receber só podem ser executadas após a carga receber o status definitivo de “Entregue” ou “Devolvida”, sendo gerado um faturamento por cliente da viagem e não sendo permitido o faturamento automático de cargas avariadas.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-14\] Espelho e Documentos Fiscais:  
  O Espelho Fiscal só pode ser gerado para viagem já montada (planejada, ainda não iniciada) e sem pendências fiscais bloqueantes. A viagem só pode ser iniciada depois que os documentos fiscais (CT-e e MDF-e) emitidos manualmente no portal da SEFAZ forem registrados no sistema e arquivo XML anexado. O MDF-e é encerrado no sistema na conclusão da viagem.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Notificações, Dashboard e Relatórios**

* \[RN-15\] Alerta Automático de Violação de SLA:  
  O sistema deve gerar um alerta automático sempre que uma carga estiver a menos de 20% do tempo restante para violação do prazo de SLA contratado.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

* \[RN-16\] Restrição de Acesso a Relatórios Financeiros:  
  Relatórios contendo dados financeiros consolidados (faturamento, custos, contas a receber) só podem ser gerados ou visualizados por usuários dos perfis "Perfil Financeiro" ou "Diretoria".

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

**Contexto: Auditoria**

* \[RN-17\] Imutabilidade de Log de Auditoria:  
  Nenhum registro de auditoria (log) pode ser alterado ou excluído por qualquer perfil de usuário, incluindo o SysAdmin, após sua criação.

  Prioridade: ☒ Essencial ☐ Importante ☐ Desejável

# **3 DOCUMENTO DE ESPECIFICAÇÃO DE MODELAGEM (DEM)** 

## 3.1 MODELAGEM DE DADOS

### **3.1.1 Entidade-Relacionamento**

### Figura 1 \- Panorama Geral Diagrama de Entidade-Relacionamento

### Fonte: Produzido por João Victor dos Santos Gomes.

### Figura 2 \- Diagrama de Entidade-Relacionamento fluxo IAM auditoria

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### 

### 

### Figura 3 \- Diagrama de Entidade-Relacionamento fluxo Cliente e Contratos****

### Fonte: Produzido por João Victor dos Santos Gomes

### 

### 

### Figura 4 \- Diagrama de Entidade-Relacionamento fluxo Cargas e Armazém

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 5 \- Diagrama de Entidade-Relacionamento fluxo Viagens e Roteirização

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 6 \- Diagrama de Entidade-Relacionamento fluxo Frotas e Manutenção

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 7 \- Diagrama de Entidade-Relacionamento fluxo Motoristas e Jornada

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 8 \- Diagrama de Entidade-Relacionamento fluxo Rastreabilidade e Ocorrência

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 9 \- Diagrama de Entidade-Relacionamento fluxo Financeiro e Faturamento

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 10 \- Diagrama de Entidade-Relacionamento fluxo Notificações e Inteligência de Dados

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 11 \- Diagrama de Entidade-Relacionamento fluxo Transportadora e Estabelecimento

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### 

### 

### Figura 12 \- Diagrama de Entidade-Relacionamento fluxo Município e Parte

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 13 \- Diagrama de Entidade-Relacionamento fluxo Proprietário, CIOT e Vale-Pedágio

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### Figura 14 \- Diagrama de Entidade-Relacionamento fluxo Espelho e Documento Fiscal

### ****

### Fonte: Produzido por João Victor dos Santos Gomes

### 

### **3.1.2 Dicionário de Dados**

| Nome da tabela: perfil |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Armazena os perfis de acesso disponíveis no sistema (Diretoria, Administração, Financeiro, Gestão, Operacional, Manutenção, Motorista), utilizados para restringir funcionalidades por tipo de usuário. O perfil Diretoria herda as permissões do perfil Financeiro. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_perfil | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela perfil. |
| nome | VARCHAR(50) | 50 caracteres | Valor único (UNIQUE); NOT NULL | \- | Nome descritivo do registro. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: setor |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Armazena os setores organizacionais da empresa aos quais um usuário pode estar vinculado. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_setor | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela setor. |
| nome | VARCHAR(60) | 60 caracteres | Valor único (UNIQUE); NOT NULL | \- | Nome descritivo do registro. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: permissao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Catálogo de permissões granulares que podem ser atribuídas a um perfil de acesso. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_permissao | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela permissão. |
| codigo | VARCHAR(60) | 60 caracteres | Valor único (UNIQUE); NOT NULL | \- | Código único da permissão, utilizado internamente pelo sistema (ex.: FATURAMENTO\_EMITIR). |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: perfil\_permissao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Tabela associativa que vincula quais permissões cada perfil possui. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_perfil | BIGINT | 8 bytes | Chave primária (auto-incremento); Chave estrangeira → perfil.id\_perfil; NOT NULL | Sequência automática | Identificador único da tabela perfil\_permissao. |
| id\_permissao | BIGINT | 8 bytes | Chave primária (auto-incremento); Chave estrangeira → permissao.id\_permissao; NOT NULL | Sequência automática | Identificador único da tabela perfil\_permissao. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: usuario |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Armazena os dados de autenticação e cadastro de todos os usuários do sistema, independentemente do perfil. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_usuario | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela usuario. |
| nome | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome descritivo do registro. |
| email | VARCHAR(150) | 150 caracteres | Valor único (UNIQUE); NOT NULL; CHECK (email \= lower(email)) | \- | Endereço de e-mail do registro. |
| telefone | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Número de telefone de contato. |
| senha\_hash | VARCHAR(255) | 255 caracteres | NOT NULL | \- | Hash da senha do usuário, armazenado de forma criptografada (nunca em texto plano). |
| ativo | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| data\_criacao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora de criação do registro. |
| id\_perfil | BIGINT | 8 bytes | Chave estrangeira → perfil.id\_perfil; NOT NULL | \- | Identificador do perfil de acesso do usuário no sistema. |
| id\_setor | BIGINT | 8 bytes | Chave estrangeira → setor.id\_setor; NOT NULL | \- | Identificador do setor organizacional ao qual o usuário pertence. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: token\_redefinicao\_senha |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Registra os tokens temporários gerados para o fluxo de recuperação/redefinição de senha do usuário. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_token | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela token\_redefinicao\_senha. |
| codigo\_hash | VARCHAR(255) | 255 caracteres | NOT NULL | \- | Hash do código de verificação enviado ao usuário, armazenado de forma segura (não reversível). |
| data\_expiracao | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora de expiração do token. |
| utilizado | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se o token de redefinição de senha já foi utilizado. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: log\_auditoria |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Registra de forma imutável todas as operações críticas realizadas no sistema (criação, alteração e exclusão) para fins de rastreabilidade e conformidade. Particionada por mês (data\_registro); a retenção é feita descartando partições antigas. Nunca registra senha\_hash, tokens nem CPF/CNH em claro. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_log | BIGINT | 8 bytes | Chave primária composta (id\_log, data\_registro); NOT NULL | Sequência automática | Identificador único da tabela log\_auditoria. |
| entidade | VARCHAR(60) | 60 caracteres | NOT NULL | \- | Nome da entidade/tabela de negócio afetada pela operação registrada no log de auditoria. |
| id\_registro | BIGINT | 8 bytes | NOT NULL | \- | Identificador do registro afetado pela operação no log de auditoria. |
| operacao | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Tipo de operação realizada sobre o registro (ex.: CREATE, UPDATE, DELETE). |
| valores\_anteriores | JSONB | \- | NOT NULL | '{}' | Snapshot (JSON) dos valores do registro antes da alteração. |
| valores\_novos | JSONB | \- | NOT NULL | '{}' | Snapshot (JSON) dos valores do registro após a alteração. |
| ip\_origem | VARCHAR(45) | 45 caracteres | NOT NULL | \- | Endereço IP de origem da requisição que gerou o registro de auditoria. |
| data\_registro | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o registro foi efetuado. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: transportadora |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Armazena a transportadora titular da implantação (uma por instalação), dona do CNPJ raiz e do RNTRC usado na frota própria. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_transportadora | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela transportadora. |
| razao\_social | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Razão social da transportadora. |
| cnpj\_raiz | CHAR(8) | 8 caracteres | NOT NULL; UNIQUE; CHECK (cnpj\_raiz \~ '^\[0-9A-Z\]{8}\$'). | \- | Oito primeiros caracteres do CNPJ, comuns à matriz e às filiais (aceita o formato alfanumérico). |
| rntrc | VARCHAR(8) | 8 caracteres | NULL | \- | Registro Nacional de Transportadores Rodoviários de Cargas (ANTT) da transportadora. |
| ativa | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se a transportadora está ativa (TRUE) ou inativa (FALSE). |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: estabelecimento |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Armazena a matriz e as filiais da transportadora, cada uma com CNPJ próprio (emitente dos documentos fiscais). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_estabelecimento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela estabelecimento. |
| id\_transportadora | BIGINT | 8 bytes | Chave estrangeira → transportadora.id\_transportadora; NOT NULL | \- | Transportadora à qual o estabelecimento pertence. |
| tipo | VARCHAR(10) | 10 caracteres | NOT NULL; CHECK (tipo IN ('MATRIZ','FILIAL')) | \- | Tipo do estabelecimento. |
| nome | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome descritivo do estabelecimento. |
| cnpj | CHAR(14) | 14 caracteres | NOT NULL; UNIQUE; CHECK (cnpj \~ '^\[0-9A-Z\]{12}\[0-9\]{2}\$') | \- | CNPJ completo do estabelecimento (começa com cnpj\_raiz da transportadora; aceita o formato alfanumérico). |
| inscricao\_estadual | VARCHAR(20) | 20 caracteres | NULL | \- | Inscrição estadual do estabelecimento. |
| id\_endereco | BIGINT | 8 bytes | Chave estrangeira → endereco.id\_endereco; NOT NULL | \- | Endereço do estabelecimento. |
| ativo | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o estabelecimento está ativo (TRUE) ou inativo (FALSE). |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: usuario\_estabelecimento |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Identidade, Acesso e Auditoria (IAM) |  |  |  |  |  |
| **Definição:** Associa usuários aos estabelecimentos em que podem atuar (escopo de acesso por estabelecimento). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; parte da chave primária composta; NOT NULL | \- | Usuário autorizado. |
| id\_estabelecimento | BIGINT | 8 bytes | Chave estrangeira → estabelecimento.id\_estabelecimento; parte da chave primária composta; NOT NULL | \- | Estabelecimento em que o usuário pode atuar. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: cliente\_embarcador |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Clientes e Contratos Comerciais |  |  |  |  |  |
| **Definição:** Armazena os dados cadastrais dos clientes embarcadores (donos da carga) que contratam os serviços de transporte. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_cliente | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela cliente\_embarcador. |
| razao\_social | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Razão social do cliente embarcador. |
| nome\_fantasia | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Nome fantasia do cliente embarcador. |
| cnpj | VARCHAR(14) | 14 caracteres | Valor único (UNIQUE); NOT NULL; CHECK (cnpj \~ '^\[0-9A-Z\]{12}\[0-9\]{2}\$') | \- | CNPJ do cliente embarcador, sem máscara (aceita o formato alfanumérico). |
| email | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Endereço de e-mail do registro. |
| telefone | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Número de telefone de contato. |
| ativo | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| data\_cadastro | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o cadastro foi realizado. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: contato\_cliente |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Clientes e Contratos Comerciais |  |  |  |  |  |
| **Definição:** Armazena os contatos (pessoas físicas) vinculados a um cliente embarcador. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_contato | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela contato\_cliente. |
| nome | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome descritivo do registro. |
| cargo | VARCHAR(60) | 60 caracteres | NOT NULL | \- | Cargo/função do contato dentro da empresa do cliente embarcador. |
| email | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Endereço de e-mail do registro. |
| telefone | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Número de telefone de contato. |
| principal | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se este é o contato principal do cliente embarcador. |
| id\_cliente | BIGINT | 8 bytes | Chave estrangeira → cliente\_embarcador.id\_cliente; NOT NULL | \- | Identificador do cliente embarcador relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: contrato\_cliente |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Clientes e Contratos Comerciais |  |  |  |  |  |
| **Definição:** Armazena os contratos comerciais firmados com os clientes embarcadores, incluindo prazos de SLA e regras de penalidade. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_contrato | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela contrato\_cliente. |
| numero\_contrato | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número de identificação do contrato comercial. |
| data\_inicio | DATE | \- | NOT NULL | \- | Data de início de vigência do registro. |
| data\_fim | DATE | \- | NULL; CHECK (data\_fim \>= data\_inicio) | \- | Data de fim de vigência do registro. Nula para contratos com vigência aberta (prazo indeterminado). |
| prazo\_sla\_horas | INT | 4 bytes | NOT NULL | \- | Prazo de SLA contratado, expresso em horas. |
| percentual\_alerta\_sla | DECIMAL(5,2) | 5,2 (precisão,escala) | NOT NULL | \- | Percentual do prazo de SLA restante a partir do qual um alerta automático é disparado. |
| percentual\_multa\_atraso | DECIMAL(5,2) | 5,2 (precisão,escala) | NOT NULL | \- | Percentual de multa aplicado sobre o valor do frete em caso de atraso na entrega. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL; CHECK (status IN (‘ATIVO’, ’ENCERRADO’))” | \- | Situação atual do contrato. Domínio controlado. Valores possíveis: ATIVO, ENCERRADO. |
| id\_cliente | BIGINT | 8 bytes | Chave estrangeira → cliente\_embarcador.id\_cliente; NOT NULL | \- | Identificador do cliente embarcador relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: tabela\_frete |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Clientes e Contratos Comerciais |  |  |  |  |  |
| **Definição:** Armazena as tabelas de frete vigentes vinculadas a um contrato, utilizadas para o cálculo automático do faturamento. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_tabela\_frete | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela tabela\_frete. |
| nome | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome descritivo do registro. |
| vigencia\_inicio | DATE | \- | NOT NULL | \- | Data inicial de vigência do registro. |
| vigencia\_fim | DATE | \- | NULL; CHECK (vigencia\_fim \>= vigencia\_inicio) | \- | Data final de vigência do registro. Nula para tabelas com vigência aberta (prazo indeterminado). |
| ativa | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| id\_contrato | BIGINT | 8 bytes | Chave estrangeira → contrato\_cliente.id\_contrato; NOT NULL | \- | Identificador do contrato comercial relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: regra\_precificacao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Clientes e Contratos Comerciais |  |  |  |  |  |
| **Definição:** Armazena as regras específicas de precificação (por faixa de peso, rota, etc.) que compõem uma tabela de frete. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_regra | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela regra\_precificacao. |
| tipo\_calculo | VARCHAR(25) | 25 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: FIXO, POR\_KM, POR\_KG, MISTO. |
| uf\_origem | CHAR(2) | 2 caracteres | NOT NULL | \- | Unidade Federativa (estado) de origem aplicável à regra de precificação. |
| uf\_destino | CHAR(2) | 2 caracteres | NOT NULL | \- | Unidade Federativa (estado) de destino aplicável à regra de precificação. |
| peso\_min\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Peso mínimo, em quilogramas, para aplicação da faixa de precificação. |
| peso\_max\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Peso máximo, em quilogramas, para aplicação da faixa de precificação. |
| valor\_base | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a base. |
| valor\_por\_km | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a por km. |
| valor\_por\_kg | DECIMAL(10,4) | 10,4 (precisão,escala) | NOT NULL | \- | Valor monetário referente a por kg. |
| percentual\_ad\_valorem | DECIMAL(5,2) | 5,2 (precisão,escala) | NOT NULL | \- | Percentual de seguro (ad valorem) aplicado sobre o valor declarado da carga. |
| id\_tabela\_frete | BIGINT | 8 bytes | Chave estrangeira → tabela\_frete.id\_tabela\_frete; NOT NULL | \- | Identificador da tabela de frete aplicada ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

## 

| Nome da tabela: endereco |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena endereços reutilizáveis pelo sistema (origem/destino de pedidos, localização de centros de distribuição e paradas de viagem). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_endereco | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela endereco. |
| logradouro | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Nome da rua/avenida do endereço. |
| numero | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Número do imóvel/local no endereço (número de porta). |
| complemento | VARCHAR(60) | 60 caracteres | NOT NULL | \- | Complemento do endereço (apartamento, bloco, referência etc.). |
| bairro | VARCHAR(80) | 80 caracteres | NOT NULL | \- | Bairro do endereço. |
| cidade | VARCHAR(80) | 80 caracteres | NOT NULL | \- | Cidade do endereço. |
| uf | CHAR(2) | 2 caracteres | NOT NULL | \- | Unidade Federativa (estado) do endereço. |
| cep | VARCHAR(8) | 8 caracteres | NOT NULL; CHECK (cep \~ '^\[0-9\]{8}\$') | \- | Código de Endereçamento Postal (CEP) do endereço, somente dígitos, sem hífen. |
| latitude | DECIMAL(9,6) | 9,6 (precisão,escala) | NOT NULL | \- | Coordenada geográfica (latitude) do ponto registrado. |
| longitude | DECIMAL(9,6) | 9,6 (precisão,escala) | NOT NULL | \- | Coordenada geográfica (longitude) do ponto registrado. |
| codigo\_ibge | CHAR(7) | 7 caracteres | Chave estrangeira → municipio.codigo\_ibge; NULL durante a migração, NOT NULL depois | \- | Município do endereço. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: centro\_distribuicao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena os centros de distribuição (armazéns) operados pela transportadora. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_cd | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela centro\_distribuicao. |
| nome | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome descritivo do registro. |
| ativo | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| id\_endereco | BIGINT | 8 bytes | Chave estrangeira → endereco.id\_endereco; NOT NULL | \- | Identificador do endereço relacionado ao registro. |
| id\_estabelecimento | BIGINT | 8 bytes | Chave estrangeira → estabelecimento.id\_estabelecimento; NOT NULL | \- | Estabelecimento (matriz ou filial) que mantém o centro de distribuição. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: doca |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena as docas de recebimento e expedição de um centro de distribuição. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_doca | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela doca. |
| codigo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Código de identificação da doca dentro do centro de distribuição. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: RECEBIMENTO, EXPEDICAO, MISTA. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: LIVRE, OCUPADA, INTERDITADA. |
| id\_cd | BIGINT | 8 bytes | Chave estrangeira → centro\_distribuicao.id\_cd; NOT NULL | \- | Identificador do centro de distribuição relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: posicao\_estoque |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena as posições físicas de estoque (endereçamento) disponíveis dentro de um centro de distribuição. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_posicao | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela posicao\_estoque. |
| codigo | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Código de endereçamento da posição de estoque (corredor/prateleira/nível). |
| corredor | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Corredor físico do armazém em que a posição de estoque está localizada. |
| prateleira | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Prateleira física do armazém em que a posição de estoque está localizada. |
| nivel | INT | 4 bytes | NOT NULL | \- | Nível (andar/prateleira) da posição de estoque dentro do corredor. |
| capacidade\_max\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Capacidade máxima de peso suportada, em quilogramas. |
| ocupada | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se a posição de estoque está atualmente ocupada por um lote de carga. |
| id\_cd | BIGINT | 8 bytes | Chave estrangeira → centro\_distribuicao.id\_cd; NOT NULL | \- | Identificador do centro de distribuição relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: pedido\_transporte |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena os pedidos de transporte registrados pelos clientes embarcadores, com os dados gerais da carga a ser transportada. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_pedido | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela pedido\_transporte. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| numero\_pedido | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número de identificação do pedido de transporte. |
| tipo\_carga | VARCHAR(50) | 50 caracteres | NOT NULL; CHECK (tipo\_carga IN ('SECA','REFRIGERADA','PERIGOSA')).  | \- | Tipo da carga transportada. Domínio controlado. Valores possíveis: SECA, REFRIGERADA, PERIGOSA. |
| peso\_total\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Peso total da carga do pedido, em quilogramas. |
| volume\_total\_m3 | DECIMAL(10,3) | 10,3 (precisão,escala) | NOT NULL | \- | Volume total da carga do pedido, em metros cúbicos. |
| janela\_entrega\_inicio | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora inicial da janela de entrega solicitada para o pedido. |
| janela\_entrega\_fim | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora final da janela de entrega solicitada para o pedido. |
| status | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: AGUARDANDO\_CONSOLIDACAO, CONSOLIDADO, EM\_ROTA, ENTREGUE, AVARIADO, DEVOLVIDO, CANCELADO. |
| data\_criacao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora de criação do registro. |
| id\_cliente | BIGINT | 8 bytes | Chave estrangeira → cliente\_embarcador.id\_cliente; NOT NULL | \- | Identificador do cliente embarcador relacionado ao registro. |
| id\_cd | BIGINT | 8 bytes | Chave estrangeira → centro\_distribuicao.id\_cd; NOT NULL | \- | Identificador do centro de distribuição relacionado ao registro. |
| id\_endereco\_origem | BIGINT | 8 bytes | Chave estrangeira → endereco.id\_endereco; NOT NULL | \- | Identificador do endereço de origem da carga. |
| id\_endereco\_destino | BIGINT | 8 bytes | Chave estrangeira → endereco.id\_endereco; NOT NULL | \- | Identificador do endereço de destino da carga. |
| id\_usuario\_cadastro | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário que realizou o cadastro. |
| id\_remetente | BIGINT | 8 bytes | Chave estrangeira → parte.id\_parte; NOT NULL | \- | Remetente da carga. |
| id\_destinatario | BIGINT | 8 bytes | Chave estrangeira → parte.id\_parte; NOT NULL | \- | Destinatário da carga. |
| tomador | VARCHAR(15) | 15 caracteres | NOT NULL; CHECK (tomador IN ('REMETENTE','DESTINATARIO','EXPEDIDOR','RECEBEDOR','OUTRO')) | 'REMETENTE' | Papel da parte que paga o frete. |
| id\_tomador | BIGINT | 8 bytes | Chave estrangeira → parte.id\_parte; NULL | \- | Parte tomadora quando o tomador não é remetente nem destinatário (CHECK: obrigatória nesse caso). |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: item\_carga |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena os itens que compõem um pedido de transporte (detalhamento da mercadoria). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_item | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela item\_carga. |
| descricao | VARCHAR(200) | 200 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| quantidade | INT | 4 bytes | NOT NULL | \- | Quantidade numérica do item. |
| peso\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Peso do item de carga, em quilogramas. |
| volume\_m3 | DECIMAL(10,3) | 10,3 (precisão,escala) | NOT NULL | \- | Volume do item de carga, em metros cúbicos. |
| valor\_declarado | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a declarado. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: municipio |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena a tabela de referência de municípios do IBGE (carga inicial de cerca de 5.570 linhas). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| codigo\_ibge | CHAR(7) | 7 caracteres | Chave primária; NOT NULL | \- | Código do município no IBGE (7 dígitos). |
| nome | VARCHAR(80) | 80 caracteres | NOT NULL | \- | Nome do município. |
| uf | CHAR(2) | 2 caracteres | NOT NULL | \- | Unidade Federativa do município. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: parte |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Armazena as pessoas físicas ou jurídicas que aparecem nos documentos de transporte (remetente, destinatário e tomador). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_parte | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela parte. |
| tipo\_pessoa | CHAR(1) | 1 caractere | NOT NULL; CHECK (tipo\_pessoa IN ('F','J')) | \- | Pessoa física (F) ou jurídica (J). |
| documento | VARCHAR(14) | 14 caracteres | NOT NULL; UNIQUE; CHECK ((tipo\_pessoa \= 'F' AND documento \~ '^\[0-9\]{11}$')OR(tip{o}_{p}essoa='J'ANDdocumento~{'}^{[}0-9A-Z]12[0-9]2$')) | \- | CPF ou CNPJ da parte, somente caracteres válidos, sem máscara. |
| nome | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Nome ou razão social da parte. |
| inscricao\_estadual | VARCHAR(20) | 20 caracteres | NULL | \- | Inscrição estadual da parte, quando contribuinte. |
| email | VARCHAR(150) | 150 caracteres | NULL | \- | E-mail de contato da parte. |
| telefone | VARCHAR(20) | 20 caracteres | NULL | \- | Telefone de contato da parte. |
| id\_endereco | BIGINT | 8 bytes | Chave estrangeira → endereco.id\_endereco; NOT NULL | \- | Endereço da parte. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: lote\_carga |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Representa o agrupamento físico de um pedido de transporte armazenado em uma posição de estoque do centro de distribuição. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_lote | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela lote\_carga. |
| codigo\_lote | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Código de identificação do lote de carga. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: RECEBIDO, ARMAZENADO, EM\_SEPARACAO, EXPEDIDO. |
| data\_recebimento | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora de recebimento do lote no centro de distribuição. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |
| id\_posicao\_atual | BIGINT | 8 bytes | Chave estrangeira → posicao\_estoque.id\_posicao; NULL; CHECK ((status IN (‘ARMAZENADO’,’EM\_SEPARACAO’) AND id\_posicao\_atual IS NOT NULL) OR (status IN (‘RECEBIDO’,’EXPEDIDO’) AND id\_posicao\_atual IS NULL)) | \- | Obrigatória quando status for ARMAZENADO ou EM\_SEPARACAO. Nula quando for RECEBIDO ou EXPEDIDO. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: movimentacao\_interna |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Registra as movimentações internas de um lote de carga dentro do armazém (entre posições de estoque e docas). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_movimentacao | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela movimentacao\_interna. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: RECEBIMENTO, TRANSFERENCIA, EXPEDICAO. |
| data\_movimentacao | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora em que a movimentação interna ocorreu. |
| observacao | VARCHAR(255) | 255 caracteres | NOT NULL | \- | Observação textual livre sobre o registro. |
| id\_lote | BIGINT | 8 bytes | Chave estrangeira → lote\_carga.id\_lote; NOT NULL | \- | Identificador do lote de carga relacionado ao registro. |
| id\_posicao\_origem | BIGINT | 8 bytes | Chave estrangeira → posicao\_estoque.id\_posicao; NULL; CHECK ((tipo IN (‘TRANSFERENCIA’,’EXPEDICAO’) AND id\_posicao\_origem IS NOT NULL) OR (tipo \= ‘RECEBIMENTO’ AND id\_posicao\_origem IS NULL)) | \- | Identificador da posição de estoque de origem da movimentação. Obrigatória quando o tipo for TRANSFERENCIA ou EXPEDICAO. Nula quando for RECEBIMENTO |
| id\_posicao\_destino | BIGINT | 8 bytes | Chave estrangeira → posicao\_estoque.id\_posicao; NULL; CHECK ((tipo IN (‘TRANSFERENCIA’,’RECEBIMENTO’) AND id\_posicao\_destino IS NOT NULL) OR (tipo \= ‘EXPEDICAO’ AND id\_posicao\_destino IS NULL)) | \- | Identificador da posição de estoque de destino da movimentação. Obrigatória quando o tipo for TRANSFERENCIA ou RECEBIMENTO. Nula quando for EXPEDICAO |
| id\_doca | BIGINT | 8 bytes | Chave estrangeira → doca.id\_doca; NOT NULL | \- | Identificador da doca utilizada na movimentação. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: avaria |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Cargas e Armazém (WMS) |  |  |  |  |  |
| **Definição:** Registra as avarias identificadas em mercadorias durante a movimentação, armazenagem ou transporte de um pedido. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_avaria | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela avaria. |
| descricao | TEXT | \- | NOT NULL | \- | Texto descritivo detalhando o registro. |
| id\_arquivo | BIGINT | 8 bytes | Chave estrangeira → arquivo.id\_arquivo; NULL | \- | Arquivo de evidência (foto ou documento) da avaria. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PENDENTE, JUSTIFICADA, ENCERRADA. |
| justificativa | TEXT | \- | NULL; CHECK ((status \= ‘PENDENTE’ AND justificativa IS NULL) OR (status IN (‘JUSTIFICADA’,’ENCERRADA’) AND justificativa IS NOT NULL))” | \- | Obrigatória quando status for JUSTIFICADA ou ENCERRADA. Nula quando for PENDENTE. |
| data\_registro | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o registro foi efetuado. |
| data\_tratamento | TIMESTAMPTZ | \- | NULL; CHECK (data\_tratamento \>= data\_registro); CHECK ((status \= ‘PENDENTE’ AND data\_tratamento IS NULL) OR (status IN (‘JUSTIFICADA’,’ENCERRADA’) AND data\_tratamento IS NOT NULL))) | \- | Obrigatória quando status for JUSTIFICADA ou ENCERRADA. Nula quando for PENDENTE |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |
| id\_lote | BIGINT | 8 bytes | Chave estrangeira → lote\_carga.id\_lote; NOT NULL | \- | Identificador do lote de carga relacionado ao registro. |
| id\_usuario\_registro | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário que efetuou o registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: viagem |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Planejamento e Gestão de Viagens |  |  |  |  |  |
| **Definição:** Armazena as viagens criadas a partir da consolidação de pedidos de transporte, vinculando veículo, motorista e roteiro. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_viagem | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela viagem. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| codigo\_viagem | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Código de identificação da viagem. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PLANEJADA, EM\_ROTA, CONCLUIDA, CANCELADA. |
| distancia\_prevista\_km | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Distância total prevista para a viagem, em quilômetros. |
| peso\_total\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Peso total da carga do pedido, em quilogramas. |
| volume\_total\_m3 | DECIMAL(10,3) | 10,3 (precisão,escala) | NOT NULL | \- | Volume total da carga do pedido, em metros cúbicos. |
| capacidade\_utilizada\_pct | DECIMAL(5,2) | 5,2 (precisão,escala) | NOT NULL | \- | Percentual da capacidade do veículo já utilizado pelos pedidos consolidados na viagem. |
| data\_saida\_prevista | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora previstas para a saída da viagem. |
| data\_inicio\_real | TIMESTAMPTZ | \- | NULL; CHECK ((status IN (’EM\_ROTA’,’CONCLUIDA’) AND data\_inicio\_real IS NOT NULL) OR (status \= ‘PLANEJADA’ AND data\_inicio\_real IS NULL) OR status \= ‘CANCELADA’) | \- | Obrigatória quando status for EM\_ROTA ou CONCLUIDA. Nula quando for PLANEJADA |
| data\_fim\_real | TIMESTAMPTZ | \- | NULL; CHECK (data\_fim\_real \>= data\_inicio\_real); CHECK (status \<\> ‘CONCLUIDA’ OR data\_fim\_real IS NOT NULL) | \- | Obrigatória quando status for CONCLUIDA. |
| data\_criacao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora de criação do registro. |
| id\_veiculo | BIGINT | 8 bytes | Chave estrangeira → veiculo.id\_veiculo; NOT NULL; UNIQUE parcial (id\_veiculo) WHERE status IN (‘PLANEJADA’,’EM\_ROTA’) | \- | Identificador do veículo relacionado ao registro. |
| id\_motorista | BIGINT | 8 bytes | Chave estrangeira → motorista.id\_motorista; NOT NULL; UNIQUE parcial (id\_motorista) WHERE status IN (‘PLANEJADA’,’EM\_ROTA’) | \- | Identificador do motorista relacionado ao registro. |
| id\_cd\_origem | BIGINT | 8 bytes | Chave estrangeira → centro\_distribuicao.id\_cd; NOT NULL | \- | Identificador do centro de distribuição de origem da viagem. |
| id\_usuario\_criacao | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário que criou o registro. |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: parada\_viagem |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Planejamento e Gestão de Viagens |  |  |  |  |  |
| **Definição:** Armazena as paradas (coleta/entrega) que compõem o roteiro de uma viagem, incluindo a ordem sugerida e a efetivamente realizada. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_parada | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela parada\_viagem. |
| sequencia | INT | 4 bytes | NULL; CHECK ((status \= ‘PENDENTE’ AND sequencia IS NULL) OR (status \= ‘CONCLUIDA’ AND sequencia IS NOT NULL) OR status \= ‘CANCELADA’) | \- | Ordem final/efetiva da parada dentro do roteiro da viagem. Nula enquanto status for PENDENTE. Obrigatória quando CONCLUIDA, pois representa a ordem efetiva/final (diferente da sequencia\_sugerida). |
| sequencia\_sugerida | INT | 4 bytes | NOT NULL | \- | Ordem sugerida automaticamente pelo sistema para a parada, com base em distância. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: COLETA, ENTREGA. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PENDENTE, CONCLUIDA, CANCELADA. |
| data\_chegada\_prevista | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora previstas para chegada na parada. |
| data\_chegada\_real | TIMESTAMPTZ | \- | NULL; CHECK ((status \= ‘PENDENTE’ AND data\_chegada\_real IS NULL) OR (status \= ‘CONCLUIDA’ AND data\_chegada\_real IS NOT NULL) OR status \= ‘CANCELADA’) | \- | Obrigatória quando status for CONCLUIDA. Nula quando for PENDENTE. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Identificador da viagem relacionada ao registro. |
| id\_endereco | BIGINT | 8 bytes | Chave estrangeira → endereco.id\_endereco; NOT NULL | \- | Identificador do endereço relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: viagem\_pedido |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Planejamento e Gestão de Viagens |  |  |  |  |  |
| **Definição:** Tabela associativa que vincula os pedidos de transporte consolidados em uma viagem e sua parada de entrega correspondente. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_viagem\_pedido | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela viagem\_pedido. |
| data\_vinculo | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora em que o pedido foi vinculado à viagem. |
| ativo | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Identificador da viagem relacionada ao registro. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |
| id\_parada\_entrega | BIGINT | 8 bytes | Chave estrangeira → parada\_viagem.id\_parada; NULL | \- | Identificador da parada da viagem em que a entrega ocorre. Nula enquanto a viagem não tiver sido roteirizada. Regra validada na camada de serviço |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: veiculo |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena o cadastro dos veículos e implementos da frota própria e terceirizada. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_veiculo | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela veiculo. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| placa | VARCHAR(7) | 7 caracteres | Valor único (UNIQUE); NOT NULL; CHECK (placa \~ '^\[A-Z\]{3}\[0-9\]\[A-Z0-9\]\[0-9\]{2}\$') | \- | Placa de identificação do veículo. |
| renavam | VARCHAR(11) | 11 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número do RENAVAM (Registro Nacional de Veículos Automotores) do veículo. |
| chassi | VARCHAR(17) | 17 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número do chassi do veículo. |
| marca | VARCHAR(50) | 50 caracteres | NOT NULL | \- | Marca/fabricante do veículo. |
| modelo | VARCHAR(50) | 50 caracteres | NOT NULL | \- | Modelo do veículo. |
| ano\_fabricacao | INT | 4 bytes | NOT NULL | \- | Ano de fabricação do veículo. |
| tipo | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: CAVALO\_TRATOR, CARRETA, TRUCK, VAN, UTILITARIO. |
| origem\_frota | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PROPRIA, TERCEIRIZADA. |
| capacidade\_max\_kg | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Capacidade máxima de peso suportada, em quilogramas. |
| capacidade\_max\_m3 | DECIMAL(10,3) | 10,3 (precisão,escala) | NOT NULL | \- | Capacidade máxima de volume suportada, em metros cúbicos. |
| km\_atual | INT | 4 bytes | NOT NULL | \- | Quilometragem atual do veículo, atualizada a cada viagem. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: DISPONIVEL, EM\_VIAGEM, BLOQUEADO, MANUTENCAO, INATIVO. |
| motivo\_bloqueio | VARCHAR(255) | 255 caracteres | NULL; CHECK (status \<\> ‘BLOQUEADO’ OR (motivo\_bloqueio IS NOT NULL AND length(trim(motivo\_bloqueio)) \> 0)) | \- | Obrigatório (texto não vazio) quando status for BLOQUEADO. |
| id\_veiculo\_acoplado | BIGINT | 8 bytes | Chave estrangeira → veiculo.id\_veiculo; NULL; CHECK (id\_veiculo\_acoplado \!= id\_veiculo) | \- | Identificador do implemento/veículo acoplado (ex.: carreta vinculada ao cavalo mecânico). Não pode referenciar o próprio veículo. |
| tara\_kg | INT | 4 bytes | NULL; CHECK (tara\_kg \> 0\) | \- | Tara do veículo em quilogramas. |
| uf\_licenciamento | CHAR(2) | 2 caracteres | NULL | \- | UF de licenciamento do veículo. |
| tipo\_rodado | VARCHAR(2) | 2 caracteres | NULL | \- | Código do tipo de rodado (MDF-e: 01 Truck, 02 Toco, 03 Cavalo mecânico, 04 VAN, 05 Utilitário, 06 Outros). |
| tipo\_carroceria | VARCHAR(2) | 2 caracteres | NULL | \- | Código do tipo de carroceria (MDF-e: 00 Não aplicável, 01 Aberta, 02 Fechada/Baú, 03 Graneleira, 04 Porta container, 05 Sider). |
| id\_proprietario | BIGINT | 8 bytes | Chave estrangeira → proprietario\_veiculo.id\_proprietario; NULL (obrigatória quando origem\_frota \= 'TERCEIRIZADA') | \- | Proprietário do veículo terceirizado. |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: proprietario\_veiculo |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena o proprietário de veículo terceirizado, titular do RNTRC usado nesses veículos. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_proprietario | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela proprietario\_veiculo. |
| tipo\_pessoa | CHAR(1) | 1 caractere | NOT NULL; CHECK (tipo\_pessoa IN ('F','J')) | \- | Pessoa física (F) ou jurídica (J). |
| documento | VARCHAR(14) | 14 caracteres | NOT NULL; CHECK ((tipo\_pessoa \= 'F' AND documento \~ '^\[0-9\]{11}$')OR(tip{o}_{p}essoa='J'ANDdocumento~{'}^{[}0-9A-Z]12[0-9]2$')) | \- | CPF ou CNPJ do proprietário, sem máscara. |
| nome | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Nome ou razão social do proprietário. |
| rntrc | VARCHAR(8) | 8 caracteres | NULL | \- | RNTRC do proprietário (ANTT). |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: documento\_veiculo |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena os documentos obrigatórios de um veículo (IPVA, licenciamento) e suas respectivas datas de vencimento. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_documento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela documento\_veiculo. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: IPVA, LICENCIAMENTO. |
| exercicio | INT | 4 bytes | NOT NULL | \- | Ano de exercício/referência do documento do veículo (ex.: exercício do IPVA). |
| data\_vencimento | DATE | \- | NOT NULL | \- | Data de vencimento do documento/lançamento. |
| situacao | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: REGULAR, PENDENTE, VENCIDO. |
| id\_veiculo | BIGINT | 8 bytes | Chave estrangeira → veiculo.id\_veiculo; NOT NULL | \- | Identificador do veículo relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: apolice\_seguro |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena as apólices de seguro vinculadas a cada veículo da frota. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_apolice | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela apolice\_seguro. |
| seguradora | VARCHAR (100) | 100 caracteres | NOT NULL | \- | Nome da seguradora responsável pela apólice. |
| numero\_apolice | VARCHAR (40) | 40 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número de identificação da apólice de seguro. |
| data\_inicio | DATE | \- | NOT NULL | \- | Data de início de vigência do registro. |
| data\_vencimento | DATE | \- | NOT NULL | \- | Data de vencimento do documento/lançamento. |
| valor\_cobertura | DECIMAL (12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a cobertura. |
| id\_veiculo | BIGINT | 8 bytes | Chave estrangeira → veiculo.id\_veiculo; NOT NULL | \- | Identificador do veículo relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: plano\_manutencao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena o plano de manutenção preventiva de cada veículo, com os critérios de acionamento (quilometragem e/ou tempo). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_plano | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela plano\_manutencao. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| criterio | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: KM, TEMPO, KM\_OU\_TEMPO. |
| intervalo\_km | INT | 4 bytes | NOT NULL | \- | Intervalo, em quilômetros rodados, entre uma manutenção preventiva e a próxima. |
| intervalo\_dias | INT | 4 bytes | NOT NULL | \- | Intervalo, em dias, entre uma manutenção preventiva e a próxima. |
| km\_ultima\_manutencao | INT | 4 bytes | NULL; CHECK (km\_ultima\_manutencao \>= 0\) | \- | Quilometragem registrada na última manutenção realizada no veículo. Preenchida em conjunto com data\_ultima\_manutencao (ou ambas nulas). |
| data\_ultima\_manutencao | DATE | \- | NULL | \- | Data em que a última manutenção preventiva foi realizada. Preenchida em conjunto com km\_ultima\_manutencao (ou ambas nulas). Não pode ser posterior à data atual |
| km\_proxima | INT | 4 bytes | NOT NULL | \- | Quilometragem prevista para a próxima manutenção do veículo. |
| data\_proxima | DATE | \- | NOT NULL | \- | Data prevista para a próxima manutenção preventiva. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: EM\_DIA, PROXIMO\_VENCIMENTO, VENCIDO. |
| id\_veiculo | BIGINT | 8 bytes | Chave estrangeira → veiculo.id\_veiculo; NOT NULL | \- | Identificador do veículo relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: ordem\_servico |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena as ordens de serviço abertas para a oficina, referentes a manutenções preventivas ou corretivas de um veículo. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_os | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela ordem\_servico. |
| numero\_os | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número de identificação da ordem de serviço. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PREVENTIVA, CORRETIVA. |
| descricao | TEXT | \- | NOT NULL | \- | Texto descritivo detalhando o registro. |
| defeito\_critico | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se o veículo apresenta um defeito crítico que impede sua alocação em viagens. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: ABERTA, EM\_ANDAMENTO, CONCLUIDA, CANCELADA. |
| data\_abertura | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora de abertura da ordem de serviço. |
| data\_conclusao | TIMESTAMPTZ | \- | NULL; CHECK (data\_conclusao \>= data\_abertura); CHECK (status \<\> ‘CONCLUIDA’ OR data\_conclusao IS NOT NULL) | \- | Data e hora de conclusão da ordem de serviço. Obrigatória quando status for CONCLUIDA |
| id\_veiculo | BIGINT | 8 bytes | Chave estrangeira → veiculo.id\_veiculo; NOT NULL | \- | Identificador do veículo relacionado ao registro. |
| id\_plano | BIGINT | 8 bytes | Chave estrangeira → plano\_manutencao.id\_plano; NULL | \- | Identificador do plano de manutenção que originou o registro. Obrigatório apenas quando o tipo for PREVENTIVA. Deve ser nulo para manutenções do tipo CORRETIVA. |
| id\_usuario\_responsavel | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário responsável pelo registro. |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: peca |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena o catálogo e o controle de estoque de peças e pneus utilizados nas ordens de serviço. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_peca | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela peca. |
| codigo | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Código interno (SKU) da peça no estoque. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| categoria | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PECA, PNEU, LUBRIFICANTE, OUTRO. |
| quantidade\_estoque | INT | 4 bytes | NOT NULL | \- | Quantidade numérica do item. |
| estoque\_minimo | INT | 4 bytes | NOT NULL | \- | Quantidade mínima de estoque da peça antes de disparar um alerta de reposição. |
| custo\_unitario | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Custo unitário da peça no momento da utilização na ordem de serviço. |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: item\_ordem\_servico |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Frota e Manutenção |  |  |  |  |  |
| **Definição:** Armazena as peças efetivamente consumidas em uma ordem de serviço, dando baixa no estoque. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_item\_os | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela item\_ordem\_servico. |
| quantidade | INT | 4 bytes | NOT NULL | \- | Quantidade numérica do item. |
| custo\_unitario | DECIMAL(10,2) | 10,2 (precisão,escala) | NOT NULL | \- | Custo unitário da peça no momento da utilização na ordem de serviço. |
| id\_os | BIGINT | 8 bytes | Chave estrangeira → ordem\_servico.id\_os; NOT NULL | \- | Identificador da ordem de serviço relacionada ao registro. |
| id\_peca | BIGINT | 8 bytes | Chave estrangeira → peca.id\_peca; NOT NULL | \- | Identificador da peça utilizada no reparo. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: motorista |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Motoristas e Jornada |  |  |  |  |  |
| **Definição:** Armazena o cadastro de motoristas próprios e terceirizados, incluindo o vínculo com usuário do sistema e status de aptidão. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_motorista | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela motorista. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| nome | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome descritivo do registro. |
| cpf | VARCHAR(11) | 11 caracteres | Valor único (UNIQUE); NOT NULL; CHECK (cpf \~ '^\[0-9\]{11}\$') | \- | CPF (Cadastro de Pessoa Física) do motorista, somente dígitos, sem máscara. |
| telefone | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Número de telefone de contato. |
| email | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Endereço de e-mail do registro. |
| tipo\_vinculo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PROPRIO, TERCEIRIZADO. |
| empresa\_terceirizada | VARCHAR(150) | 150 caracteres | NULL | \- | Nome da empresa terceirizada à qual o motorista está vinculado, quando aplicável. Preenchimento obrigatório apenas se o motorista não for frota própria. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: APTO, INAPTO. |
| motivo\_inaptidao | VARCHAR(255) | 255 caracteres | NULL | \- | Descrição do motivo que tornou o motorista inapto para alocação. Obrigatório (texto não vazio) quando status for INAPTO. Nulo quando for APTO. |
| ativo | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| data\_cadastro | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o cadastro foi realizado. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |
| id\_regra\_jornada | BIGINT | 8 bytes | Chave estrangeira → regra\_jornada.id\_regra\_jornada; NOT NULL | \- | Identificador da regra de jornada aplicada ao motorista. |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: documento\_motorista |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Motoristas e Jornada |  |  |  |  |  |
| **Definição:** Armazena os documentos obrigatórios do motorista (CNH, exame toxicológico) e suas datas de validade. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_documento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela documento\_motorista. |
| tipo | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: CNH, EXAME\_TOXICOLOGICO. |
| numero | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Número do documento (ex.: número da CNH ou de outro documento). |
| categoria | VARCHAR(3) | 3 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: A, B, C, D, E. |
| data\_emissao | DATE | \- | NOT NULL | CURRENT\_TIMESTAMP | Data de emissão do documento/registro. |
| data\_validade | DATE | \- | NOT NULL | \- | Data de validade do documento. |
| situacao | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: VALIDO, VENCIDO. |
| id\_motorista | BIGINT | 8 bytes | Chave estrangeira → motorista.id\_motorista; NOT NULL | \- | Identificador do motorista relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: regra\_jornada |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Motoristas e Jornada |  |  |  |  |  |
| **Definição:** Armazena os parâmetros legais de jornada e descanso aplicáveis aos motoristas. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_regra\_jornada | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela regra\_jornada. |
| nome | VARCHAR(60) | 60 caracteres | NOT NULL | \- | Nome descritivo do registro. |
| limite\_horas\_direcao\_dia | DECIMAL(4,2) | 4,2 (precisão,escala) | NOT NULL | \- | Limite legal de horas de direção permitidas por dia. |
| limite\_horas\_jornada\_dia | DECIMAL(4,2) | 4,2 (precisão,escala) | NOT NULL | \- | Limite legal de horas de jornada de trabalho permitidas por dia. |
| descanso\_minimo\_horas | DECIMAL(4,2) | 4,2 (precisão,escala) | NOT NULL | \- | Quantidade mínima de horas de descanso exigida entre jornadas, conforme a legislação. |
| vigencia\_inicio | DATE | \- | NOT NULL | \- | Data inicial de vigência do registro. |
| ativa | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: registro\_jornada |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Motoristas e Jornada |  |  |  |  |  |
| **Definição:** Registra as horas de jornada e direção efetivamente cumpridas pelo motorista, geralmente vinculadas a uma viagem. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_jornada | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela registro\_jornada. |
| tipo\_registro | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: DIRECAO, JORNADA, PAUSA. |
| data\_inicio | TIMESTAMPTZ | \- | NOT NULL | \- | Data de início de vigência do registro. |
| data\_fim | TIMESTAMPTZ | \- | NULL; CHECK (data\_fim \>= data\_inicio) | \- | Data de fim de vigência do registro. Nula enquanto o registro estiver aberto. Obrigatória quando data\_fim estiver preenchida |
| horas\_dirigidas | DECIMAL(4,2) | 4,2 (precisão,escala) | NULL; CHECK (horas\_dirigidas \>= 0\) | \- | Quantidade de horas dirigidas pelo motorista no registro de jornada. |
| id\_motorista | BIGINT | 8 bytes | Chave estrangeira → motorista.id\_motorista; NOT NULL | \- | Identificador do motorista relacionado ao registro. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Identificador da viagem relacionada ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: escala\_descanso |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Motoristas e Jornada |  |  |  |  |  |
| **Definição:** Registra os períodos de descanso obrigatório cumpridos pelo motorista, utilizados para liberar sua alocação em novas viagens. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_escala | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela escala\_descanso. |
| data\_inicio\_descanso | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora de início do período de descanso. |
| data\_fim\_descanso | TIMESTAMPTZ | \- | NULL; CHECK (data\_fim\_descanso \>= data\_inicio\_descanso); CHECK (liberado \= FALSE OR data\_fim\_descanso IS NOT NULL) | \- | Data e hora de fim do período de descanso. Obrigatória quando liberado for verdadeiro |
| horas\_descanso\_cumpridas | DECIMAL(4,2) | 4,2 (precisão,escala) | NULL; CHECK (horas\_descanso\_cumpridas \>= 0\) | \- | Quantidade de horas de descanso efetivamente cumpridas pelo motorista no período. Obrigatória quando liberado for verdadeiro |
| liberado | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se o motorista está liberado para nova alocação após o cumprimento do descanso. |
| id\_motorista | BIGINT | 8 bytes | Chave estrangeira → motorista.id\_motorista; NOT NULL | \- | Identificador do motorista relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

## 

| Nome da tabela: evento\_rastreamento |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Rastreabilidade e Ocorrências |  |  |  |  |  |
| **Definição:** Registra, em formato de linha do tempo, todos os eventos de mudança de status ocorridos em um pedido de transporte ao longo da operação. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_evento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela evento\_rastreamento. |
| tipo\_evento | VARCHAR(40) | 40 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: MUDANCA\_STATUS, ATUALIZACAO\_SLA, OUTRO. |
| status\_anterior | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Situação do pedido antes da ocorrência do evento registrado. |
| status\_novo | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Situação do pedido após a ocorrência do evento registrado. |
| descricao | VARCHAR(255) | 255 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| origem | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: WEB. |
| data\_evento | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora em que o evento de rastreamento ocorreu. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Identificador da viagem relacionada ao registro. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: ocorrencia\_entrega |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Rastreabilidade e Ocorrências |  |  |  |  |  |
| **Definição:** Registra as ocorrências de entrega informadas pelo motorista/equipe operacional (entregas, avarias, atrasos e devoluções). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_ocorrencia | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela ocorrencia\_entrega. |
| tipo | VARCHAR(30) | 30 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: ENTREGUE, AVARIA, ATRASO, DEVOLUCAO. |
| descricao | TEXT | \- | NOT NULL | \- | Texto descritivo detalhando o registro. |
| latitude | DECIMAL(9,6) | 9,6 (precisão,escala) | NOT NULL | \- | Coordenada geográfica (latitude) do ponto registrado. |
| longitude | DECIMAL(9,6) | 9,6 (precisão,escala) | NOT NULL | \- | Coordenada geográfica (longitude) do ponto registrado. |
| data\_ocorrencia | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora em que a ocorrência foi registrada. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Identificador da viagem relacionada ao registro. |
| id\_motorista | BIGINT | 8 bytes | Chave estrangeira → motorista.id\_motorista; NOT NULL | \- | Identificador do motorista relacionado ao registro. |
| id\_usuario\_registro | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário que efetuou o registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: comprovante\_entrega |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Rastreabilidade e Ocorrências |  |  |  |  |  |
| **Definição:** Armazena os comprovantes (foto, assinatura ou documento) anexados a uma ocorrência de entrega. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_comprovante | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela comprovante\_entrega. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: FOTO, ASSINATURA, DOCUMENTO. |
| id\_arquivo | BIGINT | 8 bytes | Chave estrangeira → arquivo.id\_arquivo; NOT NULL | \- | Arquivo do comprovante (foto, assinatura ou documento). |
| nome\_recebedor | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Nome de quem recebeu a entrega, informado no comprovante. |
| documento\_recebedor | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Número do documento de identificação de quem recebeu a entrega. |
| data\_registro | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o registro foi efetuado. |
| id\_ocorrencia | BIGINT | 8 bytes | Chave estrangeira → ocorrencia\_entrega.id\_ocorrencia; NOT NULL | \- | Identificador da ocorrência de entrega relacionada ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: sla\_acompanhamento |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Rastreabilidade e Ocorrências |  |  |  |  |  |
| **Definição:** Armazena o acompanhamento do Acordo de Nível de Serviço (SLA) de cada pedido de transporte, incluindo prazos e alertas de violação. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_sla | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela sla\_acompanhamento. |
| prazo\_limite | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora limite para cumprimento do SLA do pedido. |
| tempo\_restante\_pct | DECIMAL(5,2) | 5,2 (precisão,escala) | NULL | \- | Percentual do prazo de SLA ainda restante até o vencimento. Deve permitir nulo na criação ou antes do primeiro recálculo. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: NO\_PRAZO, EM\_RISCO, VIOLADO, CONCLUIDO. |
| data\_entrega\_real | TIMESTAMPTZ | \- | NULL; CHECK ((status \= ‘CONCLUIDO’ AND data\_entrega\_real IS NOT NULL) OR (status \<\> ‘CONCLUIDO’ AND data\_entrega\_real IS NULL)) | \- | Data e hora reais da entrega da carga. Obrigatória quando status for CONCLUIDO. Nula nos demais |
| entregue\_no\_prazo | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se a entrega foi concluída dentro do prazo do SLA contratado. |
| data\_atualizacao | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora da última atualização do registro. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; Valor único (UNIQUE); NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |
| id\_contrato | BIGINT | 8 bytes | Chave estrangeira → contrato\_cliente.id\_contrato; NOT NULL | \- | Identificador do contrato comercial relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: custo\_viagem |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Registra os custos operacionais estimados e realizados de uma viagem (pedágio, diesel, adiantamentos). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_custo | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela custo\_viagem. |
| tipo | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PEDAGIO, DIESEL, ADIANTAMENTO, OUTRO. Para PEDAGIO, registra-se apenas o valor estimado; o valor realizado consta em vale\_pedagio. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| consumo\_diesel\_litros | DECIMAL(8,2) | 8,2 (precisão,escala) | NOT NULL | \- | Consumo estimado ou realizado de diesel na viagem, em litros. |
| valor\_estimado | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a estimado. |
| valor\_realizado | DECIMAL(12,2) | 12,2 (precisão,escala) | NULL; CHECK (valor\_realizado \>= 0\) | \- | Valor monetário referente a realizado. Nulo enquanto o custo for apenas estimado |
| data\_lancamento | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o custo foi lançado. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Identificador da viagem relacionada ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: faturamento |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena o faturamento gerado a partir da conclusão de uma viagem, calculado com base na tabela de frete do cliente. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_faturamento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela faturamento. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| numero\_faturamento | VARCHAR(30) | 30 caracteres | Valor único (UNIQUE); NOT NULL | \- | Número de identificação do faturamento emitido. |
| valor\_frete | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a frete. |
| valor\_multa\_sla | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a multa sla. |
| valor\_total | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a total. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PENDENTE, EMITIDO, CANCELADO. |
| data\_emissao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data de emissão do documento/registro. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL; UNIQUE (id\_viagem, id\_cliente) | \- | Identificador da viagem relacionada ao registro. |
| id\_cliente | BIGINT | 8 bytes | Chave estrangeira → cliente\_embarcador.id\_cliente; NOT NULL | \- | Identificador do cliente embarcador relacionado ao registro. |
| id\_tabela\_frete | BIGINT | 8 bytes | Chave estrangeira → tabela\_frete.id\_tabela\_frete; NOT NULL | \- | Identificador da tabela de frete aplicada ao registro. |
| id\_usuario\_emissao | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário que emitiu o registro. |
| atualizado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da última atualização do registro. |
| version | BIGINT | 8 bytes | NOT NULL | \- | Número de versão para controle de concorrência otimista. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: item\_faturamento |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena o detalhamento do faturamento por pedido de transporte incluído na viagem faturada. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_item\_faturamento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela item\_faturamento. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| valor\_frete | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário referente a frete. |
| id\_faturamento | BIGINT | 8 bytes | Chave estrangeira → faturamento.id\_faturamento; NOT NULL | \- | Identificador do faturamento relacionado ao registro. |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NOT NULL | \- | Identificador do pedido de transporte relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: ciot |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena o CIOT (Código Identificador da Operação de Transporte) informado para a viagem, quando exigido. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_ciot | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela ciot. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL; UNIQUE | \- | Viagem a que o CIOT se refere. |
| numero | VARCHAR(20) | 20 caracteres | NOT NULL; UNIQUE | \- | Número do CIOT. |
| valor | NUMERIC(14,2) | 14,2 (precisão,escala) | NOT NULL; CHECK (valor \>= 0\) | \- | Valor do frete declarado no CIOT. |
| status | VARCHAR(15) | 15 caracteres | NOT NULL; CHECK (status IN (‘ATIVO’, ’ENCERRADO’)) | \- | Situação do CIOT informada pelo operador. Domínio controlado. Valores possíveis: ATIVO, ENCERRADO. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: vale\_pedagio |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena o vale-pedágio informado para a viagem. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_vale\_pedagio | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela vale\_pedagio. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Viagem a que o vale-pedágio se refere. |
| numero | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Número do vale-pedágio. |
| valor | NUMERIC(14,2) | 14,2 (precisão,escala) | NOT NULL; CHECK (valor \>= 0\) | \- | Valor do vale-pedágio. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: arquivo |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena os metadados dos arquivos anexados ao sistema (XML e PDF dos documentos fiscais, PDF do espelho, evidências de avarias, comprovantes de entrega e relatórios exportados). O binário fica fora do banco. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_arquivo | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela arquivo. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| chave\_armazenamento | VARCHAR(255) | 255 caracteres | NOT NULL; UNIQUE | \- | Chave do objeto no armazenamento de arquivos. |
| nome\_original | VARCHAR(255) | 255 caracteres | NOT NULL | \- | Nome do arquivo enviado. |
| tipo\_mime | VARCHAR(100) | 100 caracteres | NOT NULL | \- | Tipo MIME do arquivo. |
| tamanho\_bytes | BIGINT | 8 bytes | NOT NULL; CHECK (tamanho\_bytes \> 0\) | \- | Tamanho do arquivo em bytes. |
| sha256 | CHAR(64) | 64 caracteres | NOT NULL | \- | Hash SHA-256 do conteúdo, para prova de integridade. |
| enviado\_em | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora do envio. |
| id\_usuario\_envio | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NULL | \- | Usuário que enviou o arquivo. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: espelho\_fiscal |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena cada versão do espelho fiscal gerado para uma viagem concluída: relatório consolidado de conferência que não emite documento fiscal. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_espelho\_fiscal | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela espelho\_fiscal. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NOT NULL | \- | Viagem a que o espelho se refere. |
| id\_faturamento | BIGINT | 8 bytes | Chave estrangeira → faturamento.id\_faturamento; NULL | \- | Faturamento vinculado ao espelho, quando já emitido. |
| versao | BIGINT | 8 bytes | NOT NULL; CHECK (versao \>= 1\) | 1 | Número da versão do espelho para a viagem. |
| status | VARCHAR(20) | 20 caracteres | NOT NULL; CHECK (status IN ('GERADO','RETORNO\_PARCIAL','CONCLUIDO','SUBSTITUIDO','CANCELADO')) | 'GERADO' | Situação do espelho. |
| dados | JSONB | \- | NOT NULL | \- | Retrato imutável dos dados consolidados na geração (partes, carga, veículo, motorista, frete, CFOP/CST/ICMS informados). |
| data\_geracao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora da geração do espelho. |
| id\_arquivo\_pdf | BIGINT | 8 bytes | Chave estrangeira → arquivo.id\_arquivo; NULL | \- | PDF do espelho, quando exportado e armazenado. |
| id\_usuario\_geracao | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Usuário que gerou o espelho. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: documento\_fiscal |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena o retorno dos documentos fiscais (NF-e, CT-e e MDF-e) emitidos manualmente no portal da SEFAZ ou recebidos do embarcador. O sistema registra e concilia, não emite. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_documento\_fiscal | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela documento\_fiscal. |
| public\_id | UUID | 16 bytes | NOT NULL; UNIQUE | gen\_random\_uuid() | Identificador público usado pela API. |
| id\_espelho\_fiscal | BIGINT | 8 bytes | Chave estrangeira → espelho\_fiscal.id\_espelho\_fiscal; NULL | \- | Espelho que originou o documento (nulo para NF-e recebida do embarcador). |
| tipo | VARCHAR(5) | 5 caracteres | NOT NULL; CHECK (tipo IN ('NFE','CTE','MDFE')) | \- | Tipo do documento fiscal. |
| modelo | CHAR(2) | 2 caracteres | NOT NULL; CHECK ((tipo \= ‘NFE’ AND modelo \= ‘55’) OR (tipo \= ‘CTE’ AND modelo \= ‘57’) OR (tipo \= ‘MDFE’ AND modelo \= ‘58’))” | \- | Modelo do documento, conforme o tipo: NFE \= 55, CTE \= 57, MDFE \= 58\. |
| serie | VARCHAR(3) | 3 caracteres | NOT NULL | \- | Série do documento. |
| numero | INT | 4 bytes | NOT NULL | \- | Número do documento. |
| chave\_acesso | CHAR(44) | 44 caracteres | NOT NULL; UNIQUE; CHECK (chave\_acesso \~ '^\[0-9A-Z\]{44}\$') | \- | Chave de acesso do documento, com dígito verificador validado pela aplicação. |
| status | VARCHAR(15) | 15 caracteres | NOT NULL; CHECK (status IN ('AUTORIZADO','ENCERRADO','CANCELADO')) | 'AUTORIZADO' | Situação do documento. |
| protocolo\_autorizacao | VARCHAR(20) | 20 caracteres | NULL | \- | Protocolo de autorização informado no retorno. Obrigatório apenas quando o documento for autorizado, mantendo a consistência lógica com data\_autorizacao |
| data\_emissao | TIMESTAMPTZ | \- | NOT NULL | \- | Data e hora de emissão do documento. |
| data\_autorizacao | TIMESTAMPTZ | \- | NULL | \- | Data e hora da autorização do documento. |
| valor\_total | NUMERIC(14,2) | 14,2 (precisão,escala) | NOT NULL; CHECK (valor\_total \>= 0\) | \- | Valor total do documento. |
| id\_estabelecimento\_emitente | BIGINT | 8 bytes | Chave estrangeira → estabelecimento.id\_estabelecimento; NULL | \- | Estabelecimento emitente (CT-e e MDF-e). |
| id\_parte\_emitente | BIGINT | 8 bytes | Chave estrangeira → parte.id\_parte; NULL | \- | Parte emitente (NF-e do remetente). |
| id\_pedido | BIGINT | 8 bytes | Chave estrangeira → pedido\_transporte.id\_pedido; NULL | \- | Pedido a que o documento se refere (nulo em MDF-e). |
| id\_viagem | BIGINT | 8 bytes | Chave estrangeira → viagem.id\_viagem; NULL | \- | Viagem a que o documento se refere. |
| id\_faturamento | BIGINT | 8 bytes | Chave estrangeira → faturamento.id\_faturamento; NULL | \- | Faturamento (fatura) a que o documento se refere. |
| id\_arquivo\_xml | BIGINT | 8 bytes | Chave estrangeira → arquivo.id\_arquivo; NULL | \- | XML do documento (obrigatório para CT-e e MDF-e). |
| id\_arquivo\_pdf | BIGINT | 8 bytes | Chave estrangeira → arquivo.id\_arquivo; NULL | \- | PDF (DACTE/DAMDFE) do documento. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: documento\_fiscal\_vinculo |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Associa documentos fiscais entre si (CT-e referencia NF-e; MDF-e referencia CT-e). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_documento\_pai | BIGINT | 8 bytes | Chave estrangeira → documento\_fiscal.id\_documento\_fiscal; parte da chave primária composta; NOT NULL | \- | Documento referenciado (NF-e ou CT-e). |
| id\_documento\_filho | BIGINT | 8 bytes | Chave estrangeira → documento\_fiscal.id\_documento\_fiscal; parte da chave primária composta; NOT NULL | \- | Documento que referencia (CT-e ou MDF-e). |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: lancamento\_financeiro |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Financeiro e Faturamento |  |  |  |  |  |
| **Definição:** Armazena os lançamentos financeiros (contas a pagar e a receber) originados de faturamentos e custos de viagem. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_lancamento | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela lancamento\_financeiro. |
| tipo | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PAGAR, RECEBER. |
| descricao | VARCHAR(150) | 150 caracteres | NOT NULL | \- | Texto descritivo detalhando o registro. |
| valor | DECIMAL(12,2) | 12,2 (precisão,escala) | NOT NULL | \- | Valor monetário do lançamento financeiro. |
| data\_vencimento | DATE | \- | NOT NULL | \- | Data de vencimento do documento/lançamento. |
| data\_liquidacao | DATE | \- | NULL; CHECK ((status IN (‘PAGO’,’RECEBIDO’) AND data\_liquidacao IS NOT NULL) OR (status IN (‘PENDENTE’,’ATRASADO’) AND data\_liquidacao IS NULL)) | \- | Data em que o lançamento financeiro foi efetivamente liquidado. Obrigatória quando status for PAGO ou RECEBIDO. Nula quando for PENDENTE ou ATRASADO |
| status | VARCHAR(20) | 20 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PENDENTE, PAGO, RECEBIDO, ATRASADO. |
| data\_criacao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora de criação do registro. |
| id\_faturamento | BIGINT | 8 bytes | Chave estrangeira → faturamento.id\_faturamento; NOT NULL | \- | Identificador do faturamento relacionado ao registro. |
| id\_custo | BIGINT | 8 bytes | Chave estrangeira → custo\_viagem.id\_custo; NOT NULL | \- | Identificador do custo de viagem relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: notificacao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Notificações, Dashboard e Relatórios (Inteligência de Dados) |  |  |  |  |  |
| **Definição:** Armazena as notificações geradas pelo sistema a partir de eventos críticos (documentos vencidos, desvios de rota, manutenções pendentes, riscos de SLA). |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_notificacao | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela notificação. |
| tipo\_evento | VARCHAR(40) | 40 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: DOCUMENTO\_VENCIDO, DESVIO\_ROTA, MANUTENCAO\_PENDENTE, SLA\_EM\_RISCO, OUTRO. |
| severidade | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: INFO, ALERTA, CRITICO. |
| titulo | VARCHAR(120) | 120 caracteres | NOT NULL | \- | Título resumido da notificação exibido ao usuário. |
| mensagem | TEXT | \- | NOT NULL | \- | Texto da mensagem exibida ao destinatário da notificação. |
| entidade\_origem | VARCHAR(60) | 60 caracteres | NOT NULL | \- | Nome da entidade/tabela de negócio que originou o evento que gerou a notificação. |
| id\_entidade\_origem | BIGINT | 8 bytes | NOT NULL | \- | Identificador do registro na entidade de origem que motivou a notificação. |
| data\_criacao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora de criação do registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: notificacao\_destinatario |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Notificações, Dashboard e Relatórios (Inteligência de Dados) |  |  |  |  |  |
| **Definição:** Tabela associativa que registra os usuários destinatários de uma notificação e o status de leitura. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_destinatario | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela notificacao\_destinatario. |
| lida | BOOLEAN | 1 byte | NOT NULL | FALSE | Indica se a notificação já foi lida pelo destinatário. |
| data\_leitura | TIMESTAMPTZ | \- | NULL; CHECK ((lida \= TRUE AND data\_leitura IS NOT NULL) OR (lida \= FALSE AND data\_leitura IS NULL)) | \- | Data e hora em que a notificação foi lida pelo destinatário. Obrigatória quando lida for verdadeiro. Nula quando for falso. |
| id\_notificacao | BIGINT | 8 bytes | Chave estrangeira → notificacao.id\_notificacao; NOT NULL | \- | Identificador da notificação relacionada ao registro. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: regra\_notificacao |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Notificações, Dashboard e Relatórios (Inteligência de Dados) |  |  |  |  |  |
| **Definição:** Armazena as regras que definem quais perfis devem ser notificados e com qual antecedência para cada tipo de evento crítico. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_regra\_notificacao | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela regra\_notificacao. |
| tipo\_evento | VARCHAR(40) | 40 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: DOCUMENTO\_VENCIDO, DESVIO\_ROTA, MANUTENCAO\_PENDENTE, SLA\_EM\_RISCO. |
| antecedencia\_dias | INT | 4 bytes | NOT NULL | \- | Quantidade de dias de antecedência com que o alerta deve ser disparado antes do evento crítico. |
| ativa | BOOLEAN | 1 byte | NOT NULL | TRUE | Indica se o registro está ativo (TRUE) ou inativo (FALSE) no sistema. |
| id\_perfil | BIGINT | 8 bytes | Chave estrangeira → perfil.id\_perfil; NOT NULL | \- | Identificador do perfil de acesso do usuário no sistema. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: relatorio\_gerado |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Notificações, Dashboard e Relatórios (Inteligência de Dados) |  |  |  |  |  |
| **Definição:** Registra os relatórios operacionais e financeiros exportados pelos usuários, incluindo os parâmetros utilizados na geração. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_relatorio | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela relatorio\_gerado. |
| tipo\_relatorio | VARCHAR(50) | 50 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: OPERACIONAL, FINANCEIRO, FROTA, SLA. |
| formato | VARCHAR(10) | 10 caracteres | NOT NULL | \- | Domínio controlado. Valores possíveis: PDF, XLSX. |
| parametros | JSONB | \- | NOT NULL | '{}' | Parâmetros utilizados na geração do relatório (filtros, período, formato). |
| id\_arquivo | BIGINT | 8 bytes | Chave estrangeira → arquivo.id\_arquivo; NOT NULL | \- | Arquivo do relatório exportado (PDF ou XLSX). |
| data\_geracao | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o relatório foi gerado. |
| id\_usuario | BIGINT | 8 bytes | Chave estrangeira → usuario.id\_usuario; NOT NULL | \- | Identificador do usuário relacionado ao registro. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

| Nome da tabela: indicador\_kpi |  |  |  |  |  |
| ----- | ----- | ----- | ----- | ----- | ----- |
| **Serviço:** Notificações, Dashboard e Relatórios (Inteligência de Dados) |  |  |  |  |  |
| **Definição:** Armazena os indicadores de desempenho (KPIs) calculados periodicamente para exibição no dashboard executivo. |  |  |  |  |  |
| **Nome da Coluna** | **Tipo de Dados** | **Tamanho** | **Restrições** | **Valor Padrão** | **Descrição** |
| id\_indicador | BIGINT | 8 bytes | Chave primária (auto-incremento); NOT NULL | Sequência automática | Identificador único da tabela indicador\_kpi. |
| codigo | VARCHAR(40) | 40 caracteres | NOT NULL | \- | Código do indicador (ex.: rentabilidade\_por\_rota, ociosidade\_frota, otif). |
| valor | DECIMAL (14,4) | 14,4 (precisão,escala) | NOT NULL | \- | Valor numérico calculado para o indicador no período de referência. |
| periodo\_inicio | DATE | \- | NOT NULL | \- | Data inicial do período de referência do indicador. |
| periodo\_fim | DATE | \- | NOT NULL | \- | Data final do período de referência do indicador. |
| data\_calculo | TIMESTAMPTZ | \- | NOT NULL | CURRENT\_TIMESTAMP | Data e hora em que o cálculo do indicador foi realizado. |

**Fonte: Produzido por João Victor dos Santos Gomes.**

##  

## 

## 

## 

## 

## 

## 

## 

## 

