package com.translog.frota.application;

import java.time.LocalDate;
import java.util.List;

import com.translog.frota.domain.TipoDocumentoVeiculo;

/** Porta de consulta da documentação do veículo. Nesta versão só existe a implementação simulada. */
public interface ConsultaDocumentosVeiculo {

    record DocumentoConsultado(TipoDocumentoVeiculo tipo, int exercicio, LocalDate vencimento) {
    }

    List<DocumentoConsultado> consultar(String placa, String renavam);
}
