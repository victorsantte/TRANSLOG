package com.translog.motoristas.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.translog.comum.domain.Aptidao;

/**
 * Aptidão do motorista para viagem (RF-16, RN-12): ativo, não marcado como inapto, CNH e exame toxicológico
 * válidos, limites de jornada respeitados e descanso cumprido. Devolve todos os motivos de inaptidão.
 */
public final class AptidaoDoMotorista {

    public static Aptidao avaliar(Motorista motorista, Collection<RegistroJornada> registros,
            Collection<EscalaDescanso> escalas, Instant agora) {
        LocalDate hoje = agora.atZone(ZoneOffset.UTC).toLocalDate();
        List<String> motivos = new ArrayList<>();
        if (!motorista.isAtivo()) {
            motivos.add("Motorista inativo");
        }
        if (motorista.getStatus() == StatusMotorista.INAPTO) {
            motivos.add("Motorista marcado como inapto: " + motorista.getMotivoInaptidao());
        }
        documento(motorista, TipoDocumentoMotorista.CNH, "CNH não cadastrada", "CNH vencida em ", hoje, motivos);
        documento(motorista, TipoDocumentoMotorista.EXAME_TOXICOLOGICO, "Exame toxicológico não cadastrado",
                "Exame toxicológico vencido em ", hoje, motivos);
        SituacaoJornada jornada = CalculoDeJornada.calcular(motorista.getRegraJornada(), registros, escalas, agora);
        if (jornada.direcaoExcedida()) {
            motivos.add("Limite diário de direção excedido (%s h de %s h)".formatted(jornada.horasDirigidas(),
                    jornada.limiteHorasDirecao()));
        }
        if (jornada.jornadaExcedida()) {
            motivos.add("Limite diário de jornada excedido (%s h de %s h)".formatted(jornada.horasJornada(),
                    jornada.limiteHorasJornada()));
        }
        if (jornada.emDescanso()) {
            motivos.add("Descanso insuficiente: faltam %s h".formatted(jornada.descansoRestanteHoras()));
        }
        return Aptidao.de(motivos);
    }

    private static void documento(Motorista motorista, TipoDocumentoMotorista tipo, String semDocumento,
            String prefixoVencido, LocalDate hoje, List<String> motivos) {
        var vigente = motorista.documentoVigente(tipo);
        if (vigente.isEmpty()) {
            motivos.add(semDocumento);
        } else if (vigente.get().vencidoEm(hoje)) {
            motivos.add(prefixoVencido + vigente.get().getDataValidade());
        }
    }

    private AptidaoDoMotorista() {
    }
}
