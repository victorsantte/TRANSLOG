# Tokens

Valores lidos do arquivo Figma `xtsdFi9X7hE5jM62bzRoMz`, coleções Primitivas e Semântica. A Semântica só aponta para a Primitiva.

## Primitivas

| Token | Valor |
|---|---|
| neutro/tinta | #1B1916 |
| neutro/papel | #FFFFFF |
| neutro/canvas | #F3F1ED |
| neutro/concreto-100 | #E8E5DF |
| neutro/concreto-200 | #D6D2CA |
| neutro/concreto-300 | #B5B0A6 |
| neutro/grafite-600 | #5B564E |
| aco/aco | #D3DAE3 |
| aco/ardosia | #66758B |
| contraste/cobalto | #2A4FE8 |
| contraste/cobalto-claro | #DBE3FF |
| info/azul-sinal | #8FB8FF |
| sinal/verde-suave | #D6F5E1 |
| sinal/verde-sinal | #62D68F |
| sinal/verde-forte | #1B7F46 |
| sinal/amarelo-suave | #FFF1BF |
| sinal/amarelo-sinal | #FFD84A |
| sinal/amarelo-forte | #8A6A00 |
| sinal/vermelho-suave | #FFDAD6 |
| sinal/vermelho-sinal | #FF7068 |
| sinal/vermelho-forte | #C0262D |

## Semântica

| Token | Resolvido |
|---|---|
| superficie/pagina | canvas #F3F1ED |
| superficie/card | papel #FFFFFF |
| superficie/menu | concreto-200 #D6D2CA |
| superficie/neutra | concreto-100 #E8E5DF |
| superficie/bloqueada | concreto-300 #B5B0A6 |
| superficie/destaque-1 | aço #D3DAE3 |
| superficie/destaque-2 | cobalto-claro #DBE3FF |
| superficie/selecionada | cobalto-claro #DBE3FF |
| borda/padrao | tinta #1B1916 |
| borda/suave | concreto-300 #B5B0A6 |
| texto/primario | tinta #1B1916 |
| texto/secundario | grafite-600 #5B564E |
| texto/sobre-acao | papel #FFFFFF |
| texto/sobre-sinal | tinta #1B1916 |
| acao/primaria | cobalto #2A4FE8 |
| foco/anel | azul-sinal #8FB8FF |
| marca-texto | cobalto-claro #DBE3FF |
| categoria/1 | concreto-100 |
| categoria/2 | concreto-200 |
| categoria/3 | aço |
| categoria/4 | cobalto-claro |
| serie/1 | cobalto |
| serie/2 | ardósia |
| serie/3 | concreto-300 |
| serie/4 | tinta |
| estado/sucesso/fundo | verde-suave |
| estado/sucesso/chip | verde-sinal |
| estado/sucesso/forte | verde-forte |
| estado/atencao/fundo | amarelo-suave |
| estado/atencao/chip | amarelo-sinal |
| estado/atencao/forte | amarelo-forte |
| estado/critico/fundo | vermelho-suave |
| estado/critico/chip | vermelho-sinal |
| estado/critico/forte | vermelho-forte |
| estado/info/chip | azul-sinal |
| estado/neutro/chip | concreto-100 |
| estado/marca/chip | aço |
| icone/traco | tinta |

Verde, amarelo e vermelho só em estado e alerta. Cobalto só em ação, link, foco e seleção. Branco só sobre cobalto ou tinta. Texto e ícone sobre verde-sinal, amarelo-sinal e vermelho-sinal usam texto/sobre-sinal. A cor forte fica só sobre papel, canvas ou fundo suave.

## Espaçamento

Base 8. Tokens: 8, 16, 24, 32, 48. Não há token de 12.

## Raio

| Token | Valor | Uso |
|---|---|---|
| raio/4 | 4 | chip |
| raio/6 | 6 | campo e botão |
| raio/8 | 8 | card |

Borda padrão de 2 px em tinta.

## Estilos de texto

Space Grotesk nos títulos, no corpo e no botão. Space Mono no rótulo, no código e no KPI.

| Estilo | Tamanho |
|---|---|
| H1 | 32 |
| H2 | 24 |
| H3 | 18 |
| Corpo | 14 |
| Corpo mobile | 16 |
| Rótulo mono | 12 |
| Código mono | 13 |
| KPI mono | 36 |
| Botão | 14 |
| Motorista / Corpo 18/24 | 18 |
| Motorista / Botão 18/24 700 | 18 |
| Motorista / Chip 18/24 | 18 |

No motorista o texto de interface fica em 18 px ou mais, por cima desses estilos. O eixo semanal que estava em 10 px passou ao Rótulo, 12 px. O marcador “+8%” também.

## Sombras

| Estilo | Valor |
|---|---|
| Sombra dura card 4/4 | 4 px / 4 px, tinta, sem desfoque |
| Sombra dura botão 3/3 | 3 px / 3 px, tinta, sem desfoque |
| Anel de foco 3px | 3 px em azul-sinal |

## Mapa de estados

