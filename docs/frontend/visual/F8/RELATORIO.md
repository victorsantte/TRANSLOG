# Relatório visual F8

Captura em 1280×800, aberta em http://localhost:5173. Os PNG ficam em `frontend/.visual/F8/`.

## novo pedido

Arquivo: `novo.png`. Erro de janela na tela: 1.
Frame Pedido — Novo (70:2188), comparado nesta captura. O fim foi preenchido antes do início e o campo mostrou "A data final é anterior à inicial." Nenhum pedido foi gravado.

## posições

Arquivo: `posicoes.png`. Células Livre: 1. Célula com lote: 1.
Frame Armazém — Posições (70:3307). O GET de posições e o de lotes foram respondidos por page.route. P-01 está livre e P-02 mostra LT-CAPTURA. O cadastro real não tem posições. Bloqueada não entrou: PosicaoView não tem esse estado.

## avarias

Arquivo: `avarias.png`. Botão Registrar avaria: 1.
Frame Armazém — Avarias (70:3873). A lista é a da API, por pedido da página.
