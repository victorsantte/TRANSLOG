package com.translog.frota.application;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.frota.domain.AptidaoDoVeiculo;
import com.translog.frota.domain.OrdemServico;
import com.translog.frota.domain.StatusOrdemServico;
import com.translog.frota.domain.Veiculo;
import com.translog.frota.infrastructure.OrdemServicoRepository;
import com.translog.frota.infrastructure.VeiculoRepository;

@Service
@Transactional(readOnly = true)
public class AptidaoVeiculoService implements VeiculoAptoParaViagem {

    static final List<StatusOrdemServico> ABERTAS = List.of(StatusOrdemServico.ABERTA,
            StatusOrdemServico.EM_ANDAMENTO);

    private final VeiculoRepository veiculos;
    private final OrdemServicoRepository ordens;
    private final Clock relogio;

    public AptidaoVeiculoService(VeiculoRepository veiculos, OrdemServicoRepository ordens, Clock relogio) {
        this.veiculos = veiculos;
        this.ordens = ordens;
        this.relogio = relogio;
    }

    @Override
    public Aptidao avaliar(Long idVeiculo) {
        Veiculo veiculo = veiculos.findById(idVeiculo)
                .orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado"));
        return avaliar(veiculo);
    }

    Aptidao avaliar(Veiculo veiculo) {
        return AptidaoDoVeiculo.avaliar(veiculo, ordensAbertas(veiculo.getId()), LocalDate.now(relogio));
    }

    List<OrdemServico> ordensAbertas(Long idVeiculo) {
        return ordens.findByVeiculoIdAndStatusIn(idVeiculo, ABERTAS);
    }

    @Override
    public Long idPorPublicId(UUID publicId) {
        return veiculos.findByPublicId(publicId).map(Veiculo::getId)
                .orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado"));
    }
}
