package com.translog.iam.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

class EntidadesDeApoioTest {

    @Test
    void perfilListaOsCodigosDasSuasPermissoes() {
        Perfil perfil = new Perfil("Financeiro", "Financeiro");
        perfil.adicionarPermissao(new Permissao("FATURAMENTO_EMITIR", "Emitir"));
        perfil.adicionarPermissao(new Permissao("CONTAS_CONSULTAR", "Consultar"));

        assertThat(perfil.codigosDePermissoes()).isEqualTo(Set.of("FATURAMENTO_EMITIR", "CONTAS_CONSULTAR"));
        assertThat(perfil.getNome()).isEqualTo("Financeiro");
        assertThat(perfil.getDescricao()).isEqualTo("Financeiro");
        assertThat(perfil.getId()).isNull();
    }

    @Test
    void setorEEstabelecimentoGuardamSeusDados() {
        Setor setor = new Setor("Frota", "Setor de frota");
        Estabelecimento filial = new Estabelecimento(1L, "FILIAL", "Filial Sul", "12345678000276");

        assertThat(setor.getNome()).isEqualTo("Frota");
        assertThat(setor.getDescricao()).isEqualTo("Setor de frota");
        assertThat(setor.getId()).isNull();
        assertThat(filial.getTipo()).isEqualTo("FILIAL");
        assertThat(filial.getNome()).isEqualTo("Filial Sul");
        assertThat(filial.getCnpj()).isEqualTo("12345678000276");
        assertThat(filial.isAtivo()).isTrue();
        assertThat(filial.getId()).isNull();
    }

    @Test
    void construtoresDoJpaCriamInstanciasVazias() {
        assertThat(new Perfil().getNome()).isNull();
        assertThat(new Setor().getNome()).isNull();
        assertThat(new Permissao().getCodigo()).isNull();
        assertThat(new Estabelecimento().getNome()).isNull();
    }
}
