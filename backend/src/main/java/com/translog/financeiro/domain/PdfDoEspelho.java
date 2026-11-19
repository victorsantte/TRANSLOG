package com.translog.financeiro.domain;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** PDF mínimo do espelho: versão, código da viagem e checklist. */
public final class PdfDoEspelho {

    public static byte[] gerar(long versao, String codigoViagem, List<String> checklist) {
        StringBuilder texto = new StringBuilder();
        texto.append("BT /F1 12 Tf 40 800 Td (versao: ").append(versao).append(") Tj ");
        texto.append("0 -16 Td (viagem: ").append(escapar(codigoViagem)).append(") Tj ");
        if (checklist == null || checklist.isEmpty()) {
            texto.append("0 -16 Td (checklist: nenhuma) Tj ");
        } else {
            for (String item : checklist) {
                texto.append("0 -16 Td (checklist: ").append(escapar(item)).append(") Tj ");
            }
        }
        texto.append("ET");
        String stream = texto.toString();
        String corpo = """
                %%PDF-1.4
                1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj
                2 0 obj<</Type/Pages/Count 1/Kids[3 0 R]>>endobj
                3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 595 842]/Contents 4 0 R/Resources<</Font<</F1 5 0 R>>>>>>endobj
                4 0 obj<</Length %d>>stream
                %s
                endstream
                endobj
                5 0 obj<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>endobj
                trailer<</Root 1 0 R>>
                %%%%EOF
                """.formatted(stream.length(), stream);
        return corpo.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : texto.toCharArray()) {
            if (c == '\\' || c == '(' || c == ')') {
                sb.append('\\').append(c);
            } else if (c > 255) {
                sb.append('?');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private PdfDoEspelho() {
    }
}
