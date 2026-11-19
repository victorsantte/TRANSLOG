-- Contextos Financeiro/Faturamento/Fiscal e Notificacoes/Dashboard/Relatorios.

CREATE TABLE custo_viagem (
    id_custo BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('PEDAGIO','DIESEL','ADIANTAMENTO','OUTRO')),
    descricao VARCHAR(150) NOT NULL,
    consumo_diesel_litros DECIMAL(8,2),
    valor_estimado DECIMAL(12,2) NOT NULL,
    valor_realizado DECIMAL(12,2) CHECK (valor_realizado >= 0),
    data_lancamento TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT
);
CREATE INDEX idx_custo_viagem_id_viagem ON custo_viagem (id_viagem);

CREATE TABLE faturamento (
    id_faturamento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    numero_faturamento VARCHAR(30) NOT NULL UNIQUE,
    valor_frete DECIMAL(12,2) NOT NULL,
    valor_multa_sla DECIMAL(12,2) NOT NULL,
    valor_total DECIMAL(12,2) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDENTE','EMITIDO','CANCELADO')),
    data_emissao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_cliente BIGINT NOT NULL REFERENCES cliente_embarcador (id_cliente) ON DELETE RESTRICT,
    id_tabela_frete BIGINT NOT NULL REFERENCES tabela_frete (id_tabela_frete) ON DELETE RESTRICT,
    id_usuario_emissao BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    UNIQUE (id_viagem, id_cliente)
);
CREATE INDEX idx_faturamento_id_cliente ON faturamento (id_cliente);
CREATE INDEX idx_faturamento_id_tabela_frete ON faturamento (id_tabela_frete);
CREATE INDEX idx_faturamento_id_usuario_emissao ON faturamento (id_usuario_emissao);

CREATE TABLE item_faturamento (
    id_item_faturamento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao VARCHAR(150) NOT NULL,
    valor_frete DECIMAL(12,2) NOT NULL,
    id_faturamento BIGINT NOT NULL REFERENCES faturamento (id_faturamento) ON DELETE RESTRICT,
    id_pedido BIGINT NOT NULL REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT
);
CREATE INDEX idx_item_faturamento_id_faturamento ON item_faturamento (id_faturamento);
CREATE INDEX idx_item_faturamento_id_pedido ON item_faturamento (id_pedido);

CREATE TABLE ciot (
    id_ciot BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_viagem BIGINT NOT NULL UNIQUE REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    numero VARCHAR(20) NOT NULL UNIQUE,
    valor NUMERIC(14,2) NOT NULL CHECK (valor >= 0),
    status VARCHAR(15) NOT NULL CHECK (status IN ('ATIVO','ENCERRADO'))
);

CREATE TABLE vale_pedagio (
    id_vale_pedagio BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    numero VARCHAR(20) NOT NULL,
    valor NUMERIC(14,2) NOT NULL CHECK (valor >= 0)
);
CREATE INDEX idx_vale_pedagio_id_viagem ON vale_pedagio (id_viagem);

-- O espelho fiscal e gerado para viagem PLANEJADA (RF-22/RN-14); ver docs/INCONGRUENCIAS.md (D10).
CREATE TABLE espelho_fiscal (
    id_espelho_fiscal BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    id_viagem BIGINT NOT NULL REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_faturamento BIGINT REFERENCES faturamento (id_faturamento) ON DELETE RESTRICT,
    versao BIGINT NOT NULL DEFAULT 1 CHECK (versao >= 1),
    status VARCHAR(20) NOT NULL DEFAULT 'GERADO' CHECK (status IN ('GERADO','RETORNO_PARCIAL','CONCLUIDO','SUBSTITUIDO','CANCELADO')),
    dados JSONB NOT NULL,
    data_geracao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_arquivo_pdf BIGINT REFERENCES arquivo (id_arquivo) ON DELETE RESTRICT,
    id_usuario_geracao BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT
);
CREATE INDEX idx_espelho_fiscal_id_viagem ON espelho_fiscal (id_viagem);
CREATE INDEX idx_espelho_fiscal_id_faturamento ON espelho_fiscal (id_faturamento);
CREATE INDEX idx_espelho_fiscal_id_arquivo_pdf ON espelho_fiscal (id_arquivo_pdf);
CREATE INDEX idx_espelho_fiscal_id_usuario_geracao ON espelho_fiscal (id_usuario_geracao);

