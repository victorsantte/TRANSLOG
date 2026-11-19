package com.translog.notificacoes.application;

import java.time.LocalDate;
import java.util.List;

/** Dados dos outros contextos usados pelo job diário e pelo dashboard. O notificações não abre esses repositórios. */
public interface FontesDeAlerta {

    record Documento(long id, String origem, String descricao, LocalDate vencimento) {
    }

    record Pendencia(long id, String origem, String descricao) {
    }

    List<Documento> documentos();

    List<Pendencia> manutencoes();

    List<Pendencia> pecasAbaixoDoMinimo();
}
