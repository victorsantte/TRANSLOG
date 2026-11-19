package com.translog.notificacoes.infrastructure;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.translog.notificacoes.application.DadosDoDashboard.LinhaRelatorio;
import com.translog.notificacoes.domain.FormatoRelatorio;

/** PDF e XLSX mínimos: título, período e linhas, sem layout. */
public final class ArquivoTabular {

    public static byte[] gerar(FormatoRelatorio formato, String titulo, List<LinhaRelatorio> linhas) {
        return formato == FormatoRelatorio.PDF ? pdf(titulo, linhas) : xlsx(titulo, linhas);
    }

    public static String mime(FormatoRelatorio formato) {
        return formato == FormatoRelatorio.PDF ? "application/pdf" : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    static byte[] pdf(String titulo, List<LinhaRelatorio> linhas) {
        StringBuilder texto = new StringBuilder();
        texto.append("BT /F1 12 Tf 40 800 Td (").append(escapar(titulo)).append(") Tj ");
        for (LinhaRelatorio linha : linhas) {
            texto.append("0 -16 Td (").append(escapar(linha.coluna() + ": " + linha.valor())).append(") Tj ");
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

    static byte[] xlsx(String titulo, List<LinhaRelatorio> linhas) {
        StringBuilder sheet = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>
                """);
        int row = 2;
        sheet.append("<row r=\"").append(1).append("\"><c r=\"A1\" t=\"inlineStr\"><is><t>")
                .append(xml(titulo)).append("</t></is></c></row>");
        for (LinhaRelatorio linha : linhas) {
            sheet.append("<row r=\"").append(row).append("\"><c r=\"A").append(row)
                    .append("\" t=\"inlineStr\"><is><t>").append(xml(linha.coluna()))
                    .append("</t></is></c><c r=\"B").append(row).append("\" t=\"inlineStr\"><is><t>")
                    .append(xml(linha.valor())).append("</t></is></c></row>");
            row++;
        }
        sheet.append("</sheetData></worksheet>");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(out)) {
                entrada(zip, "[Content_Types].xml", """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                        <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                        <Default Extension="xml" ContentType="application/xml"/>
                        <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                        <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                        </Types>
                        """);
                entrada(zip, "_rels/.rels", """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                        <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                        </Relationships>
                        """);
                entrada(zip, "xl/workbook.xml", """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                        <sheets><sheet name="Relatorio" sheetId="1" r:id="rId1"/></sheets></workbook>
                        """);
                entrada(zip, "xl/_rels/workbook.xml.rels", """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                        <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                        </Relationships>
                        """);
                entrada(zip, "xl/worksheets/sheet1.xml", sheet.toString());
            }
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void entrada(ZipOutputStream zip, String nome, String conteudo) throws java.io.IOException {
        zip.putNextEntry(new ZipEntry(nome));
        zip.write(conteudo.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String escapar(String texto) {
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

    private static String xml(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private ArquivoTabular() {
    }
}
