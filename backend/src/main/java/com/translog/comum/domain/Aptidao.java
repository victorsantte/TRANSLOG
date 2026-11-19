package com.translog.comum.domain;

import java.util.List;

/** Resultado de uma verificação de aptidão (veículo ou motorista): apto, ou inapto com os motivos. */
public record Aptidao(boolean apto, List<String> motivos) {

    public Aptidao {
        motivos = List.copyOf(motivos);
    }

    public static Aptidao de(List<String> motivos) {
        return new Aptidao(motivos.isEmpty(), motivos);
    }

    public String mensagem() {
        return String.join("; ", motivos);
    }
}