O chip de estado tem os domínios abaixo. Ícone e texto acompanham a cor. Cadastro foi acrescentado na D9 para Ativo e Inativo não usarem o chip de Viagem.

| Domínio | Estados |
|---|---|
| Cadastro | Ativo verde · check / Inativo neutro · X / Encerrado neutro · X |
| Pedido | Aguardando consolidação neutro · relógio / Consolidado aço · pacote / Em rota azul · caminhão / Entregue verde · check / Avariado vermelho · alerta / Devolvido amarelo · retorno / Cancelado neutro · X |
| Viagem | Planejada aço · calendário / Em rota azul · caminhão / Concluída verde · check / Cancelada neutro · X |
| SLA | No prazo verde · check / Em risco amarelo · relógio / Violado vermelho · alerta / Concluído tinta · check duplo |
| Documentos | Regular verde · check / Pendente amarelo · relógio / Vencido vermelho · alerta |
| Aptidão | Apto verde · check / Inapto vermelho · proibido |
| Lançamento | Pendente amarelo · relógio / Pago ou Recebido verde · check / Atrasado vermelho · alerta |
| Notificação | Info azul · info / Alerta amarelo · alerta / Crítico vermelho · alerta |
| Checklist fiscal | OK verde / Aviso amarelo / Bloqueante vermelho |
| Estoque de peça | Normal neutro / Abaixo do mínimo amarelo |
| Veículo | Disponível / Em viagem / Em manutenção / Bloqueado / Inativo |
| Ordem de serviço | Aberta / Em andamento / Concluída / Cancelada |
| Avaria | Pendente amarelo · relógio / Justificada azul · info / Encerrada verde · check |
| Faturamento | Pendente / Cancelado |
| Documento fiscal | conforme o enum AUTORIZADO, ENCERRADO, CANCELADO |
| CIOT | Ativo amarelo · relógio / Encerrado verde · check |

Capacidade: até 80% verde, de 81% a 100% amarelo, acima de 100% vermelho com o preenchimento travado em 100% e um marcador de excesso. O percentual é o da variante, não um valor único para todas. A barra de SLA usa a cor do estado de SLA, não essa escala. “62,5% do prazo” e “13,2% do prazo” acompanham o preenchimento dessas barras.

Não há domínio Entrega. Na tela do motorista o pedido continua no chip Pedido / Em rota. O booleano `pendente` aparece como a frase “Ainda não entregue”, não como chip de Documentos nem de Lançamento.

## Componentes e variantes

| Componente | Variantes |
|---|---|
| Chip de estado | os domínios da tabela acima |
| Faixa de alerta | Info, Atenção, Crítico |
| Botão | Primário, Secundário, Perigo; tamanhos M e G; Padrão, Hover, Pressionado, Desabilitado |
| Botão ícone | os mesmos eixos do Botão |
| Campo de texto | Padrão, Foco, Erro, Desabilitado. O controle interno mede 44 px |
| Modal | Formulário, Confirmação, Bloqueio |
| Barra de capacidade | Estado Verde, Amarelo ou Vermelho, com preenchimento em percentual do trilho interno de 312 px. 64.0 é 64% exato e vale para o peso de Dentro do limite e de Incompatibilidade (9,0 t). Amarelo 92 é 92%. Vermelho 108 trava o preenchimento em 100% e mostra “+8%”. O volume das quatro variantes fica em 64%, exemplo de 28 m³ |
| Tabela / Chip de status | atalho visual Em rota, Entregue, Aguardando, Avariado. São 10 usos, à parte do Chip de estado |
| Tabela / Botão de página | Número, Anterior, Próxima |
| Tabela / Botão de ação | Ver, Editar, Excluir |

## Exceções finais

- Gráficos vetoriais sem Auto Layout, cada um dentro de um card com Auto Layout.
- Rótulo mono 12 px e Código mono 13 px, estilos do briefing.
- SLA com 3 vermelhos: card Violado, chip Violado do pedido e a barra “Restam 0 h”.
- Controle interno do campo em 44 px, com área tocável de 76 px nas telas do motorista.

## Contraste medido

Pares abaixo de 4,5:1: tinta sobre cobalto 2,8:1 (não usar; o texto da ação é branco, 6,2:1); verde-forte sobre verde-sinal 2,8:1; amarelo-forte sobre amarelo-sinal 3,7:1; vermelho-forte sobre vermelho-sinal 2,2:1; ardósia sobre canvas 4,2:1; branco sobre verde-sinal 1,8:1; branco sobre amarelo-sinal 1,4:1; branco sobre vermelho-sinal 2,7:1. Verde-forte sobre verde-suave saiu da lista: o ícone foi para tinta. O “+8%” deixou o branco e foi para texto/sobre-sinal. Tinta sobre a cor de sinal passa (verde 9,6:1, amarelo 12,7:1, vermelho 6,5:1). Amarelo-forte sobre amarelo-suave fica no limite, 4,5:1. Tinta sobre canvas 15,6:1 e sobre papel 17,5:1. Grafite sobre canvas 6,5:1 e sobre concreto-200 4,8:1.
