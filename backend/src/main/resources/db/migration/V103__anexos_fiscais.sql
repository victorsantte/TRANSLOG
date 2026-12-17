ALTER TABLE arquivo ADD COLUMN conteudo_fiscal BYTEA,
    ADD COLUMN id_viagem_pdf BIGINT REFERENCES viagem(id_viagem);
CREATE INDEX idx_arquivo_viagem_pdf ON arquivo(id_viagem_pdf) WHERE id_viagem_pdf IS NOT NULL;
