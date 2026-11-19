package com.translog.financeiro.api;

import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.translog.financeiro.application.CiotEValeService;
import com.translog.financeiro.application.CiotEValeService.RegistrarCiot;
import com.translog.financeiro.application.CiotEValeService.RegistrarVale;
import com.translog.financeiro.application.CustoService;
import com.translog.financeiro.application.CustoService.EstimativaDiesel;
import com.translog.financeiro.application.CustoService.NovoCusto;
import com.translog.financeiro.application.CustoService.Realizado;
import com.translog.financeiro.application.DocumentoFiscalService;
import com.translog.financeiro.application.DocumentoFiscalService.RegistrarDocumento;
import com.translog.financeiro.application.EspelhoFiscalService;
import com.translog.financeiro.application.FaturamentoService;
import com.translog.financeiro.application.FaturamentoService.FiltroFaturamento;
import com.translog.financeiro.application.FinanceiroViews.CiotView;
import com.translog.financeiro.application.FinanceiroViews.CustoView;
import com.translog.financeiro.application.FinanceiroViews.CustosDaViagem;
import com.translog.financeiro.application.FinanceiroViews.DocumentoFiscalView;
import com.translog.financeiro.application.FinanceiroViews.EspelhoResumo;
import com.translog.financeiro.application.FinanceiroViews.EspelhoView;
import com.translog.financeiro.application.FinanceiroViews.FaturamentoView;
import com.translog.financeiro.application.FinanceiroViews.LancamentoView;
import com.translog.financeiro.application.FinanceiroViews.ValePedagioView;
import com.translog.financeiro.application.LancamentoService;
import com.translog.financeiro.application.LancamentoService.FiltroLancamentos;
import com.translog.financeiro.application.LancamentoService.Liquidar;
import com.translog.financeiro.domain.StatusLancamento;
import com.translog.financeiro.domain.TipoCusto;
import com.translog.financeiro.domain.TipoDocumentoFiscal;
import com.translog.financeiro.domain.TipoLancamento;
import com.translog.iam.application.UsuarioAtual;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** API do contexto financeiro (RF-20 a RF-24, RN-16). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Financeiro")
public class FinanceiroController {

    private static final String FATURAR = "hasAuthority('FATURAMENTO_EMITIR')";
    private static final String CONTAS = "hasAnyAuthority('CONTAS_CONSULTAR','RELATORIO_FINANCEIRO')";
    private static final String FISCAL = "hasAuthority('FISCAL_GERENCIAR')";
    private static final String CONSOLIDADO = "hasAnyAuthority('CONTAS_CONSULTAR','FATURAMENTO_EMITIR',"
            + "'RELATORIO_FINANCEIRO')";

    public record NovoCustoRequest(@NotNull TipoCusto tipo, @NotNull String descricao,
            @NotNull BigDecimal valorEstimado, BigDecimal consumoDieselLitros) {
    }

    public record DieselRequest(@NotNull BigDecimal kmPorLitro, @NotNull BigDecimal precoLitro) {
    }

    public record RealizadoRequest(@NotNull BigDecimal valorRealizado, LocalDate dataVencimento) {
    }

    public record LiquidarRequest(@NotNull LocalDate dataLiquidacao) {
    }

    public record CiotRequest(@NotNull String numero, @NotNull BigDecimal valor) {
    }

    public record ValeRequest(@NotNull String numero, @NotNull BigDecimal valor) {
    }

    public record DocumentoRequest(@NotNull TipoDocumentoFiscal tipo, @NotNull String serie, @NotNull Integer numero,
            @NotNull String chaveAcesso, @NotNull String protocolo, @NotNull Instant dataEmissao,
            Instant dataAutorizacao, @NotNull BigDecimal valorTotal, UUID pedidoId, UUID documentoPaiId) {
    }

    private final CustoService custos;
    private final FaturamentoService faturamentos;
    private final LancamentoService lancamentos;
    private final EspelhoFiscalService espelhos;
    private final DocumentoFiscalService documentos;
    private final CiotEValeService ciotEVale;
    private final UsuarioAtual usuarioAtual;

    public FinanceiroController(CustoService custos, FaturamentoService faturamentos, LancamentoService lancamentos,
            EspelhoFiscalService espelhos, DocumentoFiscalService documentos, CiotEValeService ciotEVale,
            UsuarioAtual usuarioAtual) {
        this.custos = custos;
        this.faturamentos = faturamentos;
        this.lancamentos = lancamentos;
        this.espelhos = espelhos;
        this.documentos = documentos;
        this.ciotEVale = ciotEVale;
        this.usuarioAtual = usuarioAtual;
    }

    @GetMapping("/viagens/{viagemId}/custos")
    @PreAuthorize(CONSOLIDADO)
    @Operation(summary = "Lista custos da viagem (RN-16)")
    public CustosDaViagem listarCustos(@PathVariable UUID viagemId) {
        return custos.listar(viagemId);
    }

    @PostMapping("/viagens/{viagemId}/custos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FISCAL)
    public CustoView criarCusto(@PathVariable UUID viagemId, @Valid @RequestBody NovoCustoRequest corpo) {
        return custos.registrar(viagemId,
                new NovoCusto(corpo.tipo(), corpo.descricao(), corpo.valorEstimado(), corpo.consumoDieselLitros()));
    }

    @PostMapping("/viagens/{viagemId}/custos/diesel-estimado")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FISCAL)
    public CustoView estimarDiesel(@PathVariable UUID viagemId, @Valid @RequestBody DieselRequest corpo) {
        return custos.estimarDiesel(viagemId, new EstimativaDiesel(corpo.kmPorLitro(), corpo.precoLitro()));
    }

