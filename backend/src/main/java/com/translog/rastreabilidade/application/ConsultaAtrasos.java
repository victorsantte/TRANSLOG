package com.translog.rastreabilidade.application;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.rastreabilidade.domain.SlaPedido;
import com.translog.rastreabilidade.infrastructure.SlaRepository;

@Service
@Transactional(readOnly = true)
public class ConsultaAtrasos implements AtrasosDePedidos {

    private final SlaRepository slas;

    public ConsultaAtrasos(SlaRepository slas) {
        this.slas = slas;
    }

    @Override
    public Set<Long> atrasados(Collection<Long> idsPedidos) {
        if (idsPedidos.isEmpty()) {
            return Set.of();
        }
        return slas.consultarPorPedidos(idsPedidos).stream().filter(SlaPedido::atrasada).map(SlaPedido::getIdPedido)
                .collect(Collectors.toSet());
    }
}
