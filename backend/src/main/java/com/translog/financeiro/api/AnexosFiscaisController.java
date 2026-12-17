package com.translog.financeiro.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.translog.comum.application.ArmazenamentoArquivos;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.application.UsuarioAtual;

@RestController
@RequestMapping("/api/v1/viagens/{viagemId}/anexos-fiscais")
@PreAuthorize("hasAuthority('FISCAL_GERENCIAR')")
public class AnexosFiscaisController {
    private final JdbcTemplate jdbc;
    private final ArmazenamentoArquivos arquivos;
    private final UsuarioAtual usuario;

    public AnexosFiscaisController(JdbcTemplate jdbc, ArmazenamentoArquivos arquivos, UsuarioAtual usuario) {
        this.jdbc = jdbc;
        this.arquivos = arquivos;
        this.usuario = usuario;
    }

    public record Anexo(UUID id, String nome, String tipo, long tamanho, String documento, boolean legado) {}

    @GetMapping
    public List<Anexo> listar(@PathVariable UUID viagemId) {
        return jdbc.query("""
                SELECT a.public_id, a.nome_original, a.tamanho_bytes,
                       'XML' formato,
                       d.tipo || ' ' || d.numero AS documento, a.conteudo_fiscal IS NULL
                FROM viagem v
                JOIN documento_fiscal d ON d.id_viagem=v.id_viagem AND d.id_arquivo_xml IS NOT NULL
                LEFT JOIN reposicao_xml_fiscal r ON r.id_documento=d.id_documento_fiscal
                JOIN arquivo a ON a.id_arquivo=coalesce(r.id_arquivo,d.id_arquivo_xml)
                WHERE v.public_id=?
                UNION ALL
                SELECT a.public_id, a.nome_original, a.tamanho_bytes, 'PDF', NULL, false
                FROM viagem v JOIN arquivo a ON a.id_viagem_pdf=v.id_viagem
                WHERE v.public_id=? ORDER BY 2
                """, (rs, i) -> new Anexo(rs.getObject(1, UUID.class), rs.getString(2),
                        rs.getString(4), rs.getLong(3), rs.getString(5), rs.getBoolean(6)), viagemId, viagemId);
    }

    @PostMapping(consumes = "multipart/form-data")
    public Anexo anexar(@PathVariable UUID viagemId, @RequestPart("pdf") MultipartFile pdf) throws IOException {
        Long id = jdbc.queryForList("SELECT id_viagem FROM viagem WHERE public_id=?", Long.class, viagemId)
                .stream().findFirst().orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
        String nome = pdf.getOriginalFilename();
        byte[] dados = pdf.getBytes();
        if (nome == null || !nome.toLowerCase(Locale.ROOT).endsWith(".pdf") || nome.length() > 255
                || nome.chars().anyMatch(c -> c < 32 || c == '/' || c == 92)
                || dados.length < 10 || !new String(dados, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")
                || !new String(dados, Math.max(0, dados.length - 1024), Math.min(1024, dados.length),
                    StandardCharsets.ISO_8859_1).contains("%%EOF")) {
            throw new RegraDeNegocioException("Selecione um PDF válido com nome de até 255 caracteres.");
        }
        var salvo = arquivos.guardarFiscal(dados, nome, usuario.exigir().id(), id);
        return new Anexo(salvo.getPublicId(), nome, "PDF", dados.length, null, false);
    }

    @PostMapping(path = "/{arquivoId}/reposicao", consumes = "multipart/form-data")
    @org.springframework.transaction.annotation.Transactional
    public void repor(@PathVariable UUID viagemId, @PathVariable UUID arquivoId,
            @RequestPart("xml") MultipartFile xml) throws IOException {
        var docs = jdbc.queryForList("""
                SELECT d.id_documento_fiscal, d.chave_acesso FROM documento_fiscal d
                JOIN viagem v ON v.id_viagem=d.id_viagem JOIN arquivo a ON a.id_arquivo=d.id_arquivo_xml
                WHERE v.public_id=? AND a.public_id=? AND a.conteudo_fiscal IS NULL
                AND NOT EXISTS (SELECT 1 FROM reposicao_xml_fiscal r WHERE r.id_documento=d.id_documento_fiscal)
                FOR UPDATE OF d
                """, viagemId, arquivoId);
        if (docs.size() != 1) throw new NaoEncontradoException("XML legado não encontrado nesta viagem");
        String chave = docs.getFirst().get("chave_acesso").toString().trim();
        byte[] dados = xml.getBytes();
        try {
            var factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(javax.xml.XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setNamespaceAware(true);
            var root = factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(dados));
            boolean valido = false;
            for (String tag : List.of("infCte", "infMDFe", "infNFe", "chaveAcesso")) {
                var nodes = root.getElementsByTagNameNS("*", tag);
                if (nodes.getLength() != 1) continue;
                var el = (org.w3c.dom.Element) nodes.item(0);
                String valor = tag.equals("chaveAcesso") ? el.getTextContent().trim()
                        : el.getAttribute("Id").replaceFirst("^(CTe|MDFe|NFe)", "");
                if (chave.equals(valor)) valido = true;
            }
            if (!valido) throw new RegraDeNegocioException("A chave do XML não corresponde ao documento.");
        } catch (javax.xml.parsers.ParserConfigurationException | org.xml.sax.SAXException e) {
            throw new RegraDeNegocioException("XML inválido.");
        }
        var novo = arquivos.guardarFiscal(dados, "Reposicao-" + chave + ".xml", usuario.exigir().id(), null);
        jdbc.update("INSERT INTO reposicao_xml_fiscal(id_documento,id_arquivo) VALUES (?,?)",
                docs.getFirst().get("id_documento_fiscal"), novo.getId());
    }

    @GetMapping("/{arquivoId}")
    public ResponseEntity<byte[]> baixar(@PathVariable UUID viagemId, @PathVariable UUID arquivoId) throws IOException {
        Anexo item = listar(viagemId).stream().filter(a -> a.id().equals(arquivoId)).findFirst()
                .orElseThrow(() -> new NaoEncontradoException("Anexo não encontrado nesta viagem"));
        boolean pdf = item.tipo().equals("PDF");
        String nome = pdf ? item.nome() : "documento-" + arquivoId + ".xml";
        try (var stream = arquivos.abrir(arquivoId)) {
            return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                    .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                            .filename(nome, StandardCharsets.UTF_8).build().toString())
                    .header("X-Content-Type-Options", "nosniff")
                    .header(HttpHeaders.CONTENT_TYPE, pdf ? "application/pdf" : "application/octet-stream")
                    .body(stream.readAllBytes());
        } catch (UncheckedIOException e) {
            throw new NaoEncontradoException("O arquivo original não está mais disponível.");
        }
    }
}
