-- Contextos Clientes/Contratos e Cargas/Armazem (WMS).

CREATE TABLE cliente_embarcador (
    id_cliente BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    razao_social VARCHAR(150) NOT NULL,
    nome_fantasia VARCHAR(150) NOT NULL,
    cnpj VARCHAR(14) NOT NULL UNIQUE CHECK (cnpj ~ '^[0-9A-Z]{12}[0-9]{2}$'),
    email VARCHAR(150) NOT NULL,
    telefone VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    data_cadastro TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE contato_cliente (
    id_contato BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    cargo VARCHAR(60) NOT NULL,
    email VARCHAR(150) NOT NULL,
    telefone VARCHAR(20) NOT NULL,
    principal BOOLEAN NOT NULL DEFAULT FALSE,
    id_cliente BIGINT NOT NULL REFERENCES cliente_embarcador (id_cliente) ON DELETE RESTRICT
);
CREATE INDEX idx_contato_cliente_id_cliente ON contato_cliente (id_cliente);

CREATE TABLE contrato_cliente (
    id_contrato BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero_contrato VARCHAR(30) NOT NULL UNIQUE,
    data_inicio DATE NOT NULL,
    data_fim DATE CHECK (data_fim >= data_inicio),
    prazo_sla_horas INT NOT NULL,
    percentual_alerta_sla DECIMAL(5,2) NOT NULL,
    percentual_multa_atraso DECIMAL(5,2) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ATIVO','ENCERRADO')),
    id_cliente BIGINT NOT NULL REFERENCES cliente_embarcador (id_cliente) ON DELETE RESTRICT
);
CREATE INDEX idx_contrato_cliente_id_cliente ON contrato_cliente (id_cliente);

CREATE TABLE tabela_frete (
    id_tabela_frete BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    vigencia_inicio DATE NOT NULL,
    vigencia_fim DATE CHECK (vigencia_fim >= vigencia_inicio),
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    id_contrato BIGINT NOT NULL REFERENCES contrato_cliente (id_contrato) ON DELETE RESTRICT
);
CREATE INDEX idx_tabela_frete_id_contrato ON tabela_frete (id_contrato);

CREATE TABLE regra_precificacao (
    id_regra BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_calculo VARCHAR(25) NOT NULL CHECK (tipo_calculo IN ('FIXO','POR_KM','POR_KG','MISTO')),
    uf_origem CHAR(2) NOT NULL,
    uf_destino CHAR(2) NOT NULL,
    peso_min_kg DECIMAL(10,2) NOT NULL,
    peso_max_kg DECIMAL(10,2) NOT NULL,
    valor_base DECIMAL(10,2) NOT NULL,
    valor_por_km DECIMAL(10,2) NOT NULL,
    valor_por_kg DECIMAL(10,4) NOT NULL,
    percentual_ad_valorem DECIMAL(5,2) NOT NULL,
    id_tabela_frete BIGINT NOT NULL REFERENCES tabela_frete (id_tabela_frete) ON DELETE RESTRICT
);
CREATE INDEX idx_regra_precificacao_id_tabela_frete ON regra_precificacao (id_tabela_frete);

CREATE TABLE centro_distribuicao (
    id_cd BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    id_endereco BIGINT NOT NULL REFERENCES endereco (id_endereco) ON DELETE RESTRICT,
    id_estabelecimento BIGINT NOT NULL REFERENCES estabelecimento (id_estabelecimento) ON DELETE RESTRICT
);
CREATE INDEX idx_centro_distribuicao_id_endereco ON centro_distribuicao (id_endereco);
CREATE INDEX idx_centro_distribuicao_id_estabelecimento ON centro_distribuicao (id_estabelecimento);

CREATE TABLE doca (
    id_doca BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('RECEBIMENTO','EXPEDICAO','MISTA')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('LIVRE','OCUPADA','INTERDITADA')),
    id_cd BIGINT NOT NULL REFERENCES centro_distribuicao (id_cd) ON DELETE RESTRICT
);
CREATE INDEX idx_doca_id_cd ON doca (id_cd);

