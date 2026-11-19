package com.translog.comercial.domain;

import static com.translog.comercial.domain.FixturesComercial.HOJE;
import static com.translog.comercial.domain.FixturesComercial.bd;
import static com.translog.comercial.domain.FixturesComercial.dadosContrato;
import static com.translog.comercial.domain.FixturesComercial.regraFixa;
import static com.translog.comercial.domain.FixturesComercial.tabela;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comercial.domain.ContratoCliente.DadosContrato;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class TabelaEContratoTest {

    @Test
    void tabelaExigeVigenciaCoerenteEAoMenosUmaRegra() {
        assertThatThrownBy(() -> tabela(HOJE, HOJE.minusDays(1), true, regraFixa("SP", "RJ", "0", "10", "5")))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("vigência");
        assertThatThrownBy(() -> new TabelaFrete("T", HOJE, null, true, List.of()))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("ao menos uma regra");
    }

    @Test
    void tabelaVigenteEmConsideraAtivaEIntervalo() {
        TabelaFrete t = tabela(HOJE, HOJE.plusDays(10), true, regraFixa("SP", "RJ", "0", "10", "5"));
        assertThat(t.vigenteEm(HOJE)).isTrue();
        assertThat(t.vigenteEm(HOJE.plusDays(10))).isTrue();
        assertThat(t.vigenteEm(HOJE.minusDays(1))).isFalse();
        assertThat(t.vigenteEm(HOJE.plusDays(11))).isFalse();
        assertThat(tabela(HOJE, null, true, regraFixa("SP", "RJ", "0", "10", "5")).vigenteEm(HOJE.plusYears(5))).isTrue();
        assertThat(tabela(HOJE, null, false, regraFixa("SP", "RJ", "0", "10", "5")).vigenteEm(HOJE)).isFalse();
    }

    @Test
    void tabelaAtualizaDadosESubstituiRegras() {
        TabelaFrete t = tabela(HOJE, null, true, regraFixa("SP", "RJ", "0", "10", "5"));
        t.atualizar("Nova", HOJE.plusDays(1), HOJE.plusDays(5), false);
        t.substituirRegras(List.of(regraFixa("MG", "SP", "0", "10", "7"), regraFixa("MG", "RJ", "0", "10", "8")));
        assertThat(t.getNome()).isEqualTo("Nova");
        assertThat(t.isAtiva()).isFalse();
        assertThat(t.getRegras()).hasSize(2).allSatisfy(r -> assertThat(r.getUfOrigem()).isEqualTo("MG"));
        assertThatThrownBy(() -> t.substituirRegras(List.of())).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> t.atualizar("X", HOJE, HOJE.minusDays(1), true))
                .isInstanceOf(RegraDeNegocioException.class);
        Reflexao.invocarGetters(t);
        assertThat(t.snapshot()).containsEntry("nome", "Nova").containsKey("regras");
        assertThat(tabela(HOJE, null, true, regraFixa("SP", "RJ", "0", "1", "1")).snapshot())
                .containsEntry("vigencia_fim", null);
    }

    @Test
    void contratoValidaDatasSlaEPercentuais() {
        assertThatThrownBy(() -> new ContratoCliente(dadosContrato(HOJE, HOJE.minusDays(1), StatusContrato.ATIVO)))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("fim");
        assertThatThrownBy(() -> new ContratoCliente(new DadosContrato("C", HOJE, null, 0, bd("20"), bd("2"),
                StatusContrato.ATIVO))).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("SLA");
        assertThatThrownBy(() -> new ContratoCliente(new DadosContrato("C", HOJE, null, 24, bd("-1"), bd("2"),
                StatusContrato.ATIVO))).isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("percentuais");
        assertThatThrownBy(() -> new ContratoCliente(new DadosContrato("C", HOJE, null, 24, bd("101"), bd("2"),
                StatusContrato.ATIVO))).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new ContratoCliente(new DadosContrato("C", HOJE, null, 24, bd("20"), bd("-2"),
                StatusContrato.ATIVO))).isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> new ContratoCliente(new DadosContrato("C", HOJE, null, 24, bd("20"), bd("100.5"),
                StatusContrato.ATIVO))).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void percentualDeAlertaAusenteUsaPadraoDe20() {
        ContratoCliente c = new ContratoCliente(new DadosContrato("C", HOJE, null, 24, null, bd("2"),
                StatusContrato.ATIVO));
        assertThat(c.getPercentualAlertaSla()).isEqualByComparingTo("20");
        assertThat(c.getPrazoSlaHoras()).isEqualTo(24);
        c.atualizar(new DadosContrato("C2", HOJE, HOJE.plusDays(3), 72, bd("30"), bd("5"), StatusContrato.ENCERRADO));
        assertThat(c.getPercentualAlertaSla()).isEqualByComparingTo("30");
        assertThat(c.getStatus()).isEqualTo(StatusContrato.ENCERRADO);
        Reflexao.invocarGetters(c);
        assertThat(c.snapshot()).containsEntry("numero_contrato", "C2").containsEntry("status", "ENCERRADO");
        assertThat(new ContratoCliente(dadosContrato(HOJE, null, StatusContrato.ATIVO)).snapshot())
                .containsEntry("data_fim", null);
    }

    @Test
    void contratoVigenteExigeStatusAtivoEPeriodo() {
        ContratoCliente aberto = new ContratoCliente(dadosContrato(HOJE, null, StatusContrato.ATIVO));
        ContratoCliente limitado = new ContratoCliente(dadosContrato(HOJE, HOJE.plusDays(5), StatusContrato.ATIVO));
        ContratoCliente encerrado = new ContratoCliente(dadosContrato(HOJE, null, StatusContrato.ENCERRADO));
        assertThat(aberto.vigenteEm(HOJE.plusYears(3))).isTrue();
        assertThat(aberto.vigenteEm(HOJE.minusDays(1))).isFalse();
        assertThat(limitado.vigenteEm(HOJE.plusDays(5))).isTrue();
        assertThat(limitado.vigenteEm(HOJE.plusDays(6))).isFalse();
        assertThat(encerrado.vigenteEm(HOJE)).isFalse();
    }

    @Test
    void contratoBuscaERemoveTabelas() {
        ContratoCliente c = new ContratoCliente(dadosContrato(HOJE, null, StatusContrato.ATIVO));
        TabelaFrete t = tabela(HOJE, null, true, regraFixa("SP", "RJ", "0", "10", "5"));
        Reflexao.definir(t, "id", 5L);
        c.adicionarTabela(t);
        assertThat(t.getContrato()).isSameAs(c);
        assertThat(c.buscarTabela(5L)).isSameAs(t);
        assertThatThrownBy(() -> c.buscarTabela(6L)).isInstanceOf(NaoEncontradoException.class);
        c.removerTabela(5L);
        assertThat(c.getTabelas()).isEmpty();
        assertThatThrownBy(() -> c.removerTabela(5L)).isInstanceOf(NaoEncontradoException.class);
    }
}
