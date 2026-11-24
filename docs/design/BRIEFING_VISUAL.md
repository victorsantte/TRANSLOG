# Briefing visual v3 — TransLog (Neobrutalismo "Concreto", colorimetria de sinais)

Espírito: moderno, direto, jovem (neobrutalismo): bordas grossas, sombra dura deslocada, tipografia mono nos rótulos. Referências de FORMA em docs/design/referencias/; as CORES vêm deste briefing (o amarelo das referências virou cor de aviso).
É um sistema CORPORATIVO de logística: legibilidade e densidade de informação vêm antes da decoração. Neutro em gênero e sóbrio. Adesivos geométricos (círculo, triângulo, quadrado, estrela) só no Login e em estados vazios, nas cores de base (nunca nas de sinal).

## Estratégia de cor
1. BASE NEUTRA QUENTE ("Concreto"): off-white, cinza-concreto e aço claro. Baixíssima saturação, quase sem matiz. O neobrutalismo vem do concreto bruto.
2. CONTRASTE: tinta preto-café (#1B1916) e COBALTO (#2A4FE8) para ações. Contraste de temperatura (fundo quente × acento frio) e de valor (claro × escuro).
3. TRÍADE DE SINAIS RESERVADA: VERDE, AMARELO e VERMELHO só para estado e alerta. Nunca decoração, marca, categoria neutra ou série de gráfico comum. Como a base é neutra, os sinais são as únicas cores "falantes" do sistema.
4. HIERARQUIA DE CROMA: sinais têm saturação MAIOR que a base. Cada sinal tem 3 níveis: suave (fundo de faixas e linhas), sinal (chip e barra) e forte (ícone e texto sobre branco).
5. REGRA 60-30-10: 60% canvas e papel; 30% concreto e aço (barra lateral, cabeçalhos, cartões de destaque); 10% cobalto, tinta e sinais.
6. SEM ALARMISMO: no máximo 1 ou 2 elementos vermelhos por tela. Amarelo para "atenção"; vermelho só para falha real (vencido, violado, avariado, bloqueado).
7. ACESSIBILIDADE: o estado NUNCA é comunicado só por cor. Todo chip e todo alerta tem ÍCONE + TEXTO. Faixas de alerta ganham uma barra lateral de 8 px na cor do sinal (os fundos suaves ficam próximos do canvas em luminosidade).
8. FORA DA PALETA: laranja (ambíguo entre amarelo e vermelho), rosa, lilás e roxo, e marrom/bege saturado (próximo do amarelo de alerta).
9. COBALTO x AZUL INFORMATIVO: cobalto escuro = ação (botão, link, seleção, foco). O azul claro (#8FB8FF) = estado informativo e "Em rota". Nunca troque os papéis.

## Variáveis de cor (DUAS coleções; a Semântica usa alias das Primitivas)
### Coleção "Primitivas"
- Neutros: tinta #1B1916 · papel #FFFFFF · canvas #F3F1ED · concreto-100 #E8E5DF · concreto-200 #D6D2CA · concreto-300 #B5B0A6 · grafite-600 #5B564E (texto secundário)
- Aço (frio, só base): aço #D3DAE3 · ardósia #66758B (séries de gráfico)
- Contraste: cobalto #2A4FE8 (texto SEMPRE branco sobre ele) · cobalto-claro #DBE3FF (seleção e marca-texto)
- Sinais: verde-suave #D6F5E1 · verde-sinal #62D68F · verde-forte #1B7F46 · amarelo-suave #FFF1BF · amarelo-sinal #FFD84A · amarelo-forte #8A6A00 · vermelho-suave #FFDAD6 · vermelho-sinal #FF7068 · vermelho-forte #C0262D
- Informação: azul-sinal #8FB8FF
### Coleção "Semântica" (os componentes usam SÓ estas)
- superficie/pagina=canvas · superficie/card=papel · superficie/menu=concreto-200 · superficie/neutra=concreto-100 · superficie/destaque-1=aço · superficie/destaque-2=cobalto-claro · superficie/selecionada=cobalto-claro
- borda/padrao=tinta · borda/suave=concreto-300 · texto/primario=tinta · texto/secundario=grafite-600 · texto/sobre-acao=papel
- acao/primaria=cobalto · foco/anel=azul-sinal · marca-texto=cobalto-claro
- categoria/1=concreto-100 · categoria/2=concreto-200 · categoria/3=aço · categoria/4=cobalto-claro (etiquetas sem significado de estado: perfil, tipo de carga, tipo de cálculo)
- serie/1=cobalto · serie/2=ardósia · serie/3=concreto-300 · serie/4=tinta (gráficos comuns)
- estado/sucesso/{fundo=verde-suave, chip=verde-sinal, forte=verde-forte} · estado/atencao/{fundo, chip, forte} · estado/critico/{fundo, chip, forte} · estado/info/chip=azul-sinal · estado/neutro/chip=concreto-100 · estado/marca/chip=aço
- CONTRASTE verificado: tinta sobre canvas 15,5:1, concreto-200 11,6:1, aço 12,5:1, cobalto-claro 13,7:1, verde-sinal 9,6:1, amarelo-sinal 12,7:1, vermelho-sinal 6,5:1; branco sobre cobalto 6,2:1; texto secundário sobre canvas 6,4:1 e sobre concreto-200 4,8:1. Nunca tinta sobre cobalto (2,8:1).

## Mapa de estados (mesmo estado = mesma cor e ícone em todo o sistema)
| Domínio | Estado → cor · ícone |
|---|---|
| Pedido | Aguardando consolidação → neutro · relógio / Consolidado → aço · pacote / Em rota → azul · caminhão / Entregue → verde · check / Avariado → vermelho · alerta / Devolvido → amarelo · seta de retorno / Cancelado → neutro com texto riscado · X |
| Viagem | Planejada → aço · calendário / Em rota → azul · caminhão / Concluída → verde · check / Cancelada → neutro · X |
| SLA | No prazo → verde · check / Em risco → amarelo · relógio / Violado → vermelho · alerta / Concluído → tinta com texto branco · check duplo |
| Documentos | Regular → verde · check / Pendente → amarelo · relógio / Vencido → vermelho · alerta |
| Aptidão | Apto → verde · check / Inapto → vermelho · proibido |
| Lançamento | Pendente → amarelo · relógio / Pago ou Recebido → verde · check / Atrasado → vermelho · alerta |
| Notificação | Info → azul · info / Alerta → amarelo · alerta / Crítico → vermelho · alerta |
| Capacidade (barra) | até 80% verde / 81 a 100% amarelo / acima de 100% vermelho (rótulo "78% · 10,9 t de 14 t") |
| Checklist fiscal | OK verde / Aviso amarelo / Bloqueante vermelho |
| Estoque de peça | Normal neutro / Abaixo do mínimo amarelo |

## Forma e profundidade
- Borda 2 px tinta em cards, botões, campos e chips. Raio 8 px (campos e botões 6 px; chips 4 px).
- Sombra DURA sem desfoque, em tinta: cards 4 px/4 px; botões 3 px/3 px. Hover: o botão sobe 1 px. Pressionado: a sombra some e o botão desloca 3 px.
- Divisores tracejados (2 px) entre o cabeçalho da página e o conteúdo.
- Foco de teclado: anel de 3 px em azul-sinal fora da borda.
- Botão primário: cobalto com texto branco. Secundário: papel com borda tinta. Perigo: vermelho-sinal com texto tinta (só ação destrutiva). Fantasma: sem fundo.

## Tipografia
- Space Grotesk: títulos (700) e corpo (400/500). Space Mono: rótulos, códigos e números de KPI.
- H1 32/40 700 CAIXA ALTA · H2 24/32 700 · H3 18/24 700 · Corpo 14/20 (16/24 no mobile) · Rótulo mono 12/16 caixa alta, espaçamento +4% · KPI mono 36/44 700 · Código mono 13/20.
- Subtítulo de página com marca-texto (cobalto-claro) atrás do texto.

## Grade e dimensões
- Base 8 px. Desktop 1440×900. Tablet 768×1024. Mobile 390×844.
- Desktop: barra lateral de 264 px em concreto-200, com o bloco do logo "TRANSLOG" em cobalto com texto branco; barra superior de 72 px em papel (busca, sino com contador, avatar); fundo da página canvas; margem de 32 px, largura útil até 1200 px, gutters de 24 px, padding de cards 24 px.
- Mobile do motorista: botões com no mínimo 56 px de altura, texto de 18 px ou mais, sem barra lateral.
- Ícones de contorno 2 px (estilo Lucide), 20 ou 24 px.

## Menu (desktop). O menu depende do perfil (ver docs/PERMISSOES.md)
- Visão geral: Dashboard · Operação: Pedidos, Armazém, Viagens, SLA e ocorrências · Frota: Veículos, Manutenção, Motoristas · Comercial: Clientes · Financeiro: Custos, Faturamento, Lançamentos, Fiscal · Relatórios · Administração: Usuários, Auditoria. Fora do menu: sino e menu do avatar (Minha conta, Sair).
- Perfis: Diretoria, Administração, Financeiro, Gestão, Operacional, Manutenção, Motorista.

## Gráficos
- Séries comuns: serie/1 a serie/4, com borda tinta e grade pontilhada. Gráficos de ESTADO usam EXATAMENTE as cores do mapa de estados. Variação positiva = chip verde com seta para cima; negativa = chip vermelho com seta para baixo.

## Dados de exemplo (usar sempre)
- Cliente: Indústria Nordeste Ltda (CNPJ 12.345.678/0001-95), contrato com SLA de 48 h, alerta em 20% e multa de 2%.
- Viagem VG-DEMO-1 (Em rota), saída do CD Recife, veículo placa DEM1A23 (Truck 14 t), motorista "Motorista Demo". Pedidos: PED-DEMO-1 (Em rota), PED-DEMO-2 (Aguardando consolidação).
- Frete exemplo: R$ 1.000,50; multa R$ 20,01; total R$ 980,49. Datas em dd/mm/aaaa, valores em R$ com vírgula decimal. Textos em português do Brasil, verbos de ação ("Montar viagem", "Marcar como entregue").

## Regras técnicas do arquivo Figma
- Auto Layout em tudo. Componentes com variantes e propriedades. Cores, espaçamentos e raios SEMPRE por variáveis da coleção Semântica (nenhum hex solto). Estilos de texto e de efeito nomeados.
- Camadas nomeadas em português no padrão "Tela / Seção / Elemento". Nenhuma imagem raster; ícones e gráficos como vetores. Se uma fonte não existir, usar Inter e avisar.

## Verificação econômica (vale para todas as etapas)
- A prova principal é a INSPEÇÃO por código/estrutura: nós sem variável, hex solto, frames sem Auto Layout, textos que excedem o contêiner, uso de cor de sinal fora do mapa de estados, chips sem ícone.
- Capturas de tela: no máximo 2 por etapa e só em frames de layout complexo ou quando a inspeção levantar suspeita. Para "lembrar" de telas já feitas, o agente pode consultar um frame específico, nunca varrer todos.

## PLANO B (se o Concreto ainda parecer quente demais): cinza-aço frio. Trocar só estas primitivas
- canvas #F2F4F6 · concreto-100 #E6E9ED · concreto-200 #D2D7DE · concreto-300 #AEB5BF · grafite-600 #566070 · tinta #14181D. O restante permanece igual.
