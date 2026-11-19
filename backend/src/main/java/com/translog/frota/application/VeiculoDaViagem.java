package com.translog.frota.application;

import java.math.BigDecimal;
import java.util.UUID;

/** Interface do contexto de frota para viagens: capacidade, identificação e mudança de status do veículo. */
public interface VeiculoDaViagem {

    record Capacidade(BigDecimal kg, BigDecimal m3) {
    }

    record Resumo(UUID publicId, String placa) {
    }

    Capacidade capacidade(Long idVeiculo);

    Resumo resumo(Long idVeiculo);

    /** Início da viagem: DISPONIVEL passa a EM_VIAGEM. */
    void iniciarViagem(Long idVeiculo);

    /** Fim da viagem: volta a DISPONIVEL, soma os km ao hodômetro e recalcula os planos de manutenção. */
    void concluirViagem(Long idVeiculo, int kmPercorridos);
}
