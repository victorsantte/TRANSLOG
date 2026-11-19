-- Contextos Frota/Manutencao e Motoristas/Jornada.

CREATE TABLE proprietario_veiculo (
    id_proprietario BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo_pessoa CHAR(1) NOT NULL CHECK (tipo_pessoa IN ('F','J')),
    documento VARCHAR(14) NOT NULL,
    nome VARCHAR(150) NOT NULL,
    rntrc VARCHAR(8),
    CHECK ((tipo_pessoa = 'F' AND documento ~ '^[0-9]{11}$')
        OR (tipo_pessoa = 'J' AND documento ~ '^[0-9A-Z]{12}[0-9]{2}$'))
);

CREATE TABLE veiculo (
    id_veiculo BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    placa VARCHAR(7) NOT NULL UNIQUE CHECK (placa ~ '^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$'),
    renavam VARCHAR(11) NOT NULL UNIQUE,
    chassi VARCHAR(17) NOT NULL UNIQUE,
    marca VARCHAR(50) NOT NULL,
    modelo VARCHAR(50) NOT NULL,
    ano_fabricacao INT NOT NULL,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('CAVALO_TRATOR','CARRETA','TRUCK','VAN','UTILITARIO')),
    origem_frota VARCHAR(20) NOT NULL CHECK (origem_frota IN ('PROPRIA','TERCEIRIZADA')),
    capacidade_max_kg DECIMAL(10,2) NOT NULL,
    capacidade_max_m3 DECIMAL(10,3) NOT NULL,
    km_atual INT NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('DISPONIVEL','EM_VIAGEM','BLOQUEADO','MANUTENCAO','INATIVO')),
    motivo_bloqueio VARCHAR(255),
    id_veiculo_acoplado BIGINT REFERENCES veiculo (id_veiculo) ON DELETE RESTRICT,
    tara_kg INT CHECK (tara_kg > 0),
    uf_licenciamento CHAR(2),
    tipo_rodado VARCHAR(2),
    tipo_carroceria VARCHAR(2),
    id_proprietario BIGINT REFERENCES proprietario_veiculo (id_proprietario) ON DELETE RESTRICT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (status <> 'BLOQUEADO' OR (motivo_bloqueio IS NOT NULL AND length(trim(motivo_bloqueio)) > 0)),
    CHECK (id_veiculo_acoplado <> id_veiculo),
    CHECK (origem_frota <> 'TERCEIRIZADA' OR id_proprietario IS NOT NULL)
);
CREATE INDEX idx_veiculo_id_veiculo_acoplado ON veiculo (id_veiculo_acoplado);
CREATE INDEX idx_veiculo_id_proprietario ON veiculo (id_proprietario);

CREATE TABLE documento_veiculo (
    id_documento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('IPVA','LICENCIAMENTO')),
    exercicio INT NOT NULL,
    data_vencimento DATE NOT NULL,
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('REGULAR','PENDENTE','VENCIDO')),
    id_veiculo BIGINT NOT NULL REFERENCES veiculo (id_veiculo) ON DELETE RESTRICT
);
CREATE INDEX idx_documento_veiculo_id_veiculo ON documento_veiculo (id_veiculo);

CREATE TABLE apolice_seguro (
    id_apolice BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seguradora VARCHAR(100) NOT NULL,
    numero_apolice VARCHAR(40) NOT NULL UNIQUE,
    data_inicio DATE NOT NULL,
    data_vencimento DATE NOT NULL,
    valor_cobertura DECIMAL(12,2) NOT NULL,
    id_veiculo BIGINT NOT NULL REFERENCES veiculo (id_veiculo) ON DELETE RESTRICT
);
CREATE INDEX idx_apolice_seguro_id_veiculo ON apolice_seguro (id_veiculo);

CREATE TABLE plano_manutencao (
    id_plano BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao VARCHAR(150) NOT NULL,
    criterio VARCHAR(20) NOT NULL CHECK (criterio IN ('KM','TEMPO','KM_OU_TEMPO')),
    intervalo_km INT,
    intervalo_dias INT,
    km_ultima_manutencao INT CHECK (km_ultima_manutencao >= 0),
    data_ultima_manutencao DATE,
    km_proxima INT NOT NULL,
    data_proxima DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('EM_DIA','PROXIMO_VENCIMENTO','VENCIDO')),
    id_veiculo BIGINT NOT NULL REFERENCES veiculo (id_veiculo) ON DELETE RESTRICT,
    CHECK ((criterio = 'KM' AND intervalo_km IS NOT NULL)
        OR (criterio = 'TEMPO' AND intervalo_dias IS NOT NULL)
        OR (criterio = 'KM_OU_TEMPO' AND intervalo_km IS NOT NULL AND intervalo_dias IS NOT NULL)),
    CHECK ((km_ultima_manutencao IS NULL) = (data_ultima_manutencao IS NULL))
);
CREATE INDEX idx_plano_manutencao_id_veiculo ON plano_manutencao (id_veiculo);

