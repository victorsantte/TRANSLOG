-- Dados de demonstração (somente o perfil dev). Senhas: admin Admin@12345; demais Demo@12345.
-- Um usuário por perfil, mais um segundo motorista. Cliente com contrato e frete FIXO.
-- Dois veículos, dois motoristas, dois pedidos e uma viagem EM_ROTA.

INSERT INTO setor (nome, descricao)
VALUES ('Administração', 'Administração do sistema');

INSERT INTO usuario (nome, email, telefone, senha_hash, id_perfil, id_setor)
SELECT u.nome, u.email, '11999990000', u.senha, p.id_perfil, s.id_setor
FROM setor s
JOIN (VALUES
    ('Administrador', 'admin@translog.local', 'Administração',
        '$2a$10$98Me3iReqlf6rAVcWOSJMe99D5qapqcxrrrBDJSr0hVOgt.GBBK4G'),
    ('Diretoria Demo', 'diretoria@translog.local', 'Diretoria',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6'),
    ('Financeiro Demo', 'financeiro@translog.local', 'Financeiro',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6'),
    ('Gestão Demo', 'gestao@translog.local', 'Gestão',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6'),
    ('Operacional Demo', 'operacional@translog.local', 'Operacional',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6'),
    ('Manutenção Demo', 'manutencao@translog.local', 'Manutenção',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6'),
    ('Motorista Demo', 'motorista@translog.local', 'Motorista',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6'),
    ('Motorista Dois', 'motorista2@translog.local', 'Motorista',
        '$2a$10$/Qv8BdXSf.Cf5ciT141fGeRn3j.LHGwEialRSZMSd.oz.g9Bb6fn6')
) AS u(nome, email, perfil, senha) ON TRUE
JOIN perfil p ON p.nome = u.perfil;

INSERT INTO endereco (logradouro, numero, complemento, bairro, cidade, uf, cep, latitude, longitude, codigo_ibge)
SELECT e.logradouro, '100', '-', 'Centro', 'São Paulo', 'SP', '01001000', e.latitude, e.longitude, '3550308'
FROM (VALUES
    ('Rua do CD Demo', -23.550000, -46.630000),
    ('Rua Destino Demo', -23.600000, -46.700000)
) AS e(logradouro, latitude, longitude);

INSERT INTO transportadora (razao_social, cnpj_raiz) VALUES ('TransLog Demo', '12345678');

INSERT INTO estabelecimento (id_transportadora, tipo, nome, cnpj, id_endereco)
SELECT t.id_transportadora, 'MATRIZ', 'Matriz Demo', '12345678000199', e.id_endereco
FROM transportadora t, endereco e
WHERE t.cnpj_raiz = '12345678' AND e.logradouro = 'Rua do CD Demo';

INSERT INTO centro_distribuicao (nome, id_endereco, id_estabelecimento)
SELECT 'CD Demo', e.id_endereco, es.id_estabelecimento
FROM endereco e, estabelecimento es
WHERE e.logradouro = 'Rua do CD Demo' AND es.cnpj = '12345678000199';

INSERT INTO cliente_embarcador (razao_social, nome_fantasia, cnpj, email, telefone)
VALUES ('Embarcadora Demo Ltda', 'Embarcadora Demo', '11222333000181', 'contato@embarcadora-demo.test', '1133334444');

INSERT INTO contato_cliente (nome, cargo, email, telefone, principal, id_cliente)
SELECT 'Ana Demo', 'Logística', 'ana@embarcadora-demo.test', '11988887777', TRUE, c.id_cliente
FROM cliente_embarcador c WHERE c.cnpj = '11222333000181';

INSERT INTO contrato_cliente (numero_contrato, data_inicio, prazo_sla_horas, percentual_alerta_sla,
                              percentual_multa_atraso, status, id_cliente)
SELECT 'CT-DEMO-1', DATE '2026-01-01', 48, 20.00, 2.00, 'ATIVO', c.id_cliente
FROM cliente_embarcador c WHERE c.cnpj = '11222333000181';

INSERT INTO tabela_frete (nome, vigencia_inicio, ativa, id_contrato)
SELECT 'Tabela Demo', DATE '2026-01-01', TRUE, ct.id_contrato
FROM contrato_cliente ct WHERE ct.numero_contrato = 'CT-DEMO-1';

INSERT INTO regra_precificacao (tipo_calculo, uf_origem, uf_destino, peso_min_kg, peso_max_kg, valor_base,
                                valor_por_km, valor_por_kg, percentual_ad_valorem, id_tabela_frete)
SELECT 'FIXO', 'SP', 'SP', 0.00, 30000.00, 1000.00, 2.00, 0.1000, 0.50, t.id_tabela_frete
FROM tabela_frete t WHERE t.nome = 'Tabela Demo';

INSERT INTO veiculo (placa, renavam, chassi, marca, modelo, ano_fabricacao, tipo, origem_frota,
                     capacidade_max_kg, capacidade_max_m3, km_atual, status, tara_kg, uf_licenciamento)
VALUES
    ('DEM1A23', '12345678901', '9BWZZZ377VT000001', 'Volvo', 'FH', 2022, 'CAVALO_TRATOR', 'PROPRIA',
     1000.00, 10.000, 12000, 'EM_VIAGEM', 900, 'SP'),
    ('DEM2B34', '12345678902', '9BWZZZ377VT000002', 'Volkswagen', 'Delivery', 2021, 'TRUCK', 'PROPRIA',
     800.00, 8.000, 8000, 'DISPONIVEL', 700, 'SP');

INSERT INTO documento_veiculo (tipo, exercicio, data_vencimento, situacao, id_veiculo)
SELECT d.tipo, 2026, DATE '2027-12-31', 'REGULAR', v.id_veiculo
FROM veiculo v
JOIN (VALUES ('IPVA'), ('LICENCIAMENTO')) AS d(tipo) ON TRUE
WHERE v.placa IN ('DEM1A23', 'DEM2B34');

INSERT INTO motorista (nome, cpf, telefone, email, tipo_vinculo, status, id_usuario, id_regra_jornada)
SELECT m.nome, m.cpf, '11977776666', m.email, 'PROPRIO', 'APTO', u.id_usuario, r.id_regra_jornada
FROM regra_jornada r
JOIN (VALUES
    ('Motorista Demo', '39053344705', 'motorista@translog.local'),
    ('Motorista Dois', '15350946056', 'motorista2@translog.local')
) AS m(nome, cpf, email) ON r.nome = 'Padrão motorista rodoviário'
JOIN usuario u ON u.email = m.email;

INSERT INTO documento_motorista (tipo, numero, categoria, data_emissao, data_validade, situacao, id_motorista)
SELECT 'CNH', 'CNH' || m.cpf, 'E', DATE '2024-01-01', DATE '2029-01-01', 'VALIDO', m.id_motorista
FROM motorista m WHERE m.cpf IN ('39053344705', '15350946056');

INSERT INTO documento_motorista (tipo, numero, data_validade, situacao, id_motorista)
SELECT 'EXAME_TOXICOLOGICO', 'TOX' || m.cpf, DATE '2027-06-01', 'VALIDO', m.id_motorista
FROM motorista m WHERE m.cpf IN ('39053344705', '15350946056');

INSERT INTO parte (tipo_pessoa, documento, nome, id_endereco)
SELECT 'J', p.documento, p.nome, e.id_endereco
FROM endereco e
JOIN (VALUES
    ('33444555000181', 'Remetente Demo'),
    ('44555666000181', 'Destinatário Demo')
) AS p(documento, nome) ON e.logradouro = 'Rua do CD Demo';

INSERT INTO pedido_transporte (numero_pedido, tipo_carga, peso_total_kg, volume_total_m3, janela_entrega_inicio,
                               janela_entrega_fim, status, id_cliente, id_cd, id_endereco_origem, id_endereco_destino,
                               id_usuario_cadastro, id_remetente, id_destinatario)
SELECT p.numero, 'SECA', p.peso, p.volume, TIMESTAMPTZ '2026-11-20 12:00:00+00',
       TIMESTAMPTZ '2026-11-22 12:00:00+00', p.status, c.id_cliente, cd.id_cd, origem.id_endereco, destino.id_endereco,
       u.id_usuario, remetente.id_parte, destinatario.id_parte
FROM cliente_embarcador c
JOIN centro_distribuicao cd ON cd.nome = 'CD Demo'
JOIN endereco origem ON origem.logradouro = 'Rua do CD Demo'
JOIN endereco destino ON destino.logradouro = 'Rua Destino Demo'
JOIN usuario u ON u.email = 'operacional@translog.local'
JOIN parte remetente ON remetente.documento = '33444555000181'
JOIN parte destinatario ON destinatario.documento = '44555666000181'
JOIN (VALUES
    ('PED-DEMO-1', 200.00, 2.000, 'EM_ROTA'),
    ('PED-DEMO-2', 150.00, 1.000, 'AGUARDANDO_CONSOLIDACAO')
) AS p(numero, peso, volume, status) ON c.cnpj = '11222333000181';

INSERT INTO item_carga (descricao, quantidade, peso_kg, volume_m3, valor_declarado, id_pedido)
SELECT 'Carga demo', 1, p.peso_total_kg, p.volume_total_m3, 100.00, p.id_pedido
FROM pedido_transporte p WHERE p.numero_pedido IN ('PED-DEMO-1', 'PED-DEMO-2');

INSERT INTO viagem (codigo_viagem, status, distancia_prevista_km, peso_total_kg, volume_total_m3,
                    capacidade_utilizada_pct, data_saida_prevista, data_inicio_real, id_veiculo, id_motorista,
                    id_cd_origem, id_usuario_criacao)
SELECT 'VG-DEMO-1', 'EM_ROTA', 15.00, 200.00, 2.000, 20.00,
       TIMESTAMPTZ '2026-11-19 08:00:00+00', TIMESTAMPTZ '2026-11-19 09:00:00+00',
       v.id_veiculo, m.id_motorista, cd.id_cd, u.id_usuario
FROM veiculo v, motorista m, centro_distribuicao cd, usuario u
WHERE v.placa = 'DEM1A23' AND m.cpf = '39053344705' AND cd.nome = 'CD Demo'
  AND u.email = 'operacional@translog.local';

INSERT INTO parada_viagem (sequencia_sugerida, tipo, status, data_chegada_prevista, id_viagem, id_endereco)
SELECT 1, 'ENTREGA', 'PENDENTE', TIMESTAMPTZ '2026-11-20 15:00:00+00', vg.id_viagem, e.id_endereco
FROM viagem vg, endereco e
WHERE vg.codigo_viagem = 'VG-DEMO-1' AND e.logradouro = 'Rua Destino Demo';

INSERT INTO viagem_pedido (data_vinculo, ativo, id_viagem, id_pedido, id_parada_entrega)
SELECT TIMESTAMPTZ '2026-11-19 08:30:00+00', TRUE, vg.id_viagem, p.id_pedido, pa.id_parada
FROM viagem vg, pedido_transporte p, parada_viagem pa
WHERE vg.codigo_viagem = 'VG-DEMO-1' AND p.numero_pedido = 'PED-DEMO-1' AND pa.id_viagem = vg.id_viagem;

INSERT INTO sla_acompanhamento (prazo_limite, tempo_restante_pct, status, entregue_no_prazo, data_atualizacao,
                                id_pedido, id_contrato)
SELECT TIMESTAMPTZ '2026-11-21 09:00:00+00', 100.00, 'NO_PRAZO', FALSE, TIMESTAMPTZ '2026-11-19 09:00:00+00',
       p.id_pedido, ct.id_contrato
FROM pedido_transporte p, contrato_cliente ct
WHERE p.numero_pedido = 'PED-DEMO-1' AND ct.numero_contrato = 'CT-DEMO-1';
