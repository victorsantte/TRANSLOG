package com.translog.comercial.api;

import java.math.BigDecimal;
import java.time.LocalDate;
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

import com.translog.comercial.application.ClienteService;
import com.translog.comercial.application.ClienteService.DadosTabela;
import com.translog.comercial.application.ClienteViews.ClienteResumo;
import com.translog.comercial.application.ClienteViews.ClienteView;
import com.translog.comercial.application.ClienteViews.ContratoView;
import com.translog.comercial.application.ClienteViews.TabelaFreteView;
import com.translog.comercial.domain.ClienteEmbarcador.DadosCliente;
import com.translog.comercial.domain.ContatoCliente.DadosContato;
import com.translog.comercial.domain.ContratoCliente.DadosContrato;
import com.translog.comercial.domain.DadosRegra;
import com.translog.comercial.domain.ResultadoFrete;
import com.translog.comercial.domain.StatusContrato;
import com.translog.comercial.domain.TipoCalculo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Clientes embarcadores (RF-03) e tabelas de frete (RF-04). Contratos e precificação só para Financeiro e
 * Diretoria (RN-02, D9): exigem PRECIFICACAO_GERENCIAR.
 */
@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes e contratos")
public class ClienteController {

    private static final String PRECIFICACAO = "hasAuthority('PRECIFICACAO_GERENCIAR')";
    private static final String CLIENTE = "hasAuthority('CLIENTE_GERENCIAR')";

    public record ClienteRequest(@NotBlank @Size(max = 150) String razaoSocial,
            @NotBlank @Size(max = 150) String nomeFantasia, @NotBlank @Size(min = 14, max = 14) String cnpj,
            @NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(max = 20) String telefone,
            Boolean ativo) {
        DadosCliente dados() {
            return new DadosCliente(razaoSocial, nomeFantasia, cnpj, email, telefone, ativo == null || ativo);
        }
    }

    public record ContatoRequest(@NotBlank @Size(max = 100) String nome, @NotBlank @Size(max = 60) String cargo,
            @NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(max = 20) String telefone,
            Boolean principal) {
        DadosContato dados() {
            return new DadosContato(nome, cargo, email, telefone, Boolean.TRUE.equals(principal));
        }
    }

    public record RegraRequest(@NotNull TipoCalculo tipoCalculo, @NotBlank @Size(min = 2, max = 2) String ufOrigem,
            @NotBlank @Size(min = 2, max = 2) String ufDestino, @NotNull @PositiveOrZero BigDecimal pesoMinKg,
            @NotNull @PositiveOrZero BigDecimal pesoMaxKg, @PositiveOrZero BigDecimal valorBase,
            @PositiveOrZero BigDecimal valorPorKm, @PositiveOrZero BigDecimal valorPorKg,
            @DecimalMin("0") @DecimalMax("100") BigDecimal percentualAdValorem) {
        DadosRegra dados() {
            return new DadosRegra(tipoCalculo, ufOrigem, ufDestino, pesoMinKg, pesoMaxKg, valorBase, valorPorKm,
                    valorPorKg, percentualAdValorem);
        }
    }

    public record TabelaFreteRequest(@NotBlank @Size(max = 100) String nome, @NotNull LocalDate vigenciaInicio,
            LocalDate vigenciaFim, Boolean ativa, @NotEmpty @Valid List<RegraRequest> regras) {
        DadosTabela dados() {
            return new DadosTabela(nome, vigenciaInicio, vigenciaFim, ativa == null || ativa,
                    regras.stream().map(RegraRequest::dados).toList());
        }
    }

    public record ContratoRequest(@NotBlank @Size(max = 30) String numeroContrato, @NotNull LocalDate dataInicio,
            LocalDate dataFim, @Positive int prazoSlaHoras,
            @DecimalMin("0") @DecimalMax("100") BigDecimal percentualAlertaSla,
            @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal percentualMultaAtraso, StatusContrato status) {
        DadosContrato dados() {
            return new DadosContrato(numeroContrato, dataInicio, dataFim, prazoSlaHoras, percentualAlertaSla,
                    percentualMultaAtraso, status == null ? StatusContrato.ATIVO : status);
        }
    }

    public record CriarClienteRequest(@NotNull @Valid ClienteRequest cliente, @Valid List<ContatoRequest> contatos,
            @NotNull @Valid ContratoRequest contrato, @NotNull @Valid TabelaFreteRequest tabelaFrete) {
    }

    public record ContatosRequest(@NotNull @Valid List<ContatoRequest> contatos) {
    }

    public record CriarContratoRequest(@NotNull @Valid ContratoRequest contrato,
            @Valid TabelaFreteRequest tabelaFrete) {
    }

    public record CalcularFreteRequest(@NotBlank @Size(min = 2, max = 2) String ufOrigem,
            @NotBlank @Size(min = 2, max = 2) String ufDestino, @NotNull @Positive BigDecimal pesoKg,
            @NotNull @PositiveOrZero BigDecimal distanciaKm, @PositiveOrZero BigDecimal valorMercadoria,
            LocalDate data) {
    }

