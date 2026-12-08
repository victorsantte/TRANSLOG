package com.translog.rastreabilidade.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.translog.comum.domain.AcessoNegadoException;
import com.translog.motoristas.application.MotoristaDaViagem;
import com.translog.motoristas.application.MotoristaDaViagem.Resumo;
import com.translog.rastreabilidade.domain.PosicaoViagem;
import com.translog.rastreabilidade.infrastructure.mongo.PosicaoViagemRepository;
import com.translog.viagens.application.ViagensParaRastreabilidade;
import com.translog.viagens.application.ViagensParaRastreabilidade.ViagemRef;

@ExtendWith(MockitoExtension.class)
class TrilhaGpsServiceTest {

    private static final UUID VIAGEM = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MOTORISTA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant CAPTURADO = Instant.parse("2026-12-07T12:00:00Z");
    private static final Instant RECEBIDO = Instant.parse("2026-12-07T12:00:03Z");

    @Mock
    private PosicaoViagemRepository posicoes;

    @Mock
    private ViagensParaRastreabilidade viagens;

    @Mock
    private AcessoDoMotorista acesso;

    @Mock
    private MotoristaDaViagem motoristas;

    private TrilhaGpsService trilha;

    @BeforeEach
    void setUp() {
        Clock relogio = Clock.fixed(RECEBIDO, ZoneOffset.UTC);
        trilha = new TrilhaGpsService(posicoes, viagens, acesso, motoristas, relogio);
    }

    private static ViagemRef viagem(Long idMotorista) {
        return new ViagemRef(7L, VIAGEM, "V-2026-0007", "EM_ROTA", idMotorista);
    }

    @Test
    @DisplayName("registra a posição com o motorista do usuário autenticado e o instante do relógio")
    void registraPosicaoDoProprioMotorista() {
        when(viagens.porPublicId(VIAGEM)).thenReturn(Optional.of(viagem(1L)));
        when(acesso.exigirMotoristaDoUsuario()).thenReturn(1L);
        when(motoristas.resumo(1L)).thenReturn(new Resumo(MOTORISTA, "João da Silva"));
        when(posicoes.save(any(PosicaoViagem.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        PosicaoViagem salva = trilha.registrarPosicao(VIAGEM, -8.047562, -34.877, CAPTURADO);

        ArgumentCaptor<PosicaoViagem> capturada = ArgumentCaptor.forClass(PosicaoViagem.class);
        verify(posicoes).save(capturada.capture());
        PosicaoViagem posicao = capturada.getValue();
        assertThat(posicao.getIdViagem()).isEqualTo(VIAGEM);
        assertThat(posicao.getIdMotorista()).isEqualTo(MOTORISTA);
        assertThat(posicao.getLatitude()).isEqualTo(-8.047562);
        assertThat(posicao.getLongitude()).isEqualTo(-34.877);
        assertThat(posicao.getCapturadoEm()).isEqualTo(CAPTURADO);
        assertThat(posicao.getRecebidoEm()).isEqualTo(RECEBIDO);
        assertThat(salva).isSameAs(posicao);
        verify(acesso).exigirViagemPropria(Optional.of(viagem(1L)));
    }

    @Test
    @DisplayName("recusa registrar posição em viagem de outro motorista, sem tocar no repositório")
    void recusaViagemDeOutroMotorista() {
        when(viagens.porPublicId(VIAGEM)).thenReturn(Optional.of(viagem(2L)));
        doThrow(new AcessoNegadoException("O motorista só acessa os próprios pedidos em viagem"))
                .when(acesso).exigirViagemPropria(any());

        assertThatThrownBy(() -> trilha.registrarPosicao(VIAGEM, -8.0, -34.8, CAPTURADO))
                .isInstanceOf(AcessoNegadoException.class)
                .hasMessage("O motorista só acessa os próprios pedidos em viagem");
        verify(posicoes, never()).save(any(PosicaoViagem.class));
    }

    @Test
    @DisplayName("a trilha delega ao repositório na ordem cronológica")
    void trilhaDelegaAoRepositorio() {
        PosicaoViagem primeira = new PosicaoViagem(VIAGEM, MOTORISTA, -8.0, -34.8, CAPTURADO, RECEBIDO);
        PosicaoViagem segunda = new PosicaoViagem(VIAGEM, MOTORISTA, -8.1, -34.9,
                CAPTURADO.plusSeconds(60), RECEBIDO.plusSeconds(60));
        when(viagens.porPublicId(VIAGEM)).thenReturn(Optional.of(viagem(1L)));
        when(posicoes.findByIdViagemOrderByCapturadoEmAsc(VIAGEM)).thenReturn(List.of(primeira, segunda));

        List<PosicaoViagem> lidas = trilha.trilha(VIAGEM);

        assertThat(lidas).containsExactly(primeira, segunda);
        verify(posicoes).findByIdViagemOrderByCapturadoEmAsc(VIAGEM);
        verify(acesso).exigirViagemPropria(Optional.of(viagem(1L)));
    }

    @Test
    @DisplayName("viagem inexistente ou sem posições devolve lista vazia, não exceção")
    void trilhaDeViagemInexistenteEhVazia() {
        when(viagens.porPublicId(VIAGEM)).thenReturn(Optional.empty());
        when(posicoes.findByIdViagemOrderByCapturadoEmAsc(VIAGEM)).thenReturn(List.of());

        assertThat(trilha.trilha(VIAGEM)).isEmpty();
        verify(posicoes).findByIdViagemOrderByCapturadoEmAsc(VIAGEM);
    }
}