CREATE TABLE posicao_estoque (
    id_posicao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL,
    corredor VARCHAR(10) NOT NULL,
    prateleira VARCHAR(10) NOT NULL,
    nivel INT NOT NULL,
    capacidade_max_kg DECIMAL(10,2) NOT NULL,
    ocupada BOOLEAN NOT NULL DEFAULT FALSE,
    id_cd BIGINT NOT NULL REFERENCES centro_distribuicao (id_cd) ON DELETE RESTRICT
);
CREATE INDEX idx_posicao_estoque_id_cd ON posicao_estoque (id_cd);

CREATE TABLE parte (
    id_parte BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_pessoa CHAR(1) NOT NULL CHECK (tipo_pessoa IN ('F','J')),
    documento VARCHAR(14) NOT NULL UNIQUE,
    nome VARCHAR(150) NOT NULL,
    inscricao_estadual VARCHAR(20),
    email VARCHAR(150),
    telefone VARCHAR(20),
    id_endereco BIGINT NOT NULL REFERENCES endereco (id_endereco) ON DELETE RESTRICT,
    CHECK ((tipo_pessoa = 'F' AND documento ~ '^[0-9]{11}$')
        OR (tipo_pessoa = 'J' AND documento ~ '^[0-9A-Z]{12}[0-9]{2}$'))
);
CREATE INDEX idx_parte_id_endereco ON parte (id_endereco);

CREATE TABLE pedido_transporte (
    id_pedido BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    numero_pedido VARCHAR(30) NOT NULL UNIQUE,
    tipo_carga VARCHAR(50) NOT NULL CHECK (tipo_carga IN ('SECA','REFRIGERADA','PERIGOSA')),
    peso_total_kg DECIMAL(10,2) NOT NULL,
    volume_total_m3 DECIMAL(10,3) NOT NULL,
    janela_entrega_inicio TIMESTAMPTZ NOT NULL,
    janela_entrega_fim TIMESTAMPTZ NOT NULL,
    status VARCHAR(30) NOT NULL CHECK (status IN ('AGUARDANDO_CONSOLIDACAO','CONSOLIDADO','EM_ROTA','ENTREGUE','AVARIADO','DEVOLVIDO','CANCELADO')),
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_cliente BIGINT NOT NULL REFERENCES cliente_embarcador (id_cliente) ON DELETE RESTRICT,
    id_cd BIGINT NOT NULL REFERENCES centro_distribuicao (id_cd) ON DELETE RESTRICT,
    id_endereco_origem BIGINT NOT NULL REFERENCES endereco (id_endereco) ON DELETE RESTRICT,
    id_endereco_destino BIGINT NOT NULL REFERENCES endereco (id_endereco) ON DELETE RESTRICT,
    id_usuario_cadastro BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    id_remetente BIGINT NOT NULL REFERENCES parte (id_parte) ON DELETE RESTRICT,
    id_destinatario BIGINT NOT NULL REFERENCES parte (id_parte) ON DELETE RESTRICT,
    tomador VARCHAR(15) NOT NULL DEFAULT 'REMETENTE' CHECK (tomador IN ('REMETENTE','DESTINATARIO','EXPEDIDOR','RECEBEDOR','OUTRO')),
    id_tomador BIGINT REFERENCES parte (id_parte) ON DELETE RESTRICT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (tomador IN ('REMETENTE','DESTINATARIO') OR id_tomador IS NOT NULL)
);
CREATE INDEX idx_pedido_transporte_id_cliente ON pedido_transporte (id_cliente);
CREATE INDEX idx_pedido_transporte_id_cd ON pedido_transporte (id_cd);
CREATE INDEX idx_pedido_transporte_id_endereco_origem ON pedido_transporte (id_endereco_origem);
CREATE INDEX idx_pedido_transporte_id_endereco_destino ON pedido_transporte (id_endereco_destino);
CREATE INDEX idx_pedido_transporte_id_usuario_cadastro ON pedido_transporte (id_usuario_cadastro);
CREATE INDEX idx_pedido_transporte_id_remetente ON pedido_transporte (id_remetente);
CREATE INDEX idx_pedido_transporte_id_destinatario ON pedido_transporte (id_destinatario);
CREATE INDEX idx_pedido_transporte_id_tomador ON pedido_transporte (id_tomador);

