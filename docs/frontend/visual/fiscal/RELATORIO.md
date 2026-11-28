# Relatório visual — bloco fiscal

Captura em 1440×900, aberta em http://localhost:5173. Os PNG ficam em `frontend/.visual/fiscal/`. O git ignora essa pasta. Perfil Financeiro, salvo a Diretoria onde o nome do arquivo diz.

Nenhum frame cobre o estado inicial, o Concluído nem a viagem cancelada. Esses três aparecem aqui porque a API os devolve.

## Espelho fiscal

### inicial

Arquivo: `inicial.png`. Botão Gerar espelho fiscal: 1, habilitado.
Viagem PLANEJADA sem versão. A frase é "Nenhum espelho fiscal disponível para esta viagem".

### bloqueado

Arquivo: `bloqueado.png`. Botão Gerar espelho fiscal: 1, habilitado.
Frame Espelho fiscal — Bloqueado (82:5270). Viagem `VG-20261128-D596B8`, 422 real. CIOT e vale-pedágio em alerta, veículo e motorista conferidos, e a carga com "valor da mercadoria não informado". O aviso de frete não entra nesse 422.

### bloqueado, frase não mapeada

Arquivo: `bloqueado-frase.png`. Ícone de alerta na frase solta: 1. Ícone de pacote na carga: 1.
A frase "Observação fiscal ainda sem categoria" não sai do backend. O POST foi respondido na captura com essa frase a mais, para ver o fallback da linha Carga e partes. A carga reconhecida ficou no pacote. A frase solta ficou no alerta.

### gerado

Arquivo: `gerado.png`. Baixar PDF: 1. Gerar nova versão: 1.
Frame Espelho fiscal — Gerado (82:5568). Viagem `VG-20261128-127D72`, versão 1, status GERADO. O PDF baixado tem 462 bytes e começa com `%PDF-`. O frete do pedido veio calculado (R$ 10,00), então o aviso "Falta conferir o valor do frete" não aparece.

### nova versão

Arquivo: `nova-versao.png`. A tela passou a mostrar a versão 2.
A lista da API ficou `2:GERADO, 1:SUBSTITUIDO`. O histórico não é desenhado.

### falha ao regenerar

Arquivo: `falha-422.png`. Alerta sobre a versão 1: 1. Baixar PDF continua visível.
Viagem `VG-20261128-BCFB7C`. Com MDF-e e CT-e já registrados, o segundo POST respondeu 422: "O espelho versão 1 está CONCLUIDO (retorno fiscal completo) e não pode ser substituído". A tela não foi para Bloqueado. A lista não ganhou SUBSTITUIDO.

### concluído

Arquivo: `concluido.png`. Baixar PDF: 1, habilitado. Gerar nova versão: 1, desabilitado.
Mesma viagem, depois de recarregar. O motivo é "Documento concluído, não pode ser substituído". Não há frame para esse status.

### cancelado

Arquivo: `cancelado.png`. Badge Cancelado: 1. Baixar PDF: 1, habilitado. Gerar nova versão: 1, desabilitado.
Viagem `VG-20261128-6422AE`, versão 1 CANCELADO. O motivo é "Viagem cancelada — espelho fiscal não pode ser gerado". O PDF dessa versão também começa com `%PDF-`.

### neutro

Arquivo: `neutro.png`. Botão Gerar espelho fiscal: 1, desabilitado.
Viagem `VG-20261128-F71FD9`, cancelada sem nenhuma versão. A frase neutra aparece e o badge Cancelado não.

## Documentos fiscais

Arquivo: `documentos.png`. Coluna Fatura: 0. Anexar PDF: 1, desabilitado. Estouro horizontal em 1440 px: não.
Frame Documentos fiscais (82:5853). Colunas: Tipo, Número, Série, Chave de acesso, Status, Vínculo, Emissão, Valor. A nota é "Anexo de PDF ainda não disponível".

Arquivo: `chave-invalida.png`. Alerta: 1.
Frame Documentos fiscais — Chave inválida (82:6155). O texto é o da API: "A chave de acesso não é de CT-e (modelo 57)".

Arquivo: `chave-duplicada.png`. Alerta: 1.
Frame Documentos fiscais — Chave já registrada (82:6361). O texto é "Chave de acesso já cadastrada". A chave válida anterior ficou na tabela.

Arquivo: `cancelar-documento.png`. Confirmação aberta: 1.
Frame Documentos fiscais — Cancelar (85:4943). O POST de cancelar não envia corpo. A linha ficou CANCELADO.

## CIOT e vale-pedágio

Arquivo: `atalho-financeiro.png`. Atalho no detalhe: 1.
O Financeiro vê "Abrir CIOT e vale-pedágio" no detalhe da viagem.

Arquivo: `ciot-registrar.png` e `vale-registrar.png`. Modais de registro: 2.
Frames CIOT — Registrar (85:5030) e Vale-pedágio — Registrar (85:5102). Número e valor. O registro de `CIOT-TELA2261` e `VALE-TELA2262` concluiu.

Arquivo: `ciot.png`. Os dois números na tela: 2.
Frame CIOT e vale-pedágio (82:6567).

Arquivo: `atalho-diretoria.png`. Atalho de CIOT: 0. Atalho do espelho: 1.
Frame do detalhe da Diretoria (80:4627). "Abrir espelho fiscal" permanece.

Arquivo: `ciot-diretoria.png`. Registrar CIOT: desabilitado. Registrar vale-pedágio: desabilitado. "Somente consulta": 2.
A Diretoria abriu `/fiscal/ciot/:viagemId` pela URL e viu o CIOT e o vale já registrados.
