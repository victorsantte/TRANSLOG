package com.translog.motoristas.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.motoristas.domain.AptidaoDoMotorista;
import com.translog.motoristas.domain.CalculoDeJornada;
import com.translog.motoristas.domain.EscalaDescanso;
import com.translog.motoristas.domain.Motorista;
import com.translog.motoristas.domain.RegistroJornada;
import com.translog.motoristas.domain.SituacaoJornada;
import com.translog.motoristas.infrastructure.EscalaDescansoRepository;
import com.translog.motoristas.infrastructure.MotoristaRepository;
import com.translog.motoristas.infrastructure.RegistroJornadaRepository;

@Service
@Transactional(readOnly = true)
public class AptidaoMotoristaService implements MotoristaAptoParaViagem {

    private final MotoristaRepository motoristas;
    private final RegistroJornadaRepository registros;
    private final EscalaDescansoRepository escalas;
    private final Clock relogio;

    public AptidaoMotoristaService(MotoristaRepository motoristas, RegistroJornadaRepository registros,
            EscalaDescansoRepository escalas, Clock relogio) {
        this.motoristas = motoristas;
        this.registros = registros;
        this.escalas = escalas;
        this.relogio = relogio;
    }

    @Override
    public Aptidao avaliar(Long idMotorista) {
        Motorista motorista = motoristas.findById(idMotorista)
                .orElseThrow(() -> new NaoEncontradoException("Motorista não encontrado"));
        return avaliar(motorista);
    }

    Aptidao avaliar(Motorista motorista) {
        Instant agora = relogio.instant();
        return AptidaoDoMotorista.avaliar(motorista, registrosRecentes(motorista, agora),
                escalasRecentes(motorista, agora), agora);
    }

    SituacaoJornada situacao(Motorista motorista) {
        Instant agora = relogio.instant();
        return CalculoDeJornada.calcular(motorista.getRegraJornada(), registrosRecentes(motorista, agora),
                escalasRecentes(motorista, agora), agora);
    }

    @Override
    public Long idPorPublicId(UUID publicId) {
        return motoristas.findByPublicId(publicId).map(Motorista::getId)
                .orElseThrow(() -> new NaoEncontradoException("Motorista não encontrado"));
    }

    private List<RegistroJornada> registrosRecentes(Motorista motorista, Instant agora) {
        return registros.findByMotoristaIdAndDataInicioGreaterThanEqual(motorista.getId(),
                agora.minus(CalculoDeJornada.JANELA));
    }

    private List<EscalaDescanso> escalasRecentes(Motorista motorista, Instant agora) {
        return escalas.findByMotoristaIdAndDataInicioDescansoGreaterThanEqual(motorista.getId(),
                agora.minus(CalculoDeJornada.JANELA.multipliedBy(2)));
    }
}
