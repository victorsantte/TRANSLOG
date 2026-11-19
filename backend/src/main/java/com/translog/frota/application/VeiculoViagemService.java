package com.translog.frota.application;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.frota.domain.Veiculo;
import com.translog.frota.infrastructure.VeiculoRepository;

@Service
@Transactional
public class VeiculoViagemService implements VeiculoDaViagem {

    private final VeiculoRepository veiculos;
    private final Auditor auditor;
    private final Clock relogio;

    public VeiculoViagemService(VeiculoRepository veiculos, Auditor auditor, Clock relogio) {
        this.veiculos = veiculos;
        this.auditor = auditor;
        this.relogio = relogio;
    }

    @Override
    @Transactional(readOnly = true)
    public Capacidade capacidade(Long idVeiculo) {
        Veiculo veiculo = buscar(idVeiculo);
        return new Capacidade(veiculo.getCapacidadeMaxKg(), veiculo.getCapacidadeMaxM3());
    }

    @Override
    @Transactional(readOnly = true)
    public Resumo resumo(Long idVeiculo) {
        Veiculo veiculo = buscar(idVeiculo);
        return new Resumo(veiculo.getPublicId(), veiculo.getPlaca());
    }

    @Override
    public void iniciarViagem(Long idVeiculo) {
        Veiculo veiculo = buscar(idVeiculo);
        var antes = veiculo.snapshot();
        veiculo.iniciarViagem();
        auditar(veiculo, antes);
    }

    @Override
    public void concluirViagem(Long idVeiculo, int kmPercorridos) {
        Veiculo veiculo = buscar(idVeiculo);
        var antes = veiculo.snapshot();
        veiculo.concluirViagem(kmPercorridos);
        veiculo.recalcularPlanos(LocalDate.now(relogio));
        auditar(veiculo, antes);
    }

    private Veiculo buscar(Long id) {
        return veiculos.findById(id).orElseThrow(() -> new NaoEncontradoException("Veículo não encontrado"));
    }

    private void auditar(Veiculo veiculo, Map<String, Object> antes) {
        veiculos.flush();
        auditor.registrar(new RegistroAuditoria("veiculo", veiculo.getId(), OperacaoAuditoria.UPDATE, antes,
                veiculo.snapshot(), null));
    }
}
