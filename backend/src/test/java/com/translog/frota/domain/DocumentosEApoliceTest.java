package com.translog.frota.domain;

import static com.translog.frota.domain.FixturesFrota.HOJE;
import static com.translog.frota.domain.FixturesFrota.veiculo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.frota.domain.ApoliceSeguro.DadosApolice;
import com.translog.frota.domain.ProprietarioVeiculo.DadosProprietario;
import com.translog.testes.Reflexao;

class DocumentosEApoliceTest {

    @Test
    void situacaoPorVencimento() {
        assertThat(SituacaoDocumento.calcular(HOJE.minusDays(1), HOJE)).isEqualTo(SituacaoDocumento.VENCIDO);
        assertThat(SituacaoDocumento.calcular(HOJE, HOJE)).isEqualTo(SituacaoDocumento.PENDENTE);
        assertThat(SituacaoDocumento.calcular(HOJE.plusDays(30), HOJE)).isEqualTo(SituacaoDocumento.PENDENTE);
        assertThat(SituacaoDocumento.calcular(HOJE.plusDays(31), HOJE)).isEqualTo(SituacaoDocumento.REGULAR);
    }

    @Test
    void documentoCalculaERecalculaASituacao() {
        Veiculo v = veiculo();
        DocumentoVeiculo d = v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.plusDays(60), HOJE);
        assertThat(d.getSituacao()).isEqualTo(SituacaoDocumento.REGULAR);
        assertThat(d.vencidoEm(HOJE)).isFalse();
        assertThat(d.recalcular(HOJE.plusDays(40))).isTrue();
        assertThat(d.getSituacao()).isEqualTo(SituacaoDocumento.PENDENTE);
        assertThat(d.recalcular(HOJE.plusDays(40))).isFalse();
        assertThat(d.vencidoEm(HOJE.plusDays(61))).isTrue();
        assertThat(d.corresponde(TipoDocumentoVeiculo.IPVA, 2026)).isTrue();
        assertThat(d.corresponde(TipoDocumentoVeiculo.IPVA, 2025)).isFalse();
        assertThat(d.corresponde(TipoDocumentoVeiculo.LICENCIAMENTO, 2026)).isFalse();
        Reflexao.invocarGetters(d);
    }

    @Test
    void registrarDocumentoAtualizaOMesmoTipoEExercicio() {
        Veiculo v = veiculo();
        DocumentoVeiculo a = v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.minusDays(5), HOJE);
        DocumentoVeiculo b = v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.plusDays(100), HOJE);
        v.registrarDocumento(TipoDocumentoVeiculo.LICENCIAMENTO, 2026, HOJE.plusDays(100), HOJE);
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2025, HOJE.plusDays(100), HOJE);
        assertThat(b).isSameAs(a);
        assertThat(v.getDocumentos()).hasSize(3);
        assertThat(a.getSituacao()).isEqualTo(SituacaoDocumento.REGULAR);
    }

    @Test
    void rotinaDiariaRecalculaDocumentos() {
        Veiculo v = veiculo();
        v.registrarDocumento(TipoDocumentoVeiculo.IPVA, 2026, HOJE.plusDays(60), HOJE);
        v.registrarDocumento(TipoDocumentoVeiculo.LICENCIAMENTO, 2026, HOJE.plusDays(500), HOJE);
        assertThat(v.recalcularDocumentos(HOJE)).isZero();
        assertThat(v.recalcularDocumentos(HOJE.plusDays(61))).isEqualTo(1);
    }

    @Test
    void apoliceValidaDatasECobertura() {
        Veiculo v = veiculo();
        ApoliceSeguro a = v.adicionarApolice(new DadosApolice("Porto", "AP-1", HOJE, HOJE.plusYears(1),
                new BigDecimal("100000")));
        assertThat(v.getApolices()).containsExactly(a);
        Reflexao.invocarGetters(a);
        assertThatThrownBy(() -> v.adicionarApolice(new DadosApolice("P", "AP-2", HOJE, HOJE.minusDays(1),
                new BigDecimal("1")))).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("vencimento");
        assertThatThrownBy(() -> v.adicionarApolice(new DadosApolice("P", "AP-2", HOJE, HOJE, BigDecimal.ZERO)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("cobertura");
    }

    @Test
    void proprietarioValidaDocumentoPeloTipoDePessoa() {
        ProprietarioVeiculo pf = new ProprietarioVeiculo(new DadosProprietario("f", "12345678901", "João", "12345678"));
        ProprietarioVeiculo pj = new ProprietarioVeiculo(new DadosProprietario("J", "11abc333000181", "Transp", null));
        assertThat(pf.getTipoPessoa()).isEqualTo("F");
        assertThat(pj.getDocumento()).isEqualTo("11ABC333000181");
        Reflexao.invocarGetters(pf);
        assertThatThrownBy(() -> new ProprietarioVeiculo(new DadosProprietario("F", "123", "X", null)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new ProprietarioVeiculo(new DadosProprietario("J", "12345678901", "X", null)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new ProprietarioVeiculo(new DadosProprietario("X", "12345678901", "X", null)))
                .isInstanceOf(RegraDeNegocioException.class);
    }
}
