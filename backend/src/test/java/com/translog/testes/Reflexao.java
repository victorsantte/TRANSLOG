package com.translog.testes;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Utilitários de teste para entidades sem banco: define campos (ex.: id) e exercita os getters. */
public final class Reflexao {

    public static void definir(Object alvo, String campo, Object valor) {
        try {
            Field f = alvo.getClass().getDeclaredField(campo);
            f.setAccessible(true);
            f.set(alvo, valor);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Invoca todos os getters públicos sem argumentos (cobre o código trivial das entidades). */
    public static void invocarGetters(Object alvo) {
        for (Method m : alvo.getClass().getMethods()) {
            boolean getter = m.getParameterCount() == 0 && !Modifier.isStatic(m.getModifiers())
                    && m.getDeclaringClass() != Object.class
                    && (m.getName().startsWith("get") || m.getName().startsWith("is"));
            if (getter) {
                try {
                    m.invoke(alvo);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(m.getName(), e);
                }
            }
        }
    }

    /** Instancia pelo construtor sem argumentos (protegido), como o JPA faz. */
    public static <T> T instanciarVazio(Class<T> tipo) {
        try {
            var c = tipo.getDeclaredConstructor();
            c.setAccessible(true);
            return c.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(tipo.getName(), e);
        }
    }

    private Reflexao() {
    }
}
