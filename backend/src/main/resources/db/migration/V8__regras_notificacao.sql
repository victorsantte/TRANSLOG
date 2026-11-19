-- Regras iniciais da central de notificações (RF-26). Antecedência de documento: 30 dias.

INSERT INTO regra_notificacao (tipo_evento, antecedencia_dias, ativa, id_perfil)
SELECT t.tipo, t.dias, TRUE, p.id_perfil
FROM perfil p
JOIN (VALUES
    ('DOCUMENTO_VENCIDO', 30, 'Manutenção'),
    ('DOCUMENTO_VENCIDO', 30, 'Operacional'),
    ('MANUTENCAO_PENDENTE', 0, 'Manutenção'),
    ('SLA_EM_RISCO', 0, 'Gestão'),
    ('SLA_EM_RISCO', 0, 'Diretoria'),
    ('DESVIO_ROTA', 0, 'Gestão')
) AS t(tipo, dias, perfil) ON p.nome = t.perfil;
