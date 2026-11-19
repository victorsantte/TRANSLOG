package com.translog.motoristas.domain;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;

/**
 * Acumula as horas do motorista (RF-18). A janela é a das últimas 24 h, reiniciada ao fim do último descanso
 * liberado (premissa, ver DECISOES.md). Só um descanso em andamento conta como "descanso restante".
 */
public final class CalculoDeJornada {

    public static final Duration JANELA = Duration.ofHours(24);

    public static SituacaoJornada calcular(RegraJornada regra, Collection<RegistroJornada> registros,
            Collection<EscalaDescanso> escalas, Instant agora) {
        Instant inicioJanela = agora.minus(JANELA);
        Instant fimDoUltimoDescansoLiberado = escalas.stream().filter(EscalaDescanso::isLiberado)
                .map(EscalaDescanso::getDataFimDescanso).max(Comparator.naturalOrder()).orElse(inicioJanela);
        if (fimDoUltimoDescansoLiberado.isAfter(inicioJanela)) {
            inicioJanela = fimDoUltimoDescansoLiberado;
        }
        Instant desde = inicioJanela;
        var naJanela = registros.stream().filter(r -> !r.getDataInicio().isBefore(desde)).toList();
        BigDecimal dirigidas = naJanela.stream().map(r -> r.horasDirecao(agora)).reduce(BigDecimal.ZERO,
                BigDecimal::add);
        BigDecimal jornada = naJanela.stream().map(r -> r.horasJornada(agora)).reduce(BigDecimal.ZERO,
                BigDecimal::add);
        BigDecimal restante = escalas.stream().filter(EscalaDescanso::emAndamento)
                .map(e -> e.restanteEm(regra.getDescansoMinimoHoras(), agora)).max(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);
        return new SituacaoJornada(dirigidas, jornada, regra.getLimiteHorasDirecaoDia(),
                regra.getLimiteHorasJornadaDia(), restante);
    }

    private CalculoDeJornada() {
    }
}
