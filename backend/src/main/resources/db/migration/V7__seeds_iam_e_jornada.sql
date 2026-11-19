-- Seeds: perfis, permissões, perfil_permissao e regra de jornada padrão.

INSERT INTO perfil (nome, descricao) VALUES
    ('Diretoria', 'Visão executiva; herda as permissões do perfil Financeiro'),
    ('Administração', 'Administração do sistema (SysAdmin), usuários e cadastros de pessoal'),
    ('Financeiro', 'Clientes, precificação, faturamento, documentos fiscais e contas'),
    ('Gestão', 'Gestão de logística: consulta de viagens, frota e indicadores'),
    ('Operacional', 'Operação de armazém: pedidos, WMS, viagens e ocorrências'),
    ('Manutenção', 'Oficina: veículos, planos de manutenção, ordens de serviço e peças'),
    ('Motorista', 'Motorista: acompanhamento de viagens e registro de ocorrências');

INSERT INTO permissao (codigo, descricao) VALUES
    ('USUARIO_GERENCIAR', 'Cadastrar, editar e inativar usuários (RN-01)'),
    ('AUDITORIA_CONSULTAR', 'Consultar a trilha de auditoria (RF-28)'),
    ('CLIENTE_GERENCIAR', 'Gerenciar clientes embarcadores e contratos'),
    ('PRECIFICACAO_GERENCIAR', 'Gerenciar tabelas de frete e regras de precificação (RN-02)'),
    ('PEDIDO_GERENCIAR', 'Registrar, editar e cancelar pedidos de transporte'),
    ('ARMAZEM_GERENCIAR', 'Gerenciar layout do armazém, movimentações e avarias'),
    ('VIAGEM_GERENCIAR', 'Montar, roteirizar e operar viagens'),
    ('VIAGEM_CONSULTAR', 'Consultar viagens e histórico'),
    ('FROTA_GERENCIAR', 'Gerenciar veículos e documentação da frota'),
    ('MANUTENCAO_GERENCIAR', 'Gerenciar planos de manutenção, ordens de serviço e peças'),
    ('MOTORISTA_GERENCIAR', 'Gerenciar motoristas e documentos'),
    ('JORNADA_GERENCIAR', 'Registrar jornada e escalas de descanso'),
    ('OCORRENCIA_REGISTRAR', 'Registrar ocorrências de entrega e rastreabilidade'),
    ('FATURAMENTO_EMITIR', 'Calcular e emitir faturamento de fretes'),
    ('CONTAS_CONSULTAR', 'Consultar contas a pagar e a receber'),
    ('FISCAL_GERENCIAR', 'Espelho fiscal, retorno de documentos fiscais, CIOT e vale-pedágio'),
    ('RELATORIO_OPERACIONAL', 'Gerar relatórios operacionais, de frota e de SLA'),
    ('RELATORIO_FINANCEIRO', 'Gerar e visualizar relatórios financeiros (RN-16)'),
    ('DASHBOARD_VISUALIZAR', 'Visualizar o dashboard executivo'),
    ('NOTIFICACAO_CONSULTAR', 'Consultar a central de notificações');

CREATE TEMPORARY TABLE seed_perfil_permissao (perfil VARCHAR(50), permissao VARCHAR(60)) ON COMMIT DROP;

INSERT INTO seed_perfil_permissao (perfil, permissao) VALUES
    ('Administração', 'USUARIO_GERENCIAR'),
    ('Administração', 'AUDITORIA_CONSULTAR'),
    ('Administração', 'MOTORISTA_GERENCIAR'),
    ('Administração', 'JORNADA_GERENCIAR'),
    ('Financeiro', 'CLIENTE_GERENCIAR'),
    ('Financeiro', 'PRECIFICACAO_GERENCIAR'),
    ('Financeiro', 'FATURAMENTO_EMITIR'),
    ('Financeiro', 'CONTAS_CONSULTAR'),
    ('Financeiro', 'FISCAL_GERENCIAR'),
    ('Financeiro', 'RELATORIO_FINANCEIRO'),
    ('Financeiro', 'RELATORIO_OPERACIONAL'),
    ('Gestão', 'CLIENTE_GERENCIAR'),
    ('Gestão', 'PEDIDO_GERENCIAR'),
    ('Gestão', 'VIAGEM_CONSULTAR'),
    ('Gestão', 'FROTA_GERENCIAR'),
    ('Gestão', 'RELATORIO_OPERACIONAL'),
    ('Gestão', 'DASHBOARD_VISUALIZAR'),
    ('Operacional', 'PEDIDO_GERENCIAR'),
    ('Operacional', 'ARMAZEM_GERENCIAR'),
    ('Operacional', 'VIAGEM_GERENCIAR'),
    ('Operacional', 'VIAGEM_CONSULTAR'),
    ('Operacional', 'MOTORISTA_GERENCIAR'),
    ('Operacional', 'JORNADA_GERENCIAR'),
    ('Operacional', 'OCORRENCIA_REGISTRAR'),
    ('Manutenção', 'FROTA_GERENCIAR'),
    ('Manutenção', 'MANUTENCAO_GERENCIAR'),
    ('Motorista', 'VIAGEM_CONSULTAR'),
    ('Motorista', 'OCORRENCIA_REGISTRAR'),
    ('Diretoria', 'VIAGEM_CONSULTAR'),
    ('Diretoria', 'DASHBOARD_VISUALIZAR'),
    ('Diretoria', 'AUDITORIA_CONSULTAR'),
    ('Diretoria', 'RELATORIO_OPERACIONAL');

-- Diretoria herda todas as permissões do perfil Financeiro.
INSERT INTO seed_perfil_permissao (perfil, permissao)
SELECT 'Diretoria', permissao FROM seed_perfil_permissao WHERE perfil = 'Financeiro'
EXCEPT
SELECT perfil, permissao FROM seed_perfil_permissao WHERE perfil = 'Diretoria';

-- Todos os perfis consultam a central de notificações (RF-26).
INSERT INTO seed_perfil_permissao (perfil, permissao)
SELECT nome, 'NOTIFICACAO_CONSULTAR' FROM perfil;

INSERT INTO perfil_permissao (id_perfil, id_permissao)
SELECT p.id_perfil, m.id_permissao
FROM seed_perfil_permissao s
JOIN perfil p ON p.nome = s.perfil
JOIN permissao m ON m.codigo = s.permissao;

-- Valores iniciais editáveis (premissa): limites de jornada e descanso.
INSERT INTO regra_jornada (nome, limite_horas_direcao_dia, limite_horas_jornada_dia, descanso_minimo_horas, vigencia_inicio, ativa)
VALUES ('Padrão motorista rodoviário', 10.00, 12.00, 11.00, DATE '2026-01-01', TRUE);