    private final ClienteService clientes;

    public ClienteController(ClienteService clientes) {
        this.clientes = clientes;
    }

    @GetMapping
    @Operation(summary = "Lista clientes embarcadores (paginado)")
    public Page<ClienteResumo> listar(Pageable pageable) {
        return clientes.listar(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha o cliente com contatos, contratos, tabelas de frete e regras")
    public ClienteView obter(@PathVariable Long id) {
        return clientes.obter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CLIENTE + " and " + PRECIFICACAO)
    @Operation(summary = "Cadastra o cliente com contrato e ao menos uma tabela de frete válida (RF-03)")
    public ClienteView criar(@Valid @RequestBody CriarClienteRequest pedido) {
        List<DadosContato> contatos = pedido.contatos() == null ? List.of()
                : pedido.contatos().stream().map(ContatoRequest::dados).toList();
        return clientes.criar(pedido.cliente().dados(), contatos, pedido.contrato().dados(),
                pedido.tabelaFrete().dados());
    }

    @PutMapping("/{id}")
    @PreAuthorize(CLIENTE)
    @Operation(summary = "Edita os dados cadastrais do cliente")
    public ClienteView atualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest pedido) {
        return clientes.atualizar(id, pedido.dados());
    }

    @PutMapping("/{id}/contatos")
    @PreAuthorize(CLIENTE)
    @Operation(summary = "Substitui a lista de contatos do cliente")
    public ClienteView substituirContatos(@PathVariable Long id, @Valid @RequestBody ContatosRequest pedido) {
        return clientes.substituirContatos(id, pedido.contatos().stream().map(ContatoRequest::dados).toList());
    }

    @PostMapping("/{id}/contratos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(PRECIFICACAO)
    @Operation(summary = "Cadastra um contrato (SLA em horas, percentuais de alerta e multa) e, opcionalmente, uma tabela")
    public ContratoView criarContrato(@PathVariable Long id, @Valid @RequestBody CriarContratoRequest pedido) {
        DadosTabela tabela = pedido.tabelaFrete() == null ? null : pedido.tabelaFrete().dados();
        return clientes.criarContrato(id, pedido.contrato().dados(), tabela);
    }

    @PutMapping("/{id}/contratos/{idContrato}")
    @PreAuthorize(PRECIFICACAO)
    @Operation(summary = "Altera um contrato")
    public ContratoView atualizarContrato(@PathVariable Long id, @PathVariable Long idContrato,
            @Valid @RequestBody ContratoRequest pedido) {
        return clientes.atualizarContrato(id, idContrato, pedido.dados());
    }

    @PostMapping("/{id}/contratos/{idContrato}/tabelas-frete")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(PRECIFICACAO)
    @Operation(summary = "Cadastra uma tabela de frete com suas regras (RF-04)")
    public TabelaFreteView criarTabela(@PathVariable Long id, @PathVariable Long idContrato,
            @Valid @RequestBody TabelaFreteRequest pedido) {
        return clientes.criarTabela(id, idContrato, pedido.dados());
    }

    @PutMapping("/{id}/contratos/{idContrato}/tabelas-frete/{idTabela}")
    @PreAuthorize(PRECIFICACAO)
    @Operation(summary = "Edita a tabela de frete; as regras enviadas substituem as atuais (RF-04)")
    public TabelaFreteView atualizarTabela(@PathVariable Long id, @PathVariable Long idContrato,
            @PathVariable Long idTabela, @Valid @RequestBody TabelaFreteRequest pedido) {
        return clientes.atualizarTabela(id, idContrato, idTabela, pedido.dados());
    }

    @DeleteMapping("/{id}/contratos/{idContrato}/tabelas-frete/{idTabela}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(PRECIFICACAO)
    @Operation(summary = "Exclui a tabela de frete (o cliente mantém ao menos uma tabela válida)")
    public void excluirTabela(@PathVariable Long id, @PathVariable Long idContrato, @PathVariable Long idTabela) {
        clientes.excluirTabela(id, idContrato, idTabela);
    }

    @PostMapping("/{id}/frete/calcular")
    @PreAuthorize("hasAnyAuthority('PRECIFICACAO_GERENCIAR','FATURAMENTO_EMITIR','CLIENTE_GERENCIAR')")
    @Operation(summary = "Simula o cálculo de frete com as tabelas vigentes do cliente")
    public ResultadoFrete calcularFrete(@PathVariable Long id, @Valid @RequestBody CalcularFreteRequest pedido) {
        return clientes.calcularFrete(id, pedido.ufOrigem(), pedido.ufDestino(), pedido.pesoKg(),
                pedido.distanciaKm(), pedido.valorMercadoria(), pedido.data());
    }
}
