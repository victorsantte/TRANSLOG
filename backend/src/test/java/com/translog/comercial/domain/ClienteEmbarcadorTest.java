package com.translog.comercial.domain;

import static com.translog.comercial.domain.FixturesComercial.HOJE;
import static com.translog.comercial.domain.FixturesComercial.dadosCliente;
import static com.translog.comercial.domain.FixturesComercial.dadosContrato;
import static com.translog.comercial.domain.FixturesComercial.regraFixa;
import static com.translog.comercial.domain.FixturesComercial.tabela;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.translog.comercial.domain.ClienteEmbarcador.DadosCliente;
import com.translog.comercial.domain.ContatoCliente.DadosContato;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;

class ClienteEmbarcadorTest {

    private static ClienteEmbarcador cliente() {
        return new ClienteEmbarcador(dadosCliente(), Instant.parse("2026-06-15T10:00:00Z"));
    }

    private static ContratoCliente contratoComTabela(StatusContrato status, boolean tabelaAtiva) {
        ContratoCliente c = new ContratoCliente(dadosContrato(HOJE.minusDays(10), null, status));
        c.adicionarTabela(tabela(HOJE.minusDays(5), null, tabelaAtiva, regraFixa("SP", "RJ", "0", "100", "10")));
        return c;
    }

    @Test
    void normalizaECompletaOCadastro() {
        ClienteEmbarcador c = new ClienteEmbarcador(new DadosCliente("R", "F", " 11abc333000181 ", "a@b.com", "1", true),
                Instant.EPOCH);
        assertThat(c.getCnpj()).isEqualTo("11ABC333000181");
        c.atualizar(new DadosCliente("R2", "F2", "11222333000181", "c@d.com", "2", false));
        assertThat(c.getRazaoSocial()).isEqualTo("R2");
        assertThat(c.isAtivo()).isFalse();
        Reflexao.invocarGetters(c);
        assertThat(c.snapshot()).containsEntry("cnpj", "11222333000181").containsKey("contatos");
    }

    @Test
    void rejeitaCnpjForaDoFormato() {
        assertThatThrownBy(() -> new ClienteEmbarcador(new DadosCliente("R", "F", "123", "a@b.com", "1", true), Instant.EPOCH))
                .isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("CNPJ");
        assertThatThrownBy(() -> cliente().atualizar(new DadosCliente("R", "F", "1122233300018A", "a@b.com", "1", true)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void salvarExigeAoMenosUmaTabelaDeFreteValidaEAtiva() {
        ClienteEmbarcador semContrato = cliente();
        assertThatThrownBy(semContrato::validarParaSalvar).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("tabela de frete");

        ClienteEmbarcador semTabela = cliente();
        semTabela.adicionarContrato(new ContratoCliente(dadosContrato(HOJE, null, StatusContrato.ATIVO)));
        assertThatThrownBy(semTabela::validarParaSalvar).isInstanceOf(RegraDeNegocioException.class);

        ClienteEmbarcador soInativa = cliente();
        soInativa.adicionarContrato(contratoComTabela(StatusContrato.ATIVO, false));
        assertThatThrownBy(soInativa::validarParaSalvar).isInstanceOf(RegraDeNegocioException.class);

        ClienteEmbarcador ok = cliente();
        ok.adicionarContrato(contratoComTabela(StatusContrato.ATIVO, true));
        ok.validarParaSalvar();
    }

    @Test
    void tabelasVigentesVemSoDeContratosAtivosEDentroDoPrazo() {
        ClienteEmbarcador c = cliente();
        c.adicionarContrato(contratoComTabela(StatusContrato.ENCERRADO, true));
        assertThat(c.tabelasVigentes(HOJE)).isEmpty();
        c.adicionarContrato(contratoComTabela(StatusContrato.ATIVO, false));
        assertThat(c.tabelasVigentes(HOJE)).isEmpty();
        c.adicionarContrato(contratoComTabela(StatusContrato.ATIVO, true));
        assertThat(c.tabelasVigentes(HOJE)).hasSize(1);
        assertThat(c.tabelasVigentes(HOJE.minusDays(20))).isEmpty();
    }

    @Test
    void buscaContratoPorId() {
        ClienteEmbarcador c = cliente();
        ContratoCliente contrato = contratoComTabela(StatusContrato.ATIVO, true);
        Reflexao.definir(contrato, "id", 9L);
        c.adicionarContrato(contrato);
        assertThat(c.buscarContrato(9L)).isSameAs(contrato);
        assertThat(contrato.getCliente()).isSameAs(c);
        assertThatThrownBy(() -> c.buscarContrato(1L)).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void substituiContatos() {
        ClienteEmbarcador c = cliente();
        c.substituirContatos(List.of(new DadosContato("Ana", "Gerente", "ana@x.com", "11", true),
                new DadosContato("Bia", "Analista", "bia@x.com", "22", false)));
        assertThat(c.getContatos()).hasSize(2);
        ContatoCliente primeiro = c.getContatos().get(0);
        Reflexao.invocarGetters(primeiro);
        assertThat(primeiro.snapshot()).containsEntry("nome", "Ana").containsEntry("principal", true);
        assertThat(c.snapshot().get("contatos")).asList().hasSize(2);
        c.substituirContatos(List.of());
        assertThat(c.getContatos()).isEmpty();
    }
}
