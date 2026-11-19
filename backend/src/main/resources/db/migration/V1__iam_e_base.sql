-- Contexto IAM e tabelas-base (perfil, usuario, municipio, endereco, transportadora, arquivo, auditoria).

CREATE TABLE perfil (
    id_perfil BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(50) NOT NULL UNIQUE,
    descricao VARCHAR(150) NOT NULL
);

CREATE TABLE setor (
    id_setor BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(60) NOT NULL UNIQUE,
    descricao VARCHAR(150) NOT NULL
);

CREATE TABLE permissao (
    id_permissao BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(60) NOT NULL UNIQUE,
    descricao VARCHAR(150) NOT NULL
);

CREATE TABLE perfil_permissao (
    id_perfil BIGINT NOT NULL REFERENCES perfil (id_perfil) ON DELETE RESTRICT,
    id_permissao BIGINT NOT NULL REFERENCES permissao (id_permissao) ON DELETE RESTRICT,
    PRIMARY KEY (id_perfil, id_permissao)
);
CREATE INDEX idx_perfil_permissao_id_permissao ON perfil_permissao (id_permissao);

CREATE TABLE usuario (
    id_usuario BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE CHECK (email = lower(email)),
    telefone VARCHAR(20) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    data_criacao TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_perfil BIGINT NOT NULL REFERENCES perfil (id_perfil) ON DELETE RESTRICT,
    id_setor BIGINT NOT NULL REFERENCES setor (id_setor) ON DELETE RESTRICT
);
CREATE INDEX idx_usuario_id_perfil ON usuario (id_perfil);
CREATE INDEX idx_usuario_id_setor ON usuario (id_setor);

CREATE TABLE token_redefinicao_senha (
    id_token BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo_hash VARCHAR(255) NOT NULL,
    data_expiracao TIMESTAMPTZ NOT NULL,
    utilizado BOOLEAN NOT NULL DEFAULT FALSE,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT
);
CREATE INDEX idx_token_redefinicao_senha_id_usuario ON token_redefinicao_senha (id_usuario);

CREATE TABLE municipio (
    codigo_ibge CHAR(7) PRIMARY KEY,
    nome VARCHAR(80) NOT NULL,
    uf CHAR(2) NOT NULL
);

CREATE TABLE endereco (
    id_endereco BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    logradouro VARCHAR(150) NOT NULL,
    numero VARCHAR(10) NOT NULL,
    complemento VARCHAR(60) NOT NULL,
    bairro VARCHAR(80) NOT NULL,
    cidade VARCHAR(80) NOT NULL,
    uf CHAR(2) NOT NULL,
    cep VARCHAR(8) NOT NULL CHECK (cep ~ '^[0-9]{8}$'),
    latitude DECIMAL(9,6) NOT NULL,
    longitude DECIMAL(9,6) NOT NULL,
    codigo_ibge CHAR(7) NOT NULL REFERENCES municipio (codigo_ibge) ON DELETE RESTRICT
);
CREATE INDEX idx_endereco_codigo_ibge ON endereco (codigo_ibge);

