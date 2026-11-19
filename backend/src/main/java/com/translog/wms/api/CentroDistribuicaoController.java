package com.translog.wms.api;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.wms.api.WmsRequests.EnderecoRequest;
import com.translog.wms.application.CentroDistribuicaoService;
import com.translog.wms.application.WmsViews.CentroView;
import com.translog.wms.application.WmsViews.DocaView;
import com.translog.wms.application.WmsViews.PosicaoView;
import com.translog.wms.domain.PosicaoEstoque.DadosPosicao;
import com.translog.wms.domain.StatusDoca;
import com.translog.wms.domain.TipoDoca;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Centros de distribuição, docas e posições de estoque (RF-07). Leitura para autenticados; escrita exige ARMAZEM_GERENCIAR. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "WMS - Armazém")
public class CentroDistribuicaoController {

    private static final String ARMAZEM = "hasAuthority('ARMAZEM_GERENCIAR')";

    public record CentroRequest(@NotBlank @Size(max = 100) String nome, boolean ativo,
            @NotNull @Valid EnderecoRequest endereco, @NotNull Long idEstabelecimento) {
    }

    public record DocaRequest(@NotBlank @Size(max = 20) String codigo, @NotNull TipoDoca tipo) {
    }

    public record AtualizarDocaRequest(@NotBlank @Size(max = 20) String codigo, @NotNull TipoDoca tipo,
            @NotNull StatusDoca status) {
    }

    public record PosicaoRequest(@NotBlank @Size(max = 30) String codigo, @NotBlank @Size(max = 10) String corredor,
            @NotBlank @Size(max = 10) String prateleira, @NotNull @Positive Integer nivel,
            @NotNull @Positive BigDecimal capacidadeMaxKg) {
        DadosPosicao dados() {
            return new DadosPosicao(codigo, corredor, prateleira, nivel, capacidadeMaxKg);
        }
    }

    private final CentroDistribuicaoService centros;

    public CentroDistribuicaoController(CentroDistribuicaoService centros) {
        this.centros = centros;
    }

    @GetMapping("/centros-distribuicao")
    @Operation(summary = "Lista os centros de distribuição (paginado)")
    public Page<CentroView> listar(Pageable pageable) {
        return centros.listar(pageable);
    }

    @GetMapping("/centros-distribuicao/{id}")
    @Operation(summary = "Detalha o centro de distribuição")
    public CentroView obter(@PathVariable Long id) {
        return centros.obter(id);
    }

    @PostMapping("/centros-distribuicao")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Cadastra o centro de distribuição (endereço inline, estabelecimento ativo)")
    public CentroView criar(@Valid @RequestBody CentroRequest pedido) {
        return centros.criar(pedido.nome(), pedido.endereco().dados(), pedido.idEstabelecimento());
    }

    @PutMapping("/centros-distribuicao/{id}")
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Edita o centro de distribuição (inclusive ativar ou inativar)")
    public CentroView atualizar(@PathVariable Long id, @Valid @RequestBody CentroRequest pedido) {
        return centros.atualizar(id, pedido.nome(), pedido.ativo(), pedido.endereco().dados(),
                pedido.idEstabelecimento());
    }

    @GetMapping("/centros-distribuicao/{id}/docas")
    @Operation(summary = "Lista as docas do centro")
    public List<DocaView> listarDocas(@PathVariable Long id) {
        return centros.listarDocas(id);
    }

    @PostMapping("/centros-distribuicao/{id}/docas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Cadastra uma doca (nasce LIVRE; o código é único no centro)")
    public DocaView criarDoca(@PathVariable Long id, @Valid @RequestBody DocaRequest pedido) {
        return centros.criarDoca(id, pedido.codigo(), pedido.tipo());
    }

    @PutMapping("/docas/{id}")
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Edita a doca e seu status (LIVRE, OCUPADA, INTERDITADA)")
    public DocaView atualizarDoca(@PathVariable Long id, @Valid @RequestBody AtualizarDocaRequest pedido) {
        return centros.atualizarDoca(id, pedido.codigo(), pedido.tipo(), pedido.status());
    }

    @DeleteMapping("/docas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Exclui a doca (recusado se já foi usada em movimentações)")
    public void excluirDoca(@PathVariable Long id) {
        centros.excluirDoca(id);
    }

    @GetMapping("/centros-distribuicao/{id}/posicoes")
    @Operation(summary = "Lista as posições de estoque do centro (paginado)")
    public Page<PosicaoView> listarPosicoes(@PathVariable Long id, Pageable pageable) {
        return centros.listarPosicoes(id, pageable);
    }

    @PostMapping("/centros-distribuicao/{id}/posicoes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Cadastra uma posição de estoque (o código é único no centro)")
    public PosicaoView criarPosicao(@PathVariable Long id, @Valid @RequestBody PosicaoRequest pedido) {
        return centros.criarPosicao(id, pedido.dados());
    }

    @PutMapping("/posicoes-estoque/{id}")
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Edita a posição de estoque")
    public PosicaoView atualizarPosicao(@PathVariable Long id, @Valid @RequestBody PosicaoRequest pedido) {
        return centros.atualizarPosicao(id, pedido.dados());
    }

    @DeleteMapping("/posicoes-estoque/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Exclui a posição (recusado se já guardou algum lote)")
    public void excluirPosicao(@PathVariable Long id) {
        centros.excluirPosicao(id);
    }
}
