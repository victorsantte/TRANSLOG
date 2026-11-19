package com.translog.iam.domain;

import java.util.Set;
import java.util.TreeSet;

/** Regras de permissão efetiva por perfil. */
public final class PoliticaDePermissoes {

    /** O perfil Diretoria herda as permissões do perfil Financeiro. */
    public static Set<String> efetivas(String perfil, Set<String> proprias, Set<String> doFinanceiro) {
        Set<String> efetivas = new TreeSet<>(proprias);
        if (Perfis.DIRETORIA.equals(perfil)) {
            efetivas.addAll(doFinanceiro);
        }
        return efetivas;
    }

    private PoliticaDePermissoes() {
    }
}
