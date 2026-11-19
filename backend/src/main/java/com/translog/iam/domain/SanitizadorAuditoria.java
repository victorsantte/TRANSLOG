package com.translog.iam.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Remove dados sensíveis (senha, hash, token, CPF, CNH) dos snapshots antes de gravar na auditoria. */
public final class SanitizadorAuditoria {

    public static final String MASCARA = "[PROTEGIDO]";

    private static final List<String> TERMOS_SENSIVEIS = List.of("senha", "hash", "token", "cpf", "cnh");
    private static final Map<String, Set<String>> CAMPOS_POR_ENTIDADE = Map.of(
            "documento_motorista", Set.of("numero"));

    public static Map<String, Object> sanitizar(String entidade, Map<String, Object> valores) {
        Set<String> camposDaEntidade = CAMPOS_POR_ENTIDADE.getOrDefault(entidade, Set.of());
        Map<String, Object> limpo = new LinkedHashMap<>();
        valores.forEach((chave, valor) -> limpo.put(chave, sensivel(chave, camposDaEntidade)
                ? MASCARA
                : sanitizarValor(entidade, valor)));
        return limpo;
    }

    @SuppressWarnings("unchecked")
    private static Object sanitizarValor(String entidade, Object valor) {
        if (valor instanceof Map<?, ?> mapa) {
            return sanitizar(entidade, (Map<String, Object>) mapa);
        }
        return valor;
    }

    private static boolean sensivel(String chave, Set<String> camposDaEntidade) {
        String normalizada = chave.toLowerCase(Locale.ROOT);
        return camposDaEntidade.contains(normalizada)
                || TERMOS_SENSIVEIS.stream().anyMatch(normalizada::contains);
    }

    private SanitizadorAuditoria() {
    }
}
