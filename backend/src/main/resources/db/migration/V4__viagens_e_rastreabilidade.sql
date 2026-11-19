-- Contextos Viagens/Roteirizacao, jornada realizada e Rastreabilidade/Ocorrencias.

CREATE TABLE viagem (
    id_viagem BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    codigo_viagem VARCHAR(30) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PLANEJADA','EM_ROTA','CONCLUIDA','CANCELADA')),
    distancia_prevista_km DECIMAL(10,2) NOT NULL,
    peso_total_kg DECIMAL(10,2) NOT NULL,
    volume_total_m3 DECIMAL(10,3) NOT NULL,
    capacidade_utilizada_pct DECIMAL(5,2) NOT NULL,
    data_saida_prevista TIMESTAMPTZ NOT NULL,
    data_inicio_real TIMESTAMPTZ,
    data_fim_real TIMESTAMPTZ,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_veiculo BIGINT NOT NULL REFERENCES veiculo (id_veiculo) ON DELETE RESTRICT,
    id_motorista BIGINT NOT NULL REFERENCES motorista (id_motorista) ON DELETE RESTRICT,
    id_cd_origem BIGINT NOT NULL REFERENCES centro_distribuicao (id_cd) ON DELETE RESTRICT,
    id_usuario_criacao BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK ((status IN ('EM_ROTA','CONCLUIDA') AND data_inicio_real IS NOT NULL)
        OR (status = 'PLANEJADA' AND data_inicio_real IS NULL)
        OR status = 'CANCELADA'),
    CHECK (data_fim_real >= data_inicio_real),
    CHECK (status <> 'CONCLUIDA' OR data_fim_real IS NOT NULL)
);
-- Um veiculo e um motorista so podem estar em UMA viagem PLANEJADA ou EM_ROTA.
CREATE UNIQUE INDEX ux_viagem_veiculo_ativa ON viagem (id_veiculo) WHERE status IN ('PLANEJADA','EM_ROTA');
CREATE UNIQUE INDEX ux_viagem_motorista_ativa ON viagem (id_motorista) WHERE status IN ('PLANEJADA','EM_ROTA');
CREATE INDEX idx_viagem_id_cd_origem ON viagem (id_cd_origem);
CREATE INDEX idx_viagem_id_usuario_criacao ON viagem (id_usuario_criacao);

CREATE TABLE parada_viagem (
    id_parada BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sequencia INT,
    sequencia_sugerida INT NOT NULL,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('COLETA','ENTREGA')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDENTE','CONCLUIDA','CANCELADA')),
    data_chegada_prevista TIMESTAMPTZ NOT NULL,
    data_chegada_real TIMESTAMPTZ,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_endereco BIGINT NOT NULL REFERENCES endereco (id_endereco) ON DELETE RESTRICT,
    CHECK (status <> 'CONCLUIDA' OR sequencia IS NOT NULL),
    CHECK ((status = 'PENDENTE' AND data_chegada_real IS NULL)
        OR (status = 'CONCLUIDA' AND data_chegada_real IS NOT NULL)
        OR status = 'CANCELADA')
);
CREATE INDEX idx_parada_viagem_id_viagem ON parada_viagem (id_viagem);
CREATE INDEX idx_parada_viagem_id_endereco ON parada_viagem (id_endereco);

CREATE TABLE viagem_pedido (
    id_viagem_pedido BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_vinculo TIMESTAMPTZ NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_parada_entrega BIGINT REFERENCES parada_viagem (id_parada) ON DELETE RESTRICT
);
CREATE INDEX idx_viagem_pedido_id_viagem ON viagem_pedido (id_viagem);
CREATE INDEX idx_viagem_pedido_id_pedido ON viagem_pedido (id_pedido);
CREATE INDEX idx_viagem_pedido_id_parada_entrega ON viagem_pedido (id_parada_entrega);

CREATE TABLE registro_jornada (
    id_jornada BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_registro VARCHAR(20) NOT NULL CHECK (tipo_registro IN ('DIRECAO','JORNADA','PAUSA')),
    data_inicio TIMESTAMPTZ NOT NULL,
    data_fim TIMESTAMPTZ CHECK (data_fim >= data_inicio),
    horas_dirigidas DECIMAL(4,2) CHECK (horas_dirigidas >= 0),
    id_motorista BIGINT NOT NULL REFERENCES motorista (id_motorista) ON DELETE RESTRICT,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT
);
CREATE INDEX idx_registro_jornada_id_motorista ON registro_jornada (id_motorista);
CREATE INDEX idx_registro_jornada_id_viagem ON registro_jornada (id_viagem);

