package com.translog.frota.infrastructure;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.translog.frota.application.ConsultaDocumentosVeiculo;
import com.translog.frota.domain.TipoDocumentoVeiculo;

/**
 * Consulta SIMULADA (sem DETRAN): o último dígito do RENAVAM define o cenário. 0-4: documentos em dia; 5-7: vencem
 * em 15 dias (PENDENTE); 8-9: vencidos há 20 dias.
 */
@Component
public class SimuladoConsultaDocumentosVeiculo implements ConsultaDocumentosVeiculo {

    private final Clock relogio;

    public SimuladoConsultaDocumentosVeiculo(Clock relogio) {
        this.relogio = relogio;
    }

    @Override
    public List<DocumentoConsultado> consultar(String placa, String renavam) {
        LocalDate hoje = LocalDate.now(relogio);
        int ultimoDigito = renavam.charAt(renavam.length() - 1) - '0';
        LocalDate vencimento = ultimoDigito <= 4 ? hoje.plusDays(200)
                : ultimoDigito <= 7 ? hoje.plusDays(15) : hoje.minusDays(20);
        return List.of(new DocumentoConsultado(TipoDocumentoVeiculo.IPVA, hoje.getYear(), vencimento),
                new DocumentoConsultado(TipoDocumentoVeiculo.LICENCIAMENTO, hoje.getYear(), vencimento));
    }
}
