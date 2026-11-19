package com.translog.rastreabilidade.application;

import java.util.Collection;
import java.util.Set;

/** Interface da rastreabilidade para o financeiro: pedidos concluídos depois do prazo de SLA (base da multa). */
public interface AtrasosDePedidos {

    Set<Long> atrasados(Collection<Long> idsPedidos);
}