CREATE TABLE documento_fiscal (
    id_documento_fiscal BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    id_espelho_fiscal BIGINT REFERENCES espelho_fiscal (id_espelho_fiscal) ON DELETE RESTRICT,
    tipo VARCHAR(5) NOT NULL CHECK (tipo IN ('NFE','CTE','MDFE')),
    modelo CHAR(2) NOT NULL,
    serie VARCHAR(3) NOT NULL,
    numero INT NOT NULL,
    chave_acesso CHAR(44) NOT NULL UNIQUE CHECK (chave_acesso ~ '^[0-9A-Z]{44}$'),
    status VARCHAR(15) NOT NULL DEFAULT 'AUTORIZADO' CHECK (status IN ('AUTORIZADO','ENCERRADO','CANCELADO')),
    protocolo_autorizacao VARCHAR(20),
    data_emissao TIMESTAMPTZ NOT NULL,
    data_autorizacao TIMESTAMPTZ,
    valor_total NUMERIC(14,2) NOT NULL CHECK (valor_total >= 0),
    id_estabelecimento_emitente BIGINT REFERENCES estabelecimento (id_estabelecimento) ON DELETE RESTRICT,
    id_parte_emitente BIGINT REFERENCES parte (id_parte) ON DELETE RESTRICT,
    id_pedido BIGINT REFERENCES pedido_transporte (id_pedido) ON DELETE RESTRICT,
    id_viagem BIGINT REFERENCES viagem (id_viagem) ON DELETE RESTRICT,
    id_faturamento BIGINT REFERENCES faturamento (id_faturamento) ON DELETE RESTRICT,
    id_arquivo_xml BIGINT REFERENCES arquivo (id_arquivo) ON DELETE RESTRICT,
    id_arquivo_pdf BIGINT REFERENCES arquivo (id_arquivo) ON DELETE RESTRICT,
    CHECK ((tipo = 'NFE' AND modelo = '55') OR (tipo = 'CTE' AND modelo = '57') OR (tipo = 'MDFE' AND modelo = '58')),
    CHECK (status <> 'AUTORIZADO' OR (protocolo_autorizacao IS NOT NULL AND data_autorizacao IS NOT NULL)),
    CHECK (tipo = 'NFE' OR id_arquivo_xml IS NOT NULL)
);
CREATE INDEX idx_documento_fiscal_id_espelho_fiscal ON documento_fiscal (id_espelho_fiscal);
CREATE INDEX idx_documento_fiscal_id_estabelecimento_emitente ON documento_fiscal (id_estabelecimento_emitente);
CREATE INDEX idx_documento_fiscal_id_parte_emitente ON documento_fiscal (id_parte_emitente);
CREATE INDEX idx_documento_fiscal_id_pedido ON documento_fiscal (id_pedido);
CREATE INDEX idx_documento_fiscal_id_viagem ON documento_fiscal (id_viagem);
CREATE INDEX idx_documento_fiscal_id_faturamento ON documento_fiscal (id_faturamento);
CREATE INDEX idx_documento_fiscal_id_arquivo_xml ON documento_fiscal (id_arquivo_xml);
CREATE INDEX idx_documento_fiscal_id_arquivo_pdf ON documento_fiscal (id_arquivo_pdf);

CREATE TABLE documento_fiscal_vinculo (
    id_documento_pai BIGINT NOT NULL REFERENCES documento_fiscal (id_documento_fiscal) ON DELETE RESTRICT,
    id_documento_filho BIGINT NOT NULL REFERENCES documento_fiscal (id_documento_fiscal) ON DELETE RESTRICT,
    PRIMARY KEY (id_documento_pai, id_documento_filho)
);
CREATE INDEX idx_documento_fiscal_vinculo_id_documento_filho ON documento_fiscal_vinculo (id_documento_filho);

