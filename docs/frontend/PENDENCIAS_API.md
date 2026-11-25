# Pendências de API

O backend não será alterado. A tela degrada quando o campo ou a coleção não existem. A API de dev foi comparada em `GET /v3/api-docs` (142 operações iguais em rota e método; `required` e `enum` iguais). Diferença: o YAML usa `EnderecoEntregaView` em `EntregaDaViagem.endereco`; o ao vivo usa `EnderecoView` (soma `id`, `latitude`, `longitude`, `codigoIbge`).

| Rota do mapa | O que a tela precisa | O que existe | Basta? |
|---|---|---|---|
| `/inicio` | Três listas e contadores | `GET /viagens`, `GET /pedidos` e `GET /notificacoes`. `page.totalElements` reflete o filtro `status` em viagens e pedidos | Sim para a composição. Contador só com esse total, nunca com `content.length`. |
| `/sla` | SLA das linhas da página de pedidos | `GET /pedidos` (página de 20) e `GET /pedidos/{pedidoId}/sla` | Sim para a página, com no máximo 5 chamadas em paralelo e cache. Cards dizem "nesta página". Listagem de SLA sem `pedidoId` é melhoria opcional, não bloqueio. |
| `/relatorios` | Gerar e histórico | `POST /relatorios` e `GET /relatorios/{id}/arquivo`. `GET /relatorios` responde 405 | Não para histórico. O frame 82:6850 desenha três anteriores com Baixar; a tela fica com o da sessão e uma nota. |
| `/usuarios` | Inativar e, se a tela oferecer, reativar | `POST /api/v1/usuarios/{id}/inativar`. Reativar existe para veículo e motorista, não para usuário | Não para reativar. |
| `/financeiro/custos`, `/fiscal/espelho`, `/fiscal/documentos`, `/fiscal/ciot` | Custos e fiscal | Endpoints por `viagemId` (custos, espelho, documentos, CIOT, vale-pedágio) | Só depois de escolher a viagem em `GET /api/v1/viagens`. Não há fila global. |
| `/motorista/viagem`, `/motorista/entrega/:id` | Entrega do motorista | `GET /api/v1/motorista/minha-viagem` resolve pelo token. `motorista@translog.local` → 200, `VG-DEMO-1`, `EM_ROTA`. `motorista2@translog.local` → 404 | Sim para a viagem, sem `motoristaId`. `GET /api/v1/motoristas/meu` também responde 200 e traz `id` (public_id) e `idUsuario`. Endereço, destinatário e janela continuam opcionais. Telefone não é enviado. |
| `/sem-permissao`, `/menu` | Estado de navegação | Nenhum | Sim. Não pedem API. |
| `/viagens` | Colunas Cliente, origem → destino e SLA do frame de consulta | `ViagemResumo` traz código, status, veículo, motorista, quantidade de pedidos, capacidade, distância e datas. O nó do SLA no frame já se chama agregado ausente em `ViagemResumo` | Não para essas três colunas. A lista mostra o que o resumo traz e não inventa o resto. |
| `/recuperar-senha` | O código para completar a troca | `POST /api/v1/auth/senha/solicitar-redefinicao` responde 202 e o código só sai no log do servidor. `POST /api/v1/auth/senha/redefinir` com código inválido responde 422, "Código inválido ou expirado" | Não para a troca completa no e2e. A tela pede o e-mail, abre a nova senha e mostra o 422. O código não volta na resposta. |
| `/dashboard` | Blocos além de período, KPIs e viagens por status | `GET /dashboard` traz `inicio`, `fim`, `indicadores` (`ociosidade_frota`, `otif` e, só com `RELATORIO_FINANCEIRO`, `rentabilidade_por_rota`) e `viagensPorStatus` | Não para o resto do frame. O que não vem fica oculto ou como KPI indisponível. Gestão não recebe a rentabilidade. |
| `/notificacoes` | Uma linha para marcar como lida na demonstração | O GET da demo vem com `content` vazio e `naoLidas` 0 | Não há linha ao vivo. O e2e da marcação simula uma notificação; a tela vazia é a prova do dado real. |

As outras rotas do `FIGMA_INDEX.md` têm o método correspondente entre os 142 endpoints da matriz, todos presentes no YAML e no `/v3/api-docs`.

TTL do JWT no perfil `dev`: RESOLVIDA pela opção (i). `backend/src/main/resources/application-dev.yml` define `translog.seguranca.jwt-expiracao-minutos: 480`. O `application.yml` geral permanece em 60. Depois de subir de novo com o perfil `dev`, o login de `motorista@translog.local` devolveu `expiresIn` 28800. O payload do JWT, sem gravar o token, tem `exp` 480 minutos depois de `iat`.

Refresh token: melhoria futura, depois do MVP, não bloqueador. `POST /api/v1/auth/refresh` continua 404.