CREATE TABLE escala_descanso (
    id_escala BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_inicio_descanso TIMESTAMPTZ NOT NULL,
    data_fim_descanso TIMESTAMPTZ CHECK (data_fim_descanso >= data_inicio_descanso),
    horas_descanso_cumpridas DECIMAL(4,2) CHECK (horas_descanso_cumpridas >= 0),
    liberado BOOLEAN NOT NULL DEFAULT FALSE,
    id_motorista BIGINT NOT NULL REFERENCES motorista (id_motorista) ON DELETE RESTRICT,
    CHECK (liberado = FALSE OR data_fim_descanso IS NOT NULL),
    CHECK (liberado = FALSE OR horas_descanso_cumpridas IS NOT NULL)
);
CREATE INDEX idx_escala_descanso_id_motorista ON escala_descanso (id_motorista);

CREATE TABLE evento_rastreamento (
    id_evento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_evento VARCHAR(40) NOT NULL CHECK (tipo_evento IN ('MUDANCA_STATUS','ATUALIZACAO_SLA','OUTRO')),
    status_anterior VARCHAR(30) NOT NULL,
    status_novo VARCHAR(30) NOT NULL,
    descricao VARCHAR(255) NOT NULL,
    origem VARCHAR(10) NOT NULL CHECK (origem IN ('WEB')),
    data_evento TIMESTAMPTZ NOT NULL,
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_viagem BIGINT REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT
);
CREATE INDEX idx_evento_rastreamento_id_pedido ON evento_rastreamento (id_pedido);
CREATE INDEX idx_evento_rastreamento_id_viagem ON evento_rastreamento (id_viagem);
CREATE INDEX idx_evento_rastreamento_id_usuario ON evento_rastreamento (id_usuario);

CREATE TABLE ocorrencia_entrega (
    id_ocorrencia BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('ENTREGUE','AVARIA','ATRASO','DEVOLUCAO')),
    descricao TEXT NOT NULL,
    latitude DECIMAL(9,6) NOT NULL,
    longitude DECIMAL(9,6) NOT NULL,
    data_ocorrencia TIMESTAMPTZ NOT NULL,
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_motorista BIGINT NOT NULL REFERENCES motorista (id_motorista) ON DELETE RESTRICT,
    id_usuario_registro BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT
);
CREATE INDEX idx_ocorrencia_entrega_id_pedido ON ocorrencia_entrega (id_pedido);
CREATE INDEX idx_ocorrencia_entrega_id_viagem ON ocorrencia_entrega (id_viagem);
CREATE INDEX idx_ocorrencia_entrega_id_motorista ON ocorrencia_entrega (id_motorista);
CREATE INDEX idx_ocorrencia_entrega_id_usuario_registro ON ocorrencia_entrega (id_usuario_registro);

CREATE TABLE comprovante_entrega (
    id_comprovante BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('FOTO','ASSINATURA','DOCUMENTO')),
    id_arquivo BIGINT NOT NULL REFERENCES arquivo (id_arquivo) ON DELETE RESTRICT,
    nome_recebedor VARCHAR(100) NOT NULL,
    documento_recebedor VARCHAR(20) NOT NULL,
    data_registro TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_ocorrencia BIGINT NOT NULL REFERENCES ocorrencia_entrega (id_ocorrencia) ON DELETE RESTRICT
);
CREATE INDEX idx_comprovante_entrega_id_arquivo ON comprovante_entrega (id_arquivo);
CREATE INDEX idx_comprovante_entrega_id_ocorrencia ON comprovante_entrega (id_ocorrencia);

CREATE TABLE sla_acompanhamento (
    id_sla BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    prazo_limite TIMESTAMPTZ NOT NULL,
    tempo_restante_pct DECIMAL(5,2),
    status VARCHAR(20) NOT NULL CHECK (status IN ('NO_PRAZO','EM_RISCO','VIOLADO','CONCLUIDO')),
    data_entrega_real TIMESTAMPTZ,
    entregue_no_prazo BOOLEAN NOT NULL DEFAULT FALSE,
    data_atualizacao TIMESTAMPTZ NOT NULL,
    id_pedido BIGINT NOT NULL UNIQUE REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_contrato BIGINT NOT NULL REFERENCES contrato_cliente (id_contrato) ON DELETE RESTRICT,
    CHECK ((status = 'CONCLUIDO' AND data_entrega_real IS NOT NULL)
        OR (status <> 'CONCLUIDO' AND data_entrega_real IS NULL))
);
CREATE INDEX idx_sla_acompanhamento_id_contrato ON sla_acompanhamento (id_contrato);
