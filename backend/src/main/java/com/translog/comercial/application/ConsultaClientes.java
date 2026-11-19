package com.translog.comercial.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.infrastructure.ClienteRepository;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;

/** Consulta de clientes para outros contextos (que não acessam o repositório do comercial). */
@Service
@Transactional(readOnly = true)
public class ConsultaClientes {

    private final ClienteRepository clientes;

    public ConsultaClientes(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    /** O pedido só pode ser registrado para um cliente existente e ativo. */
    public void exigirAtivo(Long idCliente) {
        var cliente = clientes.findById(idCliente).orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
        if (!cliente.isAtivo()) {
            throw new RegraDeNegocioException("O cliente está inativo");
        }
    }
}
