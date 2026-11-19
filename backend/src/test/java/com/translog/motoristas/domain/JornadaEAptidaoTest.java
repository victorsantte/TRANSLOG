package com.translog.motoristas.domain;

import static com.translog.motoristas.domain.FixturesMotoristas.AGORA;
import static com.translog.motoristas.domain.FixturesMotoristas.HOJE;
import static com.translog.motoristas.domain.FixturesMotoristas.bd;
import static com.translog.motoristas.domain.FixturesMotoristas.cnh;
import static com.translog.motoristas.domain.FixturesMotoristas.direcao;
import static com.translog.motoristas.domain.FixturesMotoristas.exame;
import static com.translog.motoristas.domain.FixturesMotoristas.motorista;
import static com.translog.motoristas.domain.FixturesMotoristas.motoristaComDocumentosValidos;
import static com.translog.motoristas.domain.FixturesMotoristas.regra;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class JornadaEAptidaoTest {

    private static Aptidao avaliar(Motorista m, List<RegistroJornada> registros, List<EscalaDescanso> escalas) {
        return AptidaoDoMotorista.avaliar(m, registros, escalas, AGORA);
    }

    private static Instant antes(long horas) {
        return AGORA.minus(Duration.ofHours(horas));
    }

    @Test
    void registroDeDirecaoUsaHorasInformadasOuOIntervalo() {
        Motorista m = motorista();
        RegistroJornada informado = new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(5), antes(1), bd("3.5"), 1L);
        RegistroJornada porIntervalo = new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(5), antes(3), null, 1L);
        RegistroJornada emAberto = new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(2), null, null, 1L);
        assertThat(informado.horasDirecao(AGORA)).isEqualByComparingTo("3.5");
        assertThat(porIntervalo.horasDirecao(AGORA)).isEqualByComparingTo("2.00");
        assertThat(emAberto.horasDirecao(AGORA)).isEqualByComparingTo("2.00");
        assertThat(informado.horasJornada(AGORA)).isEqualByComparingTo("0");
        Reflexao.invocarGetters(informado);
    }

    @Test
    void registroDeJornadaContaOIntervaloEPausaNaoContaNada() {
        Motorista m = motorista();
        RegistroJornada jornada = new RegistroJornada(m, TipoRegistroJornada.JORNADA, antes(8), antes(2), null, 1L);
        RegistroJornada aberta = new RegistroJornada(m, TipoRegistroJornada.JORNADA, antes(3), null, null, 1L);
        RegistroJornada pausa = new RegistroJornada(m, TipoRegistroJornada.PAUSA, antes(2), antes(1), null, 1L);
        assertThat(jornada.horasJornada(AGORA)).isEqualByComparingTo("6.00");
        assertThat(aberta.horasJornada(AGORA)).isEqualByComparingTo("3.00");
        assertThat(jornada.horasDirecao(AGORA)).isEqualByComparingTo("0");
        assertThat(pausa.horasJornada(AGORA)).isEqualByComparingTo("0");
        assertThat(pausa.horasDirecao(AGORA)).isEqualByComparingTo("0");
    }

    @Test
    void registroValidaPeriodoEHoras() {
        Motorista m = motorista();
        assertThatThrownBy(() -> new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(1), antes(2), null, 1L))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(2), antes(1), bd("-1"), 1L))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("horas");
        assertThatThrownBy(() -> new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(2), antes(1), bd("24.01"), 1L))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThat(new RegistroJornada(m, TipoRegistroJornada.DIRECAO, antes(2), antes(1), bd("24"), 1L)
                .horasDirecao(AGORA)).isEqualByComparingTo("24");
    }

    @Test
    void descansoEncerradoLiberaAoCumprirOMinimo() {
        Motorista m = motorista();
        EscalaDescanso curto = new EscalaDescanso(m, antes(5));
        assertThat(curto.emAndamento()).isTrue();
        curto.encerrar(AGORA, bd("11"));
        assertThat(curto.isLiberado()).isFalse();
        assertThat(curto.getHorasDescansoCumpridas()).isEqualByComparingTo("5.00");
        assertThat(curto.emAndamento()).isFalse();
        EscalaDescanso completo = new EscalaDescanso(m, antes(11));
        completo.encerrar(AGORA, bd("11"));
        assertThat(completo.isLiberado()).isTrue();
        Reflexao.invocarGetters(completo);
    }

    @Test
    void descansoNaoEncerraDuasVezesNemAntesDoInicio() {
        EscalaDescanso e = new EscalaDescanso(motorista(), antes(5));
        assertThatThrownBy(() -> e.encerrar(antes(6), bd("11"))).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("anterior");
        e.encerrar(AGORA, bd("11"));
        assertThatThrownBy(() -> e.encerrar(AGORA, bd("11"))).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("já foi encerrado");
    }

    @Test
    void descansoRestanteEmAndamentoEEncerrado() {
        Motorista m = motorista();
        EscalaDescanso andamento = new EscalaDescanso(m, antes(4));
        assertThat(andamento.restanteEm(bd("11"), AGORA)).isEqualByComparingTo("7.00");
        assertThat(new EscalaDescanso(m, antes(12)).restanteEm(bd("11"), AGORA)).isEqualByComparingTo("0");
        EscalaDescanso encerrado = new EscalaDescanso(m, antes(6));
        encerrado.encerrar(AGORA, bd("11"));
        assertThat(encerrado.restanteEm(bd("11"), AGORA.plusSeconds(99999))).isEqualByComparingTo("5.00");
    }

    @Test
    void calculoAcumulaHorasNaJanelaDe24h() {
        Motorista m = motorista();
        List<RegistroJornada> registros = List.of(direcao(m, antes(5), "3"), direcao(m, antes(10), "4.5"),
                direcao(m, antes(30), "9"),
                new RegistroJornada(m, TipoRegistroJornada.JORNADA, antes(12), antes(2), null, 1L));
        SituacaoJornada s = CalculoDeJornada.calcular(regra(), registros, List.of(), AGORA);
        assertThat(s.horasDirigidas()).isEqualByComparingTo("7.5");
        assertThat(s.horasJornada()).isEqualByComparingTo("10.00");
        assertThat(s.direcaoExcedida()).isFalse();
        assertThat(s.jornadaExcedida()).isFalse();
        assertThat(s.emDescanso()).isFalse();
        assertThat(s.limiteHorasDirecao()).isEqualByComparingTo("10");
        assertThat(s.limiteHorasJornada()).isEqualByComparingTo("12");
    }

    @Test
    void ultimoDescansoLiberadoReiniciaAJanela() {
        Motorista m = motorista();
        EscalaDescanso liberado = new EscalaDescanso(m, antes(20));
        liberado.encerrar(antes(8), bd("11"));
        assertThat(liberado.isLiberado()).isTrue();
        List<RegistroJornada> registros = List.of(direcao(m, antes(15), "9"), direcao(m, antes(6), "2"));
        SituacaoJornada s = CalculoDeJornada.calcular(regra(), registros, List.of(liberado), AGORA);
        assertThat(s.horasDirigidas()).isEqualByComparingTo("2");
        EscalaDescanso antigo = new EscalaDescanso(m, antes(60));
        antigo.encerrar(antes(40), bd("11"));
        SituacaoJornada s2 = CalculoDeJornada.calcular(regra(), registros, List.of(antigo), AGORA);
        assertThat(s2.horasDirigidas()).isEqualByComparingTo("11");
        EscalaDescanso incompleto = new EscalaDescanso(m, antes(20));
        incompleto.encerrar(antes(18), bd("11"));
        assertThat(CalculoDeJornada.calcular(regra(), registros, List.of(incompleto), AGORA).horasDirigidas())
                .isEqualByComparingTo("11");
    }

    @Test
    void descansoEmAndamentoCalculaORestante() {
        Motorista m = motorista();
        SituacaoJornada s = CalculoDeJornada.calcular(regra(), List.of(), List.of(new EscalaDescanso(m, antes(3))), AGORA);
        assertThat(s.descansoRestanteHoras()).isEqualByComparingTo("8.00");
        assertThat(s.emDescanso()).isTrue();
    }

    @Test
    void motoristaComDocumentosEmDiaEDescansadoEstaApto() {
        Aptidao a = avaliar(motoristaComDocumentosValidos(), List.of(), List.of());
        assertThat(a.apto()).isTrue();
        assertThat(a.motivos()).isEmpty();
    }

    @Test
    void motoristaInativoImpede() {
        Motorista m = motoristaComDocumentosValidos();
        m.inativar();
        assertThat(avaliar(m, List.of(), List.of()).motivos()).containsExactly("Motorista inativo");
    }

    @Test
    void motoristaMarcadoInaptoImpede() {
        Motorista m = motoristaComDocumentosValidos();
        m.marcarInapto("Afastamento médico");
        assertThat(avaliar(m, List.of(), List.of()).motivos())
                .containsExactly("Motorista marcado como inapto: Afastamento médico");
    }

    @Test
    void semCnhESemExameImpede() {
        Aptidao a = avaliar(motorista(), List.of(), List.of());
        assertThat(a.motivos()).containsExactly("CNH não cadastrada", "Exame toxicológico não cadastrado");
    }

    @Test
    void cnhVencidaImpede() {
        Motorista m = motorista();
        m.adicionarDocumento(cnh(HOJE.minusDays(1)), HOJE);
        m.adicionarDocumento(exame(HOJE.plusMonths(2)), HOJE);
        Aptidao a = avaliar(m, List.of(), List.of());
        assertThat(a.apto()).isFalse();
        assertThat(a.motivos()).containsExactly("CNH vencida em " + HOJE.minusDays(1));
    }

    @Test
    void exameVencidoImpede() {
        Motorista m = motorista();
        m.adicionarDocumento(cnh(HOJE.plusYears(1)), HOJE);
        m.adicionarDocumento(exame(HOJE.minusDays(5)), HOJE);
        assertThat(avaliar(m, List.of(), List.of()).motivos())
                .containsExactly("Exame toxicológico vencido em " + HOJE.minusDays(5));
    }

    @Test
    void documentoVenceHojeAindaValeEAmanhaNao() {
        Motorista m = motorista();
        m.adicionarDocumento(cnh(HOJE), HOJE);
        m.adicionarDocumento(exame(HOJE), HOJE);
        assertThat(avaliar(m, List.of(), List.of()).apto()).isTrue();
    }

    @Test
    void limiteDeDirecaoExcedidoImpede() {
        Motorista m = motoristaComDocumentosValidos();
        Aptidao a = avaliar(m, List.of(direcao(m, antes(8), "6"), direcao(m, antes(3), "4.01")), List.of());
        assertThat(a.motivos()).singleElement().asString().startsWith("Limite diário de direção excedido");
        Aptidao noLimite = avaliar(m, List.of(direcao(m, antes(8), "6"), direcao(m, antes(3), "4")), List.of());
        assertThat(noLimite.apto()).isTrue();
    }

    @Test
    void limiteDeJornadaExcedidoImpede() {
        Motorista m = motoristaComDocumentosValidos();
        RegistroJornada longa = new RegistroJornada(m, TipoRegistroJornada.JORNADA, antes(13), antes(0), null, 1L);
        Aptidao a = avaliar(m, List.of(longa), List.of());
        assertThat(a.motivos()).singleElement().asString().startsWith("Limite diário de jornada excedido");
    }

    @Test
    void descansoInsuficienteImpede() {
        Motorista m = motoristaComDocumentosValidos();
        Aptidao a = avaliar(m, List.of(), List.of(new EscalaDescanso(m, antes(3))));
        assertThat(a.apto()).isFalse();
        assertThat(a.motivos()).containsExactly("Descanso insuficiente: faltam 8.00 h");
    }

    @Test
    void descansoLiberadoReabilitaOMotoristaQueTinhaExcedidoOLimite() {
        Motorista m = motoristaComDocumentosValidos();
        EscalaDescanso descanso = new EscalaDescanso(m, antes(12));
        descanso.encerrar(antes(1), bd("11"));
        Aptidao a = avaliar(m, List.of(direcao(m, antes(20), "10"), direcao(m, antes(15), "5")), List.of(descanso));
        assertThat(a.apto()).isTrue();
    }

    @Test
    void acumulaMotivosDiferentes() {
        Motorista m = motorista();
        m.inativar();
        Aptidao a = avaliar(m, List.of(direcao(m, antes(5), "11")), List.of(new EscalaDescanso(m, antes(1))));
        assertThat(a.motivos()).hasSize(5);
    }

    @Test
    void situacaoJornadaExpoeAsComparacoes() {
        SituacaoJornada s = new SituacaoJornada(bd("10"), bd("12"), bd("10"), bd("12"), BigDecimal.ZERO);
        assertThat(s.direcaoExcedida()).isFalse();
        assertThat(s.jornadaExcedida()).isFalse();
        assertThat(s.emDescanso()).isFalse();
    }
}
