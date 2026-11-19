package com.translog.motoristas.application;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.motoristas.domain.Motorista;
import com.translog.motoristas.infrastructure.MotoristaRepository;

@Service
@Transactional(readOnly = true)
public class MotoristaViagemService implements MotoristaDaViagem {

    private final MotoristaRepository motoristas;

    public MotoristaViagemService(MotoristaRepository motoristas) {
        this.motoristas = motoristas;
    }

    @Override
    public Resumo resumo(Long idMotorista) {
        Motorista motorista = motoristas.findById(idMotorista)
                .orElseThrow(() -> new NaoEncontradoException("Motorista não encontrado"));
        return new Resumo(motorista.getPublicId(), motorista.getNome());
    }

    @Override
    public Optional<Long> idPorUsuario(Long idUsuario) {
        return motoristas.findByIdUsuario(idUsuario).map(Motorista::getId);
    }
}
