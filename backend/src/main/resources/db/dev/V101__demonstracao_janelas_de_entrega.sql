-- Demonstração: V100 já traz destinatário (parte), endereço de destino e janela de PED-DEMO-1 e PED-DEMO-2,
-- mas a janela termina em 22/11/2026, antes de "hoje" (24/11/2026). Aqui só as janelas passam a ser coerentes
-- com a data da demonstração; nenhum outro dado ou migration anterior é alterado.

UPDATE pedido_transporte
SET janela_entrega_inicio = TIMESTAMPTZ '2026-11-24 11:00:00+00',
    janela_entrega_fim    = TIMESTAMPTZ '2026-11-25 21:00:00+00'
WHERE numero_pedido = 'PED-DEMO-1';

UPDATE pedido_transporte
SET janela_entrega_inicio = TIMESTAMPTZ '2026-11-25 11:00:00+00',
    janela_entrega_fim    = TIMESTAMPTZ '2026-11-26 21:00:00+00'
WHERE numero_pedido = 'PED-DEMO-2';