    @PutMapping("/viagens/{viagemId}/custos/{idCusto}/realizado")
    @PreAuthorize(FISCAL)
    public CustoView registrarRealizado(@PathVariable UUID viagemId, @PathVariable Long idCusto,
            @Valid @RequestBody RealizadoRequest corpo) {
        return custos.registrarRealizado(viagemId, idCusto, new Realizado(corpo.valorRealizado(), corpo.dataVencimento()));
    }

    @GetMapping("/faturamentos")
    @PreAuthorize(CONSOLIDADO)
    public Page<FaturamentoView> listarFaturamentos(@RequestParam(required = false) Long idCliente,
            @RequestParam(required = false) Long idViagem,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return faturamentos.listar(new FiltroFaturamento(idCliente, idViagem), pageable);
    }

    @GetMapping("/faturamentos/{id}")
    @PreAuthorize(CONSOLIDADO)
    public FaturamentoView obterFaturamento(@PathVariable UUID id) {
        return faturamentos.obter(id);
    }

    @PostMapping("/faturamentos/{id}/cancelar")
    @PreAuthorize(FATURAR)
    public FaturamentoView cancelarFaturamento(@PathVariable UUID id) {
        return faturamentos.cancelar(id, usuarioAtual.exigir().id());
    }

    @GetMapping("/lancamentos")
    @PreAuthorize(CONTAS)
    public Page<LancamentoView> listarLancamentos(@RequestParam(required = false) StatusLancamento status,
            @RequestParam(required = false) TipoLancamento tipo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoDe,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate vencimentoAte,
            @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return lancamentos.listar(new FiltroLancamentos(status, tipo, vencimentoDe, vencimentoAte), pageable);
    }

    @PutMapping("/lancamentos/{id}/liquidar")
    @PreAuthorize(CONTAS)
    public LancamentoView liquidar(@PathVariable Long id, @Valid @RequestBody LiquidarRequest corpo) {
        return lancamentos.liquidar(id, new Liquidar(corpo.dataLiquidacao()));
    }

    @PostMapping("/viagens/{viagemId}/espelho-fiscal")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FISCAL)
    @Operation(summary = "Gera espelho fiscal para viagem PLANEJADA (D10)")
    public EspelhoView gerarEspelho(@PathVariable UUID viagemId) {
        return espelhos.gerar(viagemId);
    }

    @GetMapping("/viagens/{viagemId}/espelhos-fiscais")
    @PreAuthorize(FISCAL)
    public List<EspelhoResumo> listarEspelhos(@PathVariable UUID viagemId) {
        return espelhos.listarDaViagem(viagemId);
    }

    @GetMapping("/espelhos-fiscais/{id}")
    @PreAuthorize(FISCAL)
    public EspelhoView obterEspelho(@PathVariable UUID id) {
        return espelhos.obter(id);
    }

    @GetMapping("/espelhos-fiscais/{id}/pdf")
    @PreAuthorize(FISCAL)
    @Operation(summary = "Baixa o PDF do espelho fiscal")
    public ResponseEntity<InputStreamResource> pdfDoEspelho(@PathVariable UUID id) {
        InputStream pdf = espelhos.abrirPdf(id);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"espelho.pdf\"")
                .contentType(MediaType.APPLICATION_PDF).body(new InputStreamResource(pdf));
    }

    @GetMapping("/viagens/{viagemId}/documentos-fiscais")
    @PreAuthorize(FISCAL)
    public List<DocumentoFiscalView> listarDocumentos(@PathVariable UUID viagemId) {
        return documentos.listarDaViagem(viagemId);
    }

    @PostMapping(path = "/viagens/{viagemId}/documentos-fiscais", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FISCAL)
    public DocumentoFiscalView registrarDocumento(@PathVariable UUID viagemId,
            @Valid @RequestPart("dados") DocumentoRequest corpo, @RequestPart(value = "xml", required = false) MultipartFile xml) {
        return documentos.registrar(new RegistrarDocumento(corpo.tipo(), corpo.serie(), corpo.numero(),
                corpo.chaveAcesso(), corpo.protocolo(), corpo.dataEmissao(), corpo.dataAutorizacao(), corpo.valorTotal(),
                viagemId, corpo.pedidoId(), corpo.documentoPaiId()), xml);
    }

    @PostMapping("/documentos-fiscais/{id}/cancelar")
    @PreAuthorize(FISCAL)
    public DocumentoFiscalView cancelarDocumento(@PathVariable UUID id) {
        return documentos.cancelar(id);
    }

    @PostMapping("/viagens/{viagemId}/ciot")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FISCAL)
    public CiotView registrarCiot(@PathVariable UUID viagemId, @Valid @RequestBody CiotRequest corpo) {
        return ciotEVale.registrarCiot(viagemId, new RegistrarCiot(corpo.numero(), corpo.valor()));
    }

    @GetMapping("/viagens/{viagemId}/ciot")
    @PreAuthorize(FISCAL)
    public CiotView obterCiot(@PathVariable UUID viagemId) {
        return ciotEVale.consultarCiot(viagemId);
    }

    @PostMapping("/viagens/{viagemId}/vales-pedagio")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FISCAL)
    public ValePedagioView registrarVale(@PathVariable UUID viagemId, @Valid @RequestBody ValeRequest corpo) {
        return ciotEVale.registrarVale(viagemId, new RegistrarVale(corpo.numero(), corpo.valor()));
    }

    @GetMapping("/viagens/{viagemId}/vales-pedagio")
    @PreAuthorize(FISCAL)
    public List<ValePedagioView> listarVales(@PathVariable UUID viagemId) {
        return ciotEVale.listarVales(viagemId);
    }
}