CREATE TABLE lancamento_financeiro (
    id_lancamento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('PAGAR','RECEBER')),
    descricao VARCHAR(150) NOT NULL,
    valor DECIMAL(12,2) NOT NULL,
    data_vencimento DATE NOT NULL,
    data_liquidacao DATE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDENTE','PAGO','RECEBIDO','ATRASADO')),
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_faturamento BIGINT REFERENCES faturamento (id_faturamento) ON DELETE RESTRICT,
    id_custo BIGINT REFERENCES custo_viagem (id_custo) ON DELETE RESTRICT,
    CHECK ((status IN ('PAGO','RECEBIDO') AND data_liquidacao IS NOT NULL)
        OR (status IN ('PENDENTE','ATRASADO') AND data_liquidacao IS NULL)),
    CHECK ((tipo = 'RECEBER' AND id_faturamento IS NOT NULL AND id_custo IS NULL)
        OR (tipo = 'PAGAR' AND id_custo IS NOT NULL AND id_faturamento IS NULL))
);
CREATE INDEX idx_lancamento_financeiro_id_faturamento ON lancamento_financeiro (id_faturamento);
CREATE INDEX idx_lancamento_financeiro_id_custo ON lancamento_financeiro (id_custo);

CREATE TABLE notificacao (
    id_notificacao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_evento VARCHAR(40) NOT NULL CHECK (tipo_evento IN ('DOCUMENTO_VENCIDO','DESVIO_ROTA','MANUTENCAO_PENDENTE','SLA_EM_RISCO','OUTRO')),
    severidade VARCHAR(10) NOT NULL CHECK (severidade IN ('INFO','ALERTA','CRITICO')),
    titulo VARCHAR(120) NOT NULL,
    mensagem TEXT NOT NULL,
    entidade_origem VARCHAR(60) NOT NULL,
    id_entidade_origem BIGINT NOT NULL,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE notificacao_destinatario (
    id_destinatario BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    data_leitura TIMESTAMPTZ,
    id_notificacao BIGINT NOT NULL REFERENCES notificacao (id_notificacao) ON DELETE RESTRICT,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    CHECK ((lida = TRUE AND data_leitura IS NOT NULL) OR (lida = FALSE AND data_leitura IS NULL))
);
CREATE INDEX idx_notificacao_destinatario_id_notificacao ON notificacao_destinatario (id_notificacao);
CREATE INDEX idx_notificacao_destinatario_id_usuario ON notificacao_destinatario (id_usuario);

CREATE TABLE regra_notificacao (
    id_regra_notificacao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_evento VARCHAR(40) NOT NULL CHECK (tipo_evento IN ('DOCUMENTO_VENCIDO','DESVIO_ROTA','MANUTENCAO_PENDENTE','SLA_EM_RISCO')),
    antecedencia_dias INT NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    id_perfil BIGINT NOT NULL REFERENCES perfil (id_perfil) ON DELETE RESTRICT
);
CREATE INDEX idx_regra_notificacao_id_perfil ON regra_notificacao (id_perfil);

CREATE TABLE relatorio_gerado (
    id_relatorio BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_relatorio VARCHAR(50) NOT NULL CHECK (tipo_relatorio IN ('OPERACIONAL','FINANCEIRO','FROTA','SLA')),
    formato VARCHAR(10) NOT NULL CHECK (formato IN ('PDF','XLSX')),
    parametros JSONB NOT NULL DEFAULT '{}',
    id_arquivo BIGINT NOT NULL REFERENCES arquivo (id_arquivo) ON DELETE RESTRICT,
    data_geracao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT
);
CREATE INDEX idx_relatorio_gerado_id_arquivo ON relatorio_gerado (id_arquivo);
CREATE INDEX idx_relatorio_gerado_id_usuario ON relatorio_gerado (id_usuario);

CREATE TABLE indicador_kpi (
    id_indicador BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(40) NOT NULL,
    valor DECIMAL(14,4) NOT NULL,
    periodo_inicio DATE NOT NULL,
    periodo_fim DATE NOT NULL,
    data_calculo TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
