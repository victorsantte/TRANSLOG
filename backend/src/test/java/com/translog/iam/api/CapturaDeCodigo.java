package com.translog.iam.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.translog.iam.application.EnviadorDeCodigo;

/** Substitui o "envio" em log por uma captura em memória, para o teste ler o código de redefinição. */
@TestConfiguration(proxyBeanMethods = false)
public class CapturaDeCodigo {

    static final Map<String, String> CODIGOS = new ConcurrentHashMap<>();

    @Bean
    @Primary
    EnviadorDeCodigo enviadorCapturando() {
        return CODIGOS::put;
    }
}