CREATE TABLE item_carga (
    id_item BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao VARCHAR(200) NOT NULL,
    quantidade INT NOT NULL,
    peso_kg DECIMAL(10,2) NOT NULL,
    volume_m3 DECIMAL(10,3) NOT NULL,
    valor_declarado DECIMAL(12,2) NOT NULL,
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT
);
CREATE INDEX idx_item_carga_id_pedido ON item_carga (id_pedido);

CREATE TABLE lote_carga (
    id_lote BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo_lote VARCHAR(30) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('RECEBIDO','ARMAZENADO','EM_SEPARACAO','EXPEDIDO')),
    data_recebimento TIMESTAMPTZ NOT NULL,
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_posicao_atual BIGINT REFERENCES posicao_estoque (id_posicao) ON DELETE RESTRICT,
    CHECK ((status IN ('ARMAZENADO','EM_SEPARACAO') AND id_posicao_atual IS NOT NULL)
        OR (status IN ('RECEBIDO','EXPEDIDO') AND id_posicao_atual IS NULL))
);
CREATE INDEX idx_lote_carga_id_pedido ON lote_carga (id_pedido);
CREATE INDEX idx_lote_carga_id_posicao_atual ON lote_carga (id_posicao_atual);

CREATE TABLE movimentacao_interna (
    id_movimentacao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('RECEBIMENTO','TRANSFERENCIA','EXPEDICAO')),
    data_movimentacao TIMESTAMPTZ NOT NULL,
    observacao VARCHAR(255) NOT NULL,
    id_lote BIGINT NOT NULL REFERENCES lote_carga (id_lote) ON DELETE RESTRICT,
    id_posicao_origem BIGINT REFERENCES posicao_estoque (id_posicao) ON DELETE RESTRICT,
    id_posicao_destino BIGINT REFERENCES posicao_estoque (id_posicao) ON DELETE RESTRICT,
    id_doca BIGINT NOT NULL REFERENCES doca (id_doca) ON DELETE RESTRICT,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    CHECK ((tipo IN ('TRANSFERENCIA','EXPEDICAO') AND id_posicao_origem IS NOT NULL)
        OR (tipo = 'RECEBIMENTO' AND id_posicao_origem IS NULL)),
    CHECK ((tipo IN ('TRANSFERENCIA','RECEBIMENTO') AND id_posicao_destino IS NOT NULL)
        OR (tipo = 'EXPEDICAO' AND id_posicao_destino IS NULL))
);
CREATE INDEX idx_movimentacao_interna_id_lote ON movimentacao_interna (id_lote);
CREATE INDEX idx_movimentacao_interna_id_posicao_origem ON movimentacao_interna (id_posicao_origem);
CREATE INDEX idx_movimentacao_interna_id_posicao_destino ON movimentacao_interna (id_posicao_destino);
CREATE INDEX idx_movimentacao_interna_id_doca ON movimentacao_interna (id_doca);
CREATE INDEX idx_movimentacao_interna_id_usuario ON movimentacao_interna (id_usuario);

CREATE TABLE avaria (
    id_avaria BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao TEXT NOT NULL,
    id_arquivo BIGINT REFERENCES arquivo (id_arquivo) ON DELETE RESTRICT,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDENTE','JUSTIFICADA','ENCERRADA')),
    justificativa TEXT,
    data_registro TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_tratamento TIMESTAMPTZ CHECK (data_tratamento >= data_registro),
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_lote BIGINT NOT NULL REFERENCES lote_carga (id_lote) ON DELETE RESTRICT,
    id_usuario_registro BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    CHECK ((status = 'PENDENTE' AND justificativa IS NULL)
        OR (status IN ('JUSTIFICADA','ENCERRADA') AND justificativa IS NOT NULL)),
    CHECK ((status = 'PENDENTE' AND data_tratamento IS NULL)
        OR (status IN ('JUSTIFICADA','ENCERRADA') AND data_tratamento IS NOT NULL))
);
CREATE INDEX idx_avaria_id_arquivo ON avaria (id_arquivo);
CREATE INDEX idx_avaria_id_pedido ON avaria (id_pedido);
CREATE INDEX idx_avaria_id_lote ON avaria (id_lote);
CREATE INDEX idx_avaria_id_usuario_registro ON avaria (id_usuario_registro);