CREATE TABLE transportadora (
    id_transportadora BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    razao_social VARCHAR(150) NOT NULL,
    cnpj_raiz CHAR(8) NOT NULL UNIQUE CHECK (cnpj_raiz ~ '^[0-9A-Z]{8}$'),
    rntrc VARCHAR(8),
    ativa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE estabelecimento (
    id_estabelecimento BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_transportadora BIGINT NOT NULL REFERENCES transportadora (id_transportadora) ON DELETE RESTRICT,
    tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('MATRIZ','FILIAL')),
    nome VARCHAR(100) NOT NULL,
    cnpj CHAR(14) NOT NULL UNIQUE CHECK (cnpj ~ '^[0-9A-Z]{12}[0-9]{2}$'),
    inscricao_estadual VARCHAR(20),
    id_endereco BIGINT NOT NULL REFERENCES endereco (id_endereco) ON DELETE RESTRICT,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX idx_estabelecimento_id_transportadora ON estabelecimento (id_transportadora);
CREATE INDEX idx_estabelecimento_id_endereco ON estabelecimento (id_endereco);

CREATE TABLE usuario_estabelecimento (
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    id_estabelecimento BIGINT NOT NULL REFERENCES estabelecimento (id_estabelecimento) ON DELETE RESTRICT,
    PRIMARY KEY (id_usuario, id_estabelecimento)
);
CREATE INDEX idx_usuario_estabelecimento_id_estabelecimento ON usuario_estabelecimento (id_estabelecimento);

CREATE TABLE arquivo (
    id_arquivo BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    chave_armazenamento VARCHAR(255) NOT NULL UNIQUE,
    nome_original VARCHAR(255) NOT NULL,
    tipo_mime VARCHAR(100) NOT NULL,
    tamanho_bytes BIGINT NOT NULL CHECK (tamanho_bytes > 0),
    sha256 CHAR(64) NOT NULL,
    enviado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario_envio BIGINT REFERENCES usuario (id_usuario) ON DELETE RESTRICT
);
CREATE INDEX idx_arquivo_id_usuario_envio ON arquivo (id_usuario_envio);

-- Auditoria (RN-17): particionada por mes em data_registro e imutavel.
CREATE TABLE log_auditoria (
    id_log BIGINT GENERATED ALWAYS AS IDENTITY,
    entidade VARCHAR(60) NOT NULL,
    id_registro BIGINT NOT NULL,
    operacao VARCHAR(20) NOT NULL,
    valores_anteriores JSONB NOT NULL DEFAULT '{}',
    valores_novos JSONB NOT NULL DEFAULT '{}',
    ip_origem VARCHAR(45) NOT NULL,
    data_registro TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    PRIMARY KEY (id_log, data_registro)
) PARTITION BY RANGE (data_registro);
CREATE INDEX idx_log_auditoria_id_usuario ON log_auditoria (id_usuario);
CREATE INDEX idx_log_auditoria_entidade_registro ON log_auditoria (entidade, id_registro);

CREATE FUNCTION fn_log_auditoria_imutavel() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'log_auditoria e imutavel (RN-17): % nao permitido', TG_OP;
END;
$$;

-- Trigger de linha na tabela pai e propagado automaticamente as particoes.
CREATE TRIGGER trg_log_auditoria_imutavel
    BEFORE UPDATE OR DELETE ON log_auditoria
    FOR EACH ROW EXECUTE FUNCTION fn_log_auditoria_imutavel();

CREATE TRIGGER trg_log_auditoria_sem_truncate
    BEFORE TRUNCATE ON log_auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION fn_log_auditoria_imutavel();

-- 12 particoes mensais (2026-11 a 2027-10, limites em UTC) e particao DEFAULT.
-- Nao ha rotina automatica: novas particoes devem ser criadas manualmente
-- (com o trigger de TRUNCATE, que nao e propagado automaticamente).
DO $$
DECLARE
    inicio DATE;
    fim DATE;
    nome TEXT;
BEGIN
    FOR i IN 0..11 LOOP
        inicio := DATE '2026-11-01' + make_interval(months => i);
        fim := inicio + INTERVAL '1 month';
        nome := 'log_auditoria_' || to_char(inicio, 'YYYY_MM');
        EXECUTE format(
            'CREATE TABLE %I PARTITION OF log_auditoria FOR VALUES FROM (%L) TO (%L)',
            nome, inicio || ' 00:00:00+00', fim || ' 00:00:00+00');
        EXECUTE format(
            'CREATE TRIGGER trg_log_auditoria_sem_truncate BEFORE TRUNCATE ON %I
             FOR EACH STATEMENT EXECUTE FUNCTION fn_log_auditoria_imutavel()', nome);
    END LOOP;
END;
$$;

CREATE TABLE log_auditoria_default PARTITION OF log_auditoria DEFAULT;
CREATE TRIGGER trg_log_auditoria_sem_truncate
    BEFORE TRUNCATE ON log_auditoria_default
    FOR EACH STATEMENT EXECUTE FUNCTION fn_log_auditoria_imutavel();
