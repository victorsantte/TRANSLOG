package com.translog.rastreabilidade.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.motoristas.application.MotoristaDaViagem;
import com.translog.rastreabilidade.domain.PosicaoViagem;
import com.translog.rastreabilidade.infrastructure.mongo.PosicaoViagemRepository;
import com.translog.viagens.application.ViagensParaRastreabilidade;
import com.translog.viagens.application.ViagensParaRastreabilidade.ViagemRef;

/**
 * Trilha de posições do GPS do motorista (RF-20), em MongoDB por ser escrita em alta frequência.
 * Sem transação gerenciada: o documento é único e a escrita é uma só.
 */
@Service
public class TrilhaGpsService {

    private final PosicaoViagemRepository posicoes;
    private final ViagensParaRastreabilidade viagens;
    private final AcessoDoMotorista acesso;
    private final MotoristaDaViagem motoristas;
    private final Clock relogio;

    public TrilhaGpsService(PosicaoViagemRepository posicoes, ViagensParaRastreabilidade viagens,
            AcessoDoMotorista acesso, MotoristaDaViagem motoristas, Clock relogio) {
        this.posicoes = posicoes;
        this.viagens = viagens;
        this.acesso = acesso;
        this.motoristas = motoristas;
        this.relogio = relogio;
    }

    /** Grava a leitura enviada pelo próprio motorista autenticado; o instante de recebimento vem do relógio. */
    public PosicaoViagem registrarPosicao(UUID idViagem, double latitude, double longitude, Instant capturadoEm) {
        ViagemRef viagem = viagemDa(idViagem);
        Long idMotorista = acesso.exigirMotoristaDoUsuario();
        UUID motoristaPublicId = motoristas.resumo(idMotorista).publicId();
        return posicoes.save(new PosicaoViagem(viagem.publicId(), motoristaPublicId, latitude, longitude,
                capturadoEm, relogio.instant()));
    }

    /** Posições da viagem em ordem cronológica; viagem sem posições (ou inexistente) devolve lista vazia. */
    public List<PosicaoViagem> trilha(UUID idViagem) {
        acesso.exigirViagemPropria(viagens.porPublicId(idViagem));
        return posicoes.findByIdViagemOrderByCapturadoEmAsc(idViagem);
    }

    private ViagemRef viagemDa(UUID idViagem) {
        Optional<ViagemRef> viagem = viagens.porPublicId(idViagem);
        acesso.exigirViagemPropria(viagem);
        return viagem.orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
    }
}
