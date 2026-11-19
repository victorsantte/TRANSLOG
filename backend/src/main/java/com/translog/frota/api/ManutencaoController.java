package com.translog.frota.api;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.translog.frota.application.FrotaViews.OrdemServicoView;
import com.translog.frota.application.FrotaViews.PecaView;
import com.translog.frota.application.ManutencaoService;
import com.translog.frota.application.ManutencaoService.DadosOrdemServico;
import com.translog.frota.domain.CategoriaPeca;
import com.translog.frota.domain.Peca.DadosPeca;
import com.translog.frota.domain.TipoOrdemServico;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Ordens de serviço e estoque de peças (RF-15). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Manutenção")
@PreAuthorize("hasAuthority('MANUTENCAO_GERENCIAR')")
public class ManutencaoController {

    public record OrdemServicoRequest(@NotNull UUID veiculoId, @NotNull TipoOrdemServico tipo,
            @NotBlank String descricao, Boolean defeitoCritico, Long planoId) {
        DadosOrdemServico dados() {
            return new DadosOrdemServico(veiculoId, tipo, descricao, Boolean.TRUE.equals(defeitoCritico), planoId);
        }
    }

    public record ItemRequest(@NotNull Long pecaId, @Positive int quantidade) {
    }

    public record PecaRequest(@NotBlank @Size(max = 30) String codigo, @NotBlank @Size(max = 150) String descricao,
            @NotNull CategoriaPeca categoria, @PositiveOrZero int quantidadeEstoque,
            @PositiveOrZero int estoqueMinimo, @NotNull @PositiveOrZero BigDecimal custoUnitario) {
        DadosPeca dados() {
            return new DadosPeca(codigo, descricao, categoria, quantidadeEstoque, estoqueMinimo, custoUnitario);
        }
    }

    private final ManutencaoService manutencao;

    public ManutencaoController(ManutencaoService manutencao) {
        this.manutencao = manutencao;
    }

    @GetMapping("/ordens-servico")
    @Operation(summary = "Lista ordens de serviço (paginado)")
    public Page<OrdemServicoView> listarOrdens(Pageable pageable) {
        return manutencao.listarOrdens(pageable);
    }

    @GetMapping("/ordens-servico/{id}")
    @Operation(summary = "Detalha a ordem de serviço com os itens")
    public OrdemServicoView obterOrdem(@PathVariable Long id) {
        return manutencao.obterOrdem(id);
    }

    @PostMapping("/ordens-servico")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Abre OS; defeito crítico bloqueia o veículo; a preventiva exige o plano")
    public OrdemServicoView abrirOrdem(@Valid @RequestBody OrdemServicoRequest pedido) {
        return manutencao.abrirOrdem(pedido.dados());
    }

    @PostMapping("/ordens-servico/{id}/iniciar")
    @Operation(summary = "Inicia a OS (ABERTA para EM_ANDAMENTO)")
    public OrdemServicoView iniciarOrdem(@PathVariable Long id) {
        return manutencao.iniciarOrdem(id);
    }

    @PostMapping("/ordens-servico/{id}/itens")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra a baixa de uma peça na OS; o estoque não pode ficar negativo")
    public OrdemServicoView registrarItem(@PathVariable Long id, @Valid @RequestBody ItemRequest pedido) {
        return manutencao.registrarItem(id, pedido.pecaId(), pedido.quantidade());
    }

    @PostMapping("/ordens-servico/{id}/concluir")
    @Operation(summary = "Conclui a OS; a preventiva atualiza o plano de manutenção")
    public OrdemServicoView concluirOrdem(@PathVariable Long id) {
        return manutencao.concluirOrdem(id);
    }

    @PostMapping("/ordens-servico/{id}/cancelar")
    @Operation(summary = "Cancela a OS")
    public OrdemServicoView cancelarOrdem(@PathVariable Long id) {
        return manutencao.cancelarOrdem(id);
    }

    @GetMapping("/pecas")
    @Operation(summary = "Lista peças e estoque (paginado)")
    public Page<PecaView> listarPecas(Pageable pageable) {
        return manutencao.listarPecas(pageable);
    }

    @GetMapping("/pecas/{id}")
    @Operation(summary = "Obtém uma peça")
    public PecaView obterPeca(@PathVariable Long id) {
        return manutencao.obterPeca(id);
    }

    @PostMapping("/pecas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra uma peça ou pneu")
    public PecaView criarPeca(@Valid @RequestBody PecaRequest pedido) {
        return manutencao.criarPeca(pedido.dados());
    }

    @PutMapping("/pecas/{id}")
    @Operation(summary = "Edita a peça (inclui ajuste de estoque)")
    public PecaView atualizarPeca(@PathVariable Long id, @Valid @RequestBody PecaRequest pedido) {
        return manutencao.atualizarPeca(id, pedido.dados());
    }
}
