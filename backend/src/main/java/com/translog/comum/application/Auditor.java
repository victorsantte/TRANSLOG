package com.translog.comum.application;

import com.translog.comum.domain.RegistroAuditoria;

/**
 * Porta única de auditoria (RF-28). Qualquer contexto chama {@link #registrar} dentro da mesma
 * transação da operação auditada. Dados sensíveis são removidos antes da gravação.
 */
public interface Auditor {

    void registrar(RegistroAuditoria registro);
}
