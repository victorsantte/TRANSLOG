package com.translog.wms.domain;

import static com.translog.wms.domain.FixturesWms.centro;
import static com.translog.wms.domain.FixturesWms.dadosEndereco;
import static com.translog.wms.domain.FixturesWms.dadosParte;
import static com.translog.wms.domain.FixturesWms.doca;
import static com.translog.wms.domain.FixturesWms.endereco;
import static com.translog.wms.domain.FixturesWms.posicao;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.Test;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.testes.Reflexao;
import com.translog.wms.domain.Endereco.DadosEndereco;
import com.translog.wms.domain.Parte.DadosParte;
import com.translog.wms.domain.PosicaoEstoque.DadosPosicao;

class CadastrosWmsTest {

    private static DadosEndereco com(UnaryOperator<EnderecoBuilder> ajuste) {
        return ajuste.apply(new EnderecoBuilder()).construir();
    }

    private static final class EnderecoBuilder {
        String logradouro = "Rua A", numero = "10", bairro = "Centro", cidade = "São Paulo", uf = "SP",
                cep = "01001000", ibge = "3550308";
        BigDecimal latitude = new BigDecimal("-23.55"), longitude = new BigDecimal("-46.63");

        DadosEndereco construir() {
            return new DadosEndereco(logradouro, numero, "  ", bairro, cidade, uf, cep, latitude, longitude, ibge);
        }
    }

    @Test
    void enderecoValidoNormalizaComplementoEExpoeLocalizacao() {
        Endereco e = endereco(8L);

        assertThat(e.getComplemento()).isEmpty();
        assertThat(e.localizacao().idEndereco()).isEqualTo(8L);
        assertThat(e.localizacao().latitude()).isEqualTo(-23.55);
        assertThat(e.localizacao().longitude()).isEqualTo(-46.63);
        Reflexao.invocarGetters(e);
        assertThat(new Endereco(com(b -> {
            b.latitude = new BigDecimal("90");
            b.longitude = new BigDecimal("-180");
            return b;
        })).getLatitude()).isEqualByComparingTo("90");
        assertThat(Reflexao.instanciarVazio(Endereco.class)).isInstanceOf(Endereco.class);
    }

    @Test
    void enderecoRecusaDadosInvalidos() {
        assertInvalido(b -> b.logradouro = " ", "Logradouro");
        assertInvalido(b -> b.numero = null, "Número");
        assertInvalido(b -> b.bairro = "", "Bairro");
        assertInvalido(b -> b.cidade = "", "Cidade");
        assertInvalido(b -> b.uf = "sp", "UF");
        assertInvalido(b -> b.uf = null, "UF");
        assertInvalido(b -> b.cep = "01001-000", "CEP");
        assertInvalido(b -> b.ibge = "123", "IBGE");
        assertInvalido(b -> b.latitude = null, "Latitude é obrigatório");
        assertInvalido(b -> b.latitude = new BigDecimal("90.1"), "Latitude fora");
        assertInvalido(b -> b.latitude = new BigDecimal("-90.1"), "Latitude fora");
        assertInvalido(b -> b.longitude = new BigDecimal("180.1"), "Longitude fora");
    }

    private static void assertInvalido(java.util.function.Consumer<EnderecoBuilder> ajuste, String trecho) {
        EnderecoBuilder b = new EnderecoBuilder();
        ajuste.accept(b);
        assertThatThrownBy(() -> new Endereco(b.construir())).isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining(trecho);
    }

    @Test
    void parteValidaPessoaFisicaEJuridicaSemMascara() {
        Parte juridica = new Parte(dadosParte(), endereco(1L));
        Parte fisica = new Parte(new DadosParte("F", "123.456.789-09", "Maria", "IE", "m@x.com", "11999999999",
                dadosEndereco()), endereco(1L));

        assertThat(juridica.getDocumento()).isEqualTo("12ABC345000100");
        assertThat(fisica.getDocumento()).isEqualTo("12345678909");
        assertThat(fisica.getEmail()).isEqualTo("m@x.com");
        Reflexao.invocarGetters(fisica);
        assertThat(Reflexao.instanciarVazio(Parte.class)).isInstanceOf(Parte.class);
    }

    @Test
    void parteRecusaDadosInvalidos() {
        assertThatThrownBy(() -> new Parte(new DadosParte("X", "1", "N", null, null, null, null), endereco(1L)))
                .hasMessageContaining("F ou J");
        assertThatThrownBy(() -> new Parte(new DadosParte("F", "123", "N", null, null, null, null), endereco(1L)))
                .hasMessageContaining("CPF");
        assertThatThrownBy(() -> new Parte(new DadosParte("J", "123", "N", null, null, null, null), endereco(1L)))
                .hasMessageContaining("CNPJ");
        assertThatThrownBy(() -> new Parte(new DadosParte("J", null, "N", null, null, null, null), endereco(1L)))
                .hasMessageContaining("Documento");
        assertThatThrownBy(() -> new Parte(new DadosParte("J", "12ABC345000100", " ", null, null, null, null),
                endereco(1L))).hasMessageContaining("Nome");
        assertThatThrownBy(() -> new Parte(dadosParte(), null)).hasMessageContaining("Endereço");
    }