CREATE TABLE ordem_servico (
    id_os BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero_os VARCHAR(30) NOT NULL UNIQUE,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('PREVENTIVA','CORRETIVA')),
    descricao TEXT NOT NULL,
    defeito_critico BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('ABERTA','EM_ANDAMENTO','CONCLUIDA','CANCELADA')),
    data_abertura TIMESTAMPTZ NOT NULL,
    data_conclusao TIMESTAMPTZ CHECK (data_conclusao >= data_abertura),
    id_veiculo BIGINT NOT NULL REFERENCES veiculo (id_veiculo) ON DELETE RESTRICT,
    id_plano BIGINT REFERENCES plano_manutencao (id_plano) ON DELETE RESTRICT,
    id_usuario_responsavel BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (status <> 'CONCLUIDA' OR data_conclusao IS NOT NULL),
    CHECK ((tipo = 'PREVENTIVA' AND id_plano IS NOT NULL) OR (tipo = 'CORRETIVA' AND id_plano IS NULL))
);
CREATE INDEX idx_ordem_servico_id_veiculo ON ordem_servico (id_veiculo);
CREATE INDEX idx_ordem_servico_id_plano ON ordem_servico (id_plano);
CREATE INDEX idx_ordem_servico_id_usuario_responsavel ON ordem_servico (id_usuario_responsavel);

CREATE TABLE peca (
    id_peca BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    descricao VARCHAR(150) NOT NULL,
    categoria VARCHAR(20) NOT NULL CHECK (categoria IN ('PECA','PNEU','LUBRIFICANTE','OUTRO')),
    quantidade_estoque INT NOT NULL,
    estoque_minimo INT NOT NULL,
    custo_unitario DECIMAL(10,2) NOT NULL,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE item_ordem_servico (
    id_item_os BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    quantidade INT NOT NULL,
    custo_unitario DECIMAL(10,2) NOT NULL,
    id_os BIGINT NOT NULL REFERENCES ordem_servico (id_os) ON DELETE RESTRICT,
    id_peca BIGINT NOT NULL REFERENCES peca (id_peca) ON DELETE RESTRICT
);
CREATE INDEX idx_item_ordem_servico_id_os ON item_ordem_servico (id_os);
CREATE INDEX idx_item_ordem_servico_id_peca ON item_ordem_servico (id_peca);

CREATE TABLE regra_jornada (
    id_regra_jornada BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    limite_horas_direcao_dia DECIMAL(4,2) NOT NULL,
    limite_horas_jornada_dia DECIMAL(4,2) NOT NULL,
    descanso_minimo_horas DECIMAL(4,2) NOT NULL,
    vigencia_inicio DATE NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE motorista (
    id_motorista BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    nome VARCHAR(100) NOT NULL,
    cpf VARCHAR(11) NOT NULL UNIQUE CHECK (cpf ~ '^[0-9]{11}$'),
    telefone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    tipo_vinculo VARCHAR(20) NOT NULL CHECK (tipo_vinculo IN ('PROPRIO','TERCEIRIZADO')),
    empresa_terceirizada VARCHAR(150),
    status VARCHAR(20) NOT NULL CHECK (status IN ('APTO','INAPTO')),
    motivo_inaptidao VARCHAR(255),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    data_cadastro TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    id_regra_jornada BIGINT NOT NULL REFERENCES regra_jornada (id_regra_jornada) ON DELETE RESTRICT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CHECK (tipo_vinculo <> 'TERCEIRIZADO' OR empresa_terceirizada IS NOT NULL),
    CHECK ((status = 'INAPTO' AND motivo_inaptidao IS NOT NULL AND length(trim(motivo_inaptidao)) > 0)
        OR (status = 'APTO' AND motivo_inaptidao IS NULL))
);
CREATE INDEX idx_motorista_id_usuario ON motorista (id_usuario);
CREATE INDEX idx_motorista_id_regra_jornada ON motorista (id_regra_jornada);

CREATE TABLE documento_motorista (
    id_documento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('CNH','EXAME_TOXICOLOGICO')),
    numero VARCHAR(30) NOT NULL,
    categoria VARCHAR(3) CHECK (categoria IN ('A','B','C','D','E')),
    data_emissao DATE NOT NULL DEFAULT CURRENT_DATE,
    data_validade DATE NOT NULL,
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('VALIDO','VENCIDO')),
    id_motorista BIGINT NOT NULL REFERENCES motorista (id_motorista) ON DELETE RESTRICT,
    CHECK (tipo <> 'CNH' OR categoria IS NOT NULL)
);
CREATE INDEX idx_documento_motorista_id_motorista ON documento_motorista (id_motorista);
