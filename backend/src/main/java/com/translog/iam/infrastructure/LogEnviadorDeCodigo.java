package com.translog.iam.infrastructure;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.translog.iam.application.EnviadorDeCodigo;

/** "Envio" apenas em log: não há SMTP nesta versão. */
@Component
public class LogEnviadorDeCodigo implements EnviadorDeCodigo {

    private static final Logger log = LoggerFactory.getLogger(LogEnviadorDeCodigo.class);

    @Override
    public void enviar(String email, String codigo) {
        log.info("Código de redefinição de senha para {}: {}", email, codigo);
    }
}
