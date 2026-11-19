package com.translog.notificacoes.application;

/** Mensagem publicada na fila depois do commit (NF-03). */
public record MensagemDeEvento(String tipo, String entidade, long id, String titulo, String mensagem) {
}
