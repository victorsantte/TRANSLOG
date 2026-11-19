package com.translog.comercial.application;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.domain.ContratoCliente;
import com.translog.comercial.infrastructure.ContratoRepository;

@Service
@Transactional(readOnly = true)
public class ConsultaContratosSla implements ContratosParaSla {

    private final ContratoRepository contratos;

    public ConsultaContratosSla(ContratoRepository contratos) {
        this.contratos = contratos;
    }

    @Override
    public Optional<ContratoDeSla> vigenteDoCliente(Long idCliente, LocalDate data) {
        return contratos.findByClienteIdOrderByDataInicioDesc(idCliente).stream().filter(c -> c.vigenteEm(data))
                .findFirst().map(ConsultaContratosSla::resumir);
    }

    @Override
    public Optional<ContratoDeSla> porId(Long idContrato) {
        return contratos.findById(idContrato).map(ConsultaContratosSla::resumir);
    }

    private static ContratoDeSla resumir(ContratoCliente c) {
        return new ContratoDeSla(c.getId(), c.getPrazoSlaHoras(), c.getPercentualAlertaSla() == null
                ? ContratoCliente.PERCENTUAL_ALERTA_PADRAO : c.getPercentualAlertaSla());
    }
}
