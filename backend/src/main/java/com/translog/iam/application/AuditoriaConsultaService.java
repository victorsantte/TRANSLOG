package com.translog.iam.application;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.iam.infrastructure.LogAuditoriaRepository;
import com.translog.iam.infrastructure.LogAuditoriaRepository.Filtro;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Consulta somente leitura da trilha de auditoria. */
@Service
public class AuditoriaConsultaService {

    public record LogAuditoriaView(Long id, String entidade, Long idRegistro, String operacao,
            JsonNode valoresAnteriores, JsonNode valoresNovos, String ipOrigem, Instant dataRegistro,
            Long idUsuario) {
    }

    private final LogAuditoriaRepository repositorio;
    private final JsonMapper json;

    public AuditoriaConsultaService(LogAuditoriaRepository repositorio, JsonMapper json) {
        this.repositorio = repositorio;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public Page<LogAuditoriaView> consultar(String entidade, Long idRegistro, Long idUsuario, Instant de,
            Instant ate, Pageable pageable) {
        return repositorio.consultar(new Filtro(entidade, idRegistro, idUsuario, de, ate), pageable)
                .map(l -> new LogAuditoriaView(l.id(), l.entidade(), l.idRegistro(), l.operacao(),
                        json.readTree(l.valoresAnteriores()), json.readTree(l.valoresNovos()), l.ipOrigem(),
                        l.dataRegistro(), l.idUsuario()));
    }
}
