# Relatório visual — navegação do motorista

Captura em 390×844, aberta em http://localhost:5173. Os PNG ficam em `frontend/.visual/motorista/`. O git ignora essa pasta.

Em todas as telas do fluxo o par fica no canto direito do cabeçalho: sino 56×56 em x=254 e avatar 56×56 em x=318, com 8 px entre eles. A busca some. O menu do avatar tem Meus dados e Sair.

## Minha viagem

Arquivo: `minha-viagem.png`. Título numa linha, 24 px de altura.
Frame Minha viagem (91:1837).

## Entrega — Detalhe

Arquivo: `detalhe.png`. Título "Entrega" numa linha.
Frame Entrega — Detalhe (91:1928).

## Entrega — Confirmar

Arquivo: `confirmar.png`. Título "Confirmar entrega" em duas linhas, 48 px de altura, 220 px de largura.
Frame Entrega — Confirmar (91:1996).

## Registrar problema

Arquivo: `problema.png`. O formulário abre em Minha viagem. Com o formulário aberto, o título é "Registrar problema".
Frame Registrar problema (92:1896).

## Sem conexão

Arquivo: `sem-conexao.png`. Título numa linha. O sino permanece.
Frame Sem conexão (92:1935).

## Erro ao enviar

Arquivo: `erro-enviar.png`. O mesmo título "Confirmar entrega" em duas linhas na captura antiga. No código atual, a falha de registro mostra só a faixa e "Tentar de novo".
Frame Erro ao enviar (92:1966).

## Entrega concluída e última entrega

Arquivo: `concluida.png`. Título "Entrega concluída" em duas linhas. A viagem de demonstração tem uma entrega, então o texto é "Esta era a última entrega."
Frames Entrega concluída (92:1997) e Entrega concluída — Última entrega (98:2139). O título é o mesmo.

## Caminho em 3 toques

Não é uma página. O quadro 92:2015 junta Minha viagem, Detalhe e Confirmar, fotografados à parte.

## Sem viagem

Arquivo: `sem-viagem.png`. Estado vazio. O par permanece no cabeçalho.
Frame Minha viagem — Sem viagem (98:2152).

## Erro ao enviar — Foto

Arquivo: `erro-foto.png`. O título "Confirmar entrega" em duas linhas.
Frame Erro ao enviar — Foto (98:2174).

## Registrar problema — Foto pendente

Arquivo: `foto-pendente.png`. A faixa fica na lista de Minha viagem. Com o formulário aberto, o título é "Registrar problema".
Frame Registrar problema — Foto pendente (98:2218).

## Status final

O sino e o avatar de todas as telas estão em `566eb0c`, registrados na entrada "Página 08, fluxo do motorista" de `DIVERGENCIAS_FIGMA.md`. Nenhuma das 12 bate com o frame sem essa entrada.

| Tela | Frame | Status | Commit |
| --- | --- | --- | --- |
| Minha viagem | 91:1837 | diverge documentado | `566eb0c` sino e avatar; `f9b49b3` placa fora do contrato e três ações no lugar de "Abrir próxima entrega" |
| Entrega — Detalhe | 91:1928 | diverge documentado | `bc794de` Pendente/Concluída; `f016510` CEP e janela; `c100f85` Registrar problema; `ec005d5` toque dos links |
| Entrega — Confirmar | 91:1996 | diverge documentado | `6bcc3ed` destinatário e endereço; `2ecb414` nome e foto só nesta etapa; `c795069` documento exigido pelo comprovante |
| Registrar problema | 92:1896 | diverge documentado | `15d881d` título; `598da81` Avaria, Atraso e Devolução; nome e documento da foto já estavam na entrada 92:1896 |
| Sem conexão | 92:1935 | diverge documentado | `c795069` texto |
| Erro ao enviar | 92:1966 | diverge documentado | `15d881d` formulário some; `c795069` texto |
| Entrega concluída | 92:1997 | diverge documentado | `2ecb414` número do pedido na mensagem; `ec005d5` toque de Próxima entrega |
| Caminho em 3 toques | 92:2015 | diverge documentado | Não é rota. Vale o status de Minha viagem, Detalhe e Confirmar |
| Entrega concluída — Última entrega | 98:2139 | diverge documentado | `2ecb414` texto aceito; `ec005d5` toque de Voltar |
| Minha viagem — Sem viagem | 98:2152 | diverge documentado | `2ecb414` texto aceito; `566eb0c` sino e avatar |
| Erro ao enviar — Foto | 98:2174 | diverge documentado | `c795069` texto |
| Registrar problema — Foto pendente | 98:2218 | diverge documentado | `c795069` texto |
