package com.translog.motoristas.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.translog.motoristas.domain.RegraJornada.DadosRegraJornada;

final class FixturesMotoristas {

    static final Instant AGORA = Instant.parse("2026-06-15T12:00:00Z");
    static final LocalDate HOJE = LocalDate.of(2026, 6, 15);
    static final String CPF_VALIDO = "52998224725";

    static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    static RegraJornada regra() {
        return new RegraJornada(new DadosRegraJornada("Padrão", bd("10"), bd("12"), bd("11"), HOJE, true));
    }

    static DadosMotorista dados(TipoVinculo vinculo, String empresa) {
        return new DadosMotorista("Carlos", "529.982.247-25", "11999990000", "carlos@x.com", vinculo, empresa);
    }

    static Motorista motorista() {
        return new Motorista(dados(TipoVinculo.PROPRIO, null), 7L, regra(), AGORA);
    }

    static DadosDocumentoMotorista cnh(LocalDate validade) {
        return new DadosDocumentoMotorista(TipoDocumentoMotorista.CNH, "123456789", CategoriaCnh.E,
                HOJE.minusYears(2), validade);
    }

    static DadosDocumentoMotorista exame(LocalDate validade) {
        return new DadosDocumentoMotorista(TipoDocumentoMotorista.EXAME_TOXICOLOGICO, "EX-1", null,
                HOJE.minusMonths(6), validade);
    }

    static Motorista motoristaComDocumentosValidos() {
        Motorista m = motorista();
        m.adicionarDocumento(cnh(HOJE.plusYears(1)), HOJE);
        m.adicionarDocumento(exame(HOJE.plusMonths(6)), HOJE);
        return m;
    }

    static RegistroJornada direcao(Motorista m, Instant inicio, String horas) {
        return new RegistroJornada(m, TipoRegistroJornada.DIRECAO, inicio, inicio.plusSeconds(3600), bd(horas), 1L);
    }

    private FixturesMotoristas() {
    }
}
