package com.translog.iam.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.iam.domain.SanitizadorAuditoria;
import com.translog.iam.domain.UsuarioAutenticado;
import com.translog.iam.infrastructure.LogAuditoriaRepository;

import tools.jackson.databind.json.JsonMapper;

/** Grava na trilha de auditoria (RF-28), sempre sem dados sensíveis, na transação do chamador. */
@Service
public class AuditoriaService implements Auditor {

    private final LogAuditoriaRepository repositorio;
    private final UsuarioAtual usuarioAtual;
    private final JsonMapper json;

    public AuditoriaService(LogAuditoriaRepository repositorio, UsuarioAtual usuarioAtual, JsonMapper json) {
        this.repositorio = repositorio;
        this.usuarioAtual = usuarioAtual;
        this.json = json;
    }

    @Override
    @Transactional
    public void registrar(RegistroAuditoria registro) {
        Long idUsuario = registro.idUsuario() != null
                ? registro.idUsuario()
                : usuarioAtual.autenticado().map(UsuarioAutenticado::id)
                        .orElseThrow(() -> new IllegalStateException("Auditoria exige um usuário responsável"));
        repositorio.inserir(
                registro.entidade(),
                registro.idRegistro(),
                registro.operacao().name(),
                json.writeValueAsString(SanitizadorAuditoria.sanitizar(registro.entidade(), registro.valoresAnteriores())),
                json.writeValueAsString(SanitizadorAuditoria.sanitizar(registro.entidade(), registro.valoresNovos())),
                usuarioAtual.ipOrigem(),
                idUsuario);
    }
}
