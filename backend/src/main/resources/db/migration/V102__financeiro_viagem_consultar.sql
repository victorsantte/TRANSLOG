-- O Financeiro passa a consultar viagens (somente leitura): custos, espelho fiscal, documentos fiscais, CIOT e
-- vale-pedágio são por viagem, e sem VIAGEM_CONSULTAR ele não tinha como listá-las (GET /viagens e /viagens/{id}).
-- Não concede VIAGEM_GERENCIAR nem permissão de pedido ou armazém.
-- A Diretoria já tem VIAGEM_CONSULTAR própria (V7) e herda o Financeiro em código; não recebe linha nova.
-- Número 102: bancos de desenvolvimento já aplicaram a V100 e a V101 (db/dev) e o Flyway, sem outOfOrder,
-- recusa uma versão pendente menor que a última aplicada.
-- Idempotente: a chave primária (id_perfil, id_permissao) ignora a linha se ela já existir.

INSERT INTO perfil_permissao (id_perfil, id_permissao)
SELECT p.id_perfil, m.id_permissao
FROM perfil p
JOIN permissao m ON m.codigo = 'VIAGEM_CONSULTAR'
WHERE p.nome = 'Financeiro'
ON CONFLICT (id_perfil, id_permissao) DO NOTHING;
