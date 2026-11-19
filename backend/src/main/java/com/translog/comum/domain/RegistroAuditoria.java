package com.translog.comum.domain;

import java.util.Map;

/**
 * Pedido de registro na trilha de auditoria. {@code idUsuario} é opcional: quando nulo, usa o
 * usuário autenticado na requisição.
 */
public record RegistroAuditoria(
        String entidade,
        Long idRegistro,
        OperacaoAuditoria operacao,
        Map<String, Object> valoresAnteriores,
        Map<String, Object> valoresNovos,
        Long idUsuario) {

    public RegistroAuditoria {
        valoresAnteriores = valoresAnteriores == null ? Map.of() : valoresAnteriores;
        valoresNovos = valoresNovos == null ? Map.of() : valoresNovos;
    }
}