    @Test
    void centroDeDistribuicaoNasceAtivoEPodeSerAtualizado() {
        CentroDistribuicao c = centro(4L);

        assertThat(c.isAtivo()).isTrue();
        c.atualizar("CD Norte", false, endereco(5L), 10L);
        assertThat(c.getNome()).isEqualTo("CD Norte");
        assertThat(c.isAtivo()).isFalse();
        assertThat(c.getIdEstabelecimento()).isEqualTo(10L);
        assertThat(c.snapshot()).containsEntry("nome", "CD Norte").containsEntry("ativo", false)
                .containsEntry("id_endereco", 5L).containsEntry("id_cd", 4L);
        Reflexao.invocarGetters(c);
        assertThat(Reflexao.instanciarVazio(CentroDistribuicao.class)).isInstanceOf(CentroDistribuicao.class);
    }

    @Test
    void centroDeDistribuicaoExigeNomeEnderecoEEstabelecimento() {
        assertThatThrownBy(() -> new CentroDistribuicao(" ", endereco(1L), 1L)).hasMessageContaining("Nome");
        assertThatThrownBy(() -> new CentroDistribuicao("CD", null, 1L)).hasMessageContaining("Endereço");
        assertThatThrownBy(() -> new CentroDistribuicao("CD", endereco(1L), null))
                .hasMessageContaining("Estabelecimento");
    }

    @Test
    void docaNasceLivreEInterditadaNaoEUtilizavel() {
        Doca d = doca(centro(4L));

        assertThat(d.getStatus()).isEqualTo(StatusDoca.LIVRE);
        assertThatCode(d::exigirUtilizavel).doesNotThrowAnyException();
        d.atualizar("D2", TipoDoca.EXPEDICAO, StatusDoca.OCUPADA);
        assertThatCode(d::exigirUtilizavel).doesNotThrowAnyException();
        d.atualizar("D2", TipoDoca.EXPEDICAO, StatusDoca.INTERDITADA);
        assertThatThrownBy(d::exigirUtilizavel).hasMessageContaining("interditada");
        assertThat(d.snapshot()).containsEntry("codigo", "D2").containsEntry("tipo", "EXPEDICAO")
                .containsEntry("status", "INTERDITADA").containsEntry("id_cd", 4L);
        Reflexao.invocarGetters(d);
        assertThat(Reflexao.instanciarVazio(Doca.class)).isInstanceOf(Doca.class);
    }

    @Test
    void docaValidaOsCampos() {
        CentroDistribuicao c = centro(4L);

        assertThatThrownBy(() -> new Doca(null, "D1", TipoDoca.MISTA)).hasMessageContaining("Centro");
        assertThatThrownBy(() -> new Doca(c, " ", TipoDoca.MISTA)).hasMessageContaining("Código");
        assertThatThrownBy(() -> new Doca(c, "D1", null)).hasMessageContaining("Tipo");
        assertThatThrownBy(() -> doca(c).atualizar("D1", TipoDoca.MISTA, null)).hasMessageContaining("Status");
    }

    @Test
    void posicaoOcupaAteACapacidadeExataELiberaDepois() {
        PosicaoEstoque p = posicao(centro(4L), "A1", "150");

        p.ocupar(new BigDecimal("150"));

        assertThat(p.isOcupada()).isTrue();
        assertThatThrownBy(() -> p.ocupar(BigDecimal.ONE)).hasMessageContaining("já está ocupada");
        p.liberar();
        assertThat(p.isOcupada()).isFalse();
        assertThatThrownBy(() -> p.ocupar(new BigDecimal("150.01"))).hasMessageContaining("excede a capacidade");
        assertThat(p.snapshot()).containsEntry("codigo", "A1").containsEntry("ocupada", false)
                .containsEntry("id_cd", 4L);
        Reflexao.invocarGetters(p);
        assertThat(Reflexao.instanciarVazio(PosicaoEstoque.class)).isInstanceOf(PosicaoEstoque.class);
    }

    @Test
    void posicaoValidaOsCampos() {
        CentroDistribuicao c = centro(4L);
        BigDecimal cap = BigDecimal.TEN;

        assertThatThrownBy(() -> new PosicaoEstoque(null, new DadosPosicao("A", "C", "P", 1, cap)))
                .hasMessageContaining("Centro");
        assertThatThrownBy(() -> new PosicaoEstoque(c, new DadosPosicao(" ", "C", "P", 1, cap)))
                .hasMessageContaining("Código");
        assertThatThrownBy(() -> new PosicaoEstoque(c, new DadosPosicao("A", " ", "P", 1, cap)))
                .hasMessageContaining("Corredor");
        assertThatThrownBy(() -> new PosicaoEstoque(c, new DadosPosicao("A", "C", " ", 1, cap)))
                .hasMessageContaining("Prateleira");
        assertThatThrownBy(() -> new PosicaoEstoque(c, new DadosPosicao("A", "C", "P", 0, cap)))
                .hasMessageContaining("Nível");
        assertThatThrownBy(() -> new PosicaoEstoque(c, new DadosPosicao("A", "C", "P", 1, BigDecimal.ZERO)))
                .hasMessageContaining("Capacidade");
    }
}
