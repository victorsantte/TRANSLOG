package com.translog.comercial.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.domain.CalculadoraDeFrete;
import com.translog.comercial.domain.ClienteEmbarcador;
import com.translog.comercial.domain.ContratoCliente;
import com.translog.comercial.domain.EntradaFrete;
import com.translog.comercial.domain.ResultadoFrete;
import com.translog.comercial.domain.TabelaFrete;
import com.translog.comercial.infrastructure.ClienteRepository;
import com.translog.comercial.infrastructure.ContratoRepository;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;

@Service
@Transactional(readOnly = true)
public class ConsultaContratosFaturamento implements ContratosParaFaturamento {

    private final ClienteRepository clientes;
    private final ContratoRepository contratos;

    public ConsultaContratosFaturamento(ClienteRepository clientes, ContratoRepository contratos) {
        this.clientes = clientes;
        this.contratos = contratos;
    }

    @Override
    public FreteCalculado calcularFrete(Long idCliente, String ufOrigem, String ufDestino, BigDecimal pesoKg,
            BigDecimal distanciaKm, BigDecimal valorMercadoria, LocalDate data) {
        ClienteEmbarcador cliente = clientes.findById(idCliente)
                .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
        var tabelas = cliente.tabelasVigentes(data);
        ResultadoFrete frete = CalculadoraDeFrete.calcular(tabelas,
                new EntradaFrete(ufOrigem, ufDestino, pesoKg, distanciaKm, valorMercadoria, data));
        Long idTabela = tabelas.stream()
                .filter(t -> t.getRegras().stream().anyMatch(r -> r.getId().equals(frete.idRegra())))
                .map(TabelaFrete::getId).findFirst().orElseThrow();
        return new FreteCalculado(frete.total(), idTabela);
    }

    @Override
    public Optional<FreteCalculado> simularFrete(Long idCliente, String ufOrigem, String ufDestino,
            BigDecimal pesoKg, BigDecimal distanciaKm, BigDecimal valorMercadoria, LocalDate data) {
        try {
            return Optional.of(calcularFrete(idCliente, ufOrigem, ufDestino, pesoKg, distanciaKm, valorMercadoria,
                    data));
        } catch (RegraDeNegocioException semRegra) {
            return Optional.empty();
        }
    }

    @Override
    public BigDecimal percentualMultaAtraso(Long idCliente, LocalDate data) {
        return contratos.findByClienteIdOrderByDataInicioDesc(idCliente).stream().filter(c -> c.vigenteEm(data))
                .findFirst().map(ContratoCliente::getPercentualMultaAtraso).orElseThrow(
                        () -> new RegraDeNegocioException("O cliente não tem contrato vigente em " + data));
    }
}
