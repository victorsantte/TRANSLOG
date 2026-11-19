package com.translog.motoristas.domain;

import static com.translog.motoristas.domain.FixturesMotoristas.AGORA;
import static com.translog.motoristas.domain.FixturesMotoristas.CPF_VALIDO;
import static com.translog.motoristas.domain.FixturesMotoristas.HOJE;
import static com.translog.motoristas.domain.FixturesMotoristas.bd;
import static com.translog.motoristas.domain.FixturesMotoristas.cnh;
import static com.translog.motoristas.domain.FixturesMotoristas.dados;
import static com.translog.motoristas.domain.FixturesMotoristas.exame;
import static com.translog.motoristas.domain.FixturesMotoristas.motorista;
import static com.translog.motoristas.domain.FixturesMotoristas.regra;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.motoristas.domain.RegraJornada.DadosRegraJornada;
import com.translog.testes.Reflexao;

class MotoristaTest {

    @Test
    void cadastraAptoEAtivoComCpfNormalizado() {
        Motorista m = motorista();
        assertThat(m.getCpf()).isEqualTo(CPF_VALIDO);
        assertThat(m.getStatus()).isEqualTo(StatusMotorista.APTO);
        assertThat(m.isAtivo()).isTrue();
        assertThat(m.getIdUsuario()).isEqualTo(7L);
        assertThat(m.getEmpresaTerceirizada()).isNull();
        Reflexao.invocarGetters(m);
        assertThat(m.snapshot()).containsEntry("cpf", CPF_VALIDO).containsEntry("id_usuario", 7L)
                .containsEntry("id_regra_jornada", null);
    }

    @Test
    void cpfDeveSerValido() {
        assertThatThrownBy(() -> new Motorista(new DadosMotorista("C", "11111111111", "1", "a@b.com",
                TipoVinculo.PROPRIO, null), 1L, regra(), AGORA)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("CPF");
    }

    @Test
    void terceirizadoExigeEmpresaEProprioIgnora() {
        assertThatThrownBy(() -> new Motorista(dados(TipoVinculo.TERCEIRIZADO, null), 1L, regra(), AGORA))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("empresa");
        assertThatThrownBy(() -> new Motorista(dados(TipoVinculo.TERCEIRIZADO, "  "), 1L, regra(), AGORA))
                .isInstanceOf(RegraDeNegocioException.class);
        Motorista t = new Motorista(dados(TipoVinculo.TERCEIRIZADO, "Agregados SA"), 1L, regra(), AGORA);
        assertThat(t.getEmpresaTerceirizada()).isEqualTo("Agregados SA");
        t.atualizar(dados(TipoVinculo.PROPRIO, "Qualquer"), regra());
        assertThat(t.getEmpresaTerceirizada()).isNull();
    }

    @Test
    void inaptidaoExigeMotivoEPodeSerRemovida() {
        Motorista m = motorista();
        assertThatThrownBy(() -> m.marcarInapto(null)).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> m.marcarInapto(" ")).isInstanceOf(RegraDeNegocioException.class);
        m.marcarInapto(" Afastado ");
        assertThat(m.getStatus()).isEqualTo(StatusMotorista.INAPTO);
        assertThat(m.getMotivoInaptidao()).isEqualTo("Afastado");
        m.marcarApto();
        assertThat(m.getStatus()).isEqualTo(StatusMotorista.APTO);
        assertThat(m.getMotivoInaptidao()).isNull();
    }

    @Test
    void inativarEReativar() {
        Motorista m = motorista();
        m.inativar();
        assertThat(m.isAtivo()).isFalse();
        m.reativar();
        assertThat(m.isAtivo()).isTrue();
    }

    @Test
    void documentoVigenteEOMaisValidoPorTipo() {
        Motorista m = motorista();
        assertThat(m.documentoVigente(TipoDocumentoMotorista.CNH)).isEmpty();
        m.adicionarDocumento(cnh(HOJE.minusDays(10)), HOJE);
        DocumentoMotorista renovada = m.adicionarDocumento(cnh(HOJE.plusYears(5)), HOJE);
        m.adicionarDocumento(exame(HOJE.plusMonths(3)), HOJE);
        assertThat(m.documentoVigente(TipoDocumentoMotorista.CNH)).contains(renovada);
        assertThat(m.getDocumentos()).hasSize(3);
    }

    @Test
    void documentoValidaCategoriaEValidadeECalculaSituacao() {
        Motorista m = motorista();
        assertThatThrownBy(() -> m.adicionarDocumento(new DadosDocumentoMotorista(TipoDocumentoMotorista.CNH, "1", null,
                null, HOJE.plusDays(1)), HOJE)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("categoria");
        assertThatThrownBy(() -> m.adicionarDocumento(new DadosDocumentoMotorista(TipoDocumentoMotorista.EXAME_TOXICOLOGICO,
                "1", null, HOJE, HOJE.minusDays(1)), HOJE)).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("validade");
        DocumentoMotorista semEmissao = m.adicionarDocumento(new DadosDocumentoMotorista(TipoDocumentoMotorista.EXAME_TOXICOLOGICO,
                "EX", null, null, HOJE), HOJE);
        assertThat(semEmissao.getDataEmissao()).isEqualTo(HOJE);
        assertThat(semEmissao.getSituacao()).isEqualTo(SituacaoDocumentoMotorista.VALIDO);
        DocumentoMotorista vencido = m.adicionarDocumento(cnh(HOJE.minusDays(1)), HOJE);
        assertThat(vencido.getSituacao()).isEqualTo(SituacaoDocumentoMotorista.VENCIDO);
        assertThat(vencido.vencidoEm(HOJE)).isTrue();
        assertThat(semEmissao.vencidoEm(HOJE)).isFalse();
        Reflexao.invocarGetters(vencido);
        assertThat(vencido.snapshot()).containsEntry("numero", "123456789").containsEntry("situacao", "VENCIDO");
        assertThat(semEmissao.snapshot()).containsEntry("categoria", null);
    }

    @Test
    void rotinaDiariaRecalculaSituacaoDosDocumentos() {
        Motorista m = motorista();
        m.adicionarDocumento(cnh(HOJE.plusDays(10)), HOJE);
        m.adicionarDocumento(exame(HOJE.plusYears(1)), HOJE);
        assertThat(m.recalcularDocumentos(HOJE)).isZero();
        assertThat(m.recalcularDocumentos(HOJE.plusDays(11))).isEqualTo(1);
        assertThat(m.documentoVigente(TipoDocumentoMotorista.CNH).orElseThrow().getSituacao())
                .isEqualTo(SituacaoDocumentoMotorista.VENCIDO);
    }

    @Test
    void regraDeJornadaValidaLimites() {
        RegraJornada r = regra();
        assertThat(r.getNome()).isEqualTo("Padrão");
        r.atualizar(new DadosRegraJornada("Nova", bd("8"), bd("8"), bd("10"), HOJE, false));
        assertThat(r.isAtiva()).isFalse();
        Reflexao.invocarGetters(r);
        assertThatThrownBy(() -> r.atualizar(new DadosRegraJornada("x", bd("0"), bd("8"), bd("10"), HOJE, true)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("maiores que zero");
        assertThatThrownBy(() -> r.atualizar(new DadosRegraJornada("x", bd("8"), bd("0"), bd("10"), HOJE, true)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> r.atualizar(new DadosRegraJornada("x", bd("8"), bd("9"), bd("0"), HOJE, true)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> r.atualizar(new DadosRegraJornada("x", bd("13"), bd("12"), bd("10"), HOJE, true)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("direção");
    }
}
