# Relatório visual F10

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em `frontend/.visual/F10/`.

A página 06 não tem frame Viagem — Nova nem variante Cancelada. A montagem é o frame Montar viagem. O detalhe em rota é o VG-DEMO-1, só leitura. A viagem de teste foi cancelada e não é a VG-DEMO-1.

## lista

Arquivo: `lista.png`. Link Montar viagem: 1.
Frame Viagens (76:1808).

## montar

Arquivo: `montar.png`. Título Montar viagem.
Frame Montar viagem (76:2893). Na captura desta etapa, os frames Perto do limite, Excedido e Incompatibilidade ainda não tinham tela própria e o POST mostrava o texto da API.

Nota (posterior): a afirmação acima deixou de valer no commit `4cd2ec1` (F11), que implementou os três estados na mesma tela `/viagens/montar` — rótulo do estado, faixa crítica em Excedido e bloqueio do botão Criar viagem em Excedido e Incompatibilidade. Ver `docs/frontend/FIGMA_INDEX.md` (76:3165, 76:3322, 76:3501) e `frontend/src/paginas/Viagem.tsx`.

Nota (posterior): `4cd2ec1` **não** acrescentou faixa em Perto do limite — essa rama ficou só com o rótulo `<p>Perto do limite</p>`, sem `FaixaAlerta`. A faixa de Perto do limite passou a existir no commit seguinte desta série, já nascendo como `nivel="Atenção"` (amarelo, fiel ao frame 76:3165), com o botão Criar viagem habilitado. O teste `montarViagem.test.tsx` agora fixa essa faixa.

## planejada

Arquivo: `planejada.png`. Aviso de coordenadas: 1. Botão Finalizar: 1.
Frame Viagem — Detalhe — Planejada (76:4303). O percurso lista as paradas. Não há latitude nem longitude para desenhar o mapa.

## em rota

Arquivo: `em-rota.png`. Título VG-DEMO-1.
Frame Viagem — Detalhe (76:3969). Nenhuma ação foi disparada nessa viagem.

## cancelada

Arquivo: `cancelada.png`. A viagem de teste ficou Cancelada. Não há frame com esse nome.

## custos

Arquivo: `custos.png`. Botão Registrar custo: 1.
Frame Custos da viagem (82:3722), na rota da viagem. Registrar, diesel e realizado estão na mesma tela.
