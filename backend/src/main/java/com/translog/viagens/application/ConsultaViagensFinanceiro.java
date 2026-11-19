package com.translog.viagens.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.frota.application.VeiculoDaViagem;
import com.translog.motoristas.application.MotoristaDaViagem;
import com.translog.viagens.domain.Viagem;
import com.translog.viagens.infrastructure.ViagemRepository;

@Service
@Transactional(readOnly = true)
public class ConsultaViagensFinanceiro implements ViagensParaFinanceiro {

    private final ViagemRepository viagens;
    private final VeiculoDaViagem veiculos;
    private final MotoristaDaViagem motoristas;

    public ConsultaViagensFinanceiro(ViagemRepository viagens, VeiculoDaViagem veiculos,
            MotoristaDaViagem motoristas) {
        this.viagens = viagens;
        this.veiculos = veiculos;
        this.motoristas = motoristas;
    }

    @Override
    public Optional<ViagemFinanceira> porPublicId(UUID publicId) {
        return viagens.findByPublicId(publicId).map(this::resumir);
    }

    @Override
    public Optional<ViagemFinanceira> porId(Long id) {
        return viagens.findById(id).map(this::resumir);
    }

    private ViagemFinanceira resumir(Viagem v) {
        return new ViagemFinanceira(v.getId(), v.getPublicId(), v.getCodigoViagem(), v.getStatus().name(),
                v.getDistanciaPrevistaKm(), v.getDataFimReal(), v.getIdUsuarioCriacao(),
                veiculos.resumo(v.getIdVeiculo()).placa(), motoristas.resumo(v.getIdMotorista()).nome(),
                v.idsPedidosAtivos().stream().sorted().toList());
    }
}
