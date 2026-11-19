package com.translog.iam.infrastructure;

import java.time.Clock;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.translog.iam.domain.Perfis;
import com.translog.iam.domain.Setor;
import com.translog.iam.domain.Usuario;

/**
 * Cria o primeiro administrador quando o banco não tem usuários e as propriedades
 * translog.bootstrap.admin-email e admin-senha estão definidas (sem elas, não faz nada).
 */
@Component
public class CriadorDoAdministrador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CriadorDoAdministrador.class);

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfis;
    private final SetorRepository setores;
    private final PasswordEncoder encoder;
    private final Clock relogio;
    private final String email;
    private final String senha;

    public CriadorDoAdministrador(UsuarioRepository usuarios, PerfilRepository perfis, SetorRepository setores,
            PasswordEncoder encoder, Clock relogio, @Value("${translog.bootstrap.admin-email:}") String email,
            @Value("${translog.bootstrap.admin-senha:}") String senha) {
        this.usuarios = usuarios;
        this.perfis = perfis;
        this.setores = setores;
        this.encoder = encoder;
        this.relogio = relogio;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.isBlank() || usuarios.count() > 0) {
            return;
        }
        Setor setor = setores.findByNome("Administração")
                .orElseGet(() -> setores.save(new Setor("Administração", "Administração do sistema")));
        usuarios.save(Usuario.novo("Administrador", email, "00000000000", encoder.encode(senha),
                perfis.findByNome(Perfis.ADMINISTRACAO).orElseThrow(), setor, Set.of(), relogio.instant()));
        log.info("Administrador inicial criado: {}", email);
    }
}
