package com.translog.financeiro.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class PdfDoEspelhoTest {

    @Test
    void pdfTrazVersaoEChecklistVazio() {
        String texto = new String(PdfDoEspelho.gerar(1, null, null), StandardCharsets.ISO_8859_1);

        assertThat(texto).startsWith("%PDF");
        assertThat(texto).contains("versao: 1");
        assertThat(texto).contains("viagem: ");
        assertThat(texto).contains("checklist: nenhuma");
        assertThat(new String(PdfDoEspelho.gerar(2, "", List.of()), StandardCharsets.ISO_8859_1))
                .contains("versao: 2").contains("checklist: nenhuma");
    }

    @Test
    void pdfListaChecklistEEscapaTexto() {
        List<String> itens = new ArrayList<>();
        itens.add("CIOT (ausente)");
        itens.add("a\\b");
        itens.add("euro \u20AC");
        itens.add(null);
        String texto = new String(PdfDoEspelho.gerar(1, "VG(1)", itens), StandardCharsets.ISO_8859_1);

        assertThat(texto).contains("checklist: CIOT \\(ausente\\)");
        assertThat(texto).contains("checklist: a\\\\b");
        assertThat(texto).contains("checklist: euro ?");
        assertThat(texto).contains("viagem: VG\\(1\\)");
        assertThat(texto).doesNotContain("checklist: nenhuma");
    }
}
