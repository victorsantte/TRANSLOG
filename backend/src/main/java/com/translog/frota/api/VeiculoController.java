package com.translog.frota.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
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

import com.translog.comum.domain.Aptidao;
import com.translog.frota.application.FrotaViews.ApoliceView;
import com.translog.frota.application.FrotaViews.DocumentoView;
import com.translog.frota.application.FrotaViews.PlanoView;
import com.translog.frota.application.FrotaViews.VeiculoResumo;
import com.translog.frota.application.FrotaViews.VeiculoView;
import com.translog.frota.application.VeiculoService;
import com.translog.frota.domain.ApoliceSeguro.DadosApolice;
import com.translog.frota.domain.CriterioManutencao;
import com.translog.frota.domain.DadosVeiculo;
import com.translog.frota.domain.OrigemFrota;
import com.translog.frota.domain.PlanoManutencao.DadosPlano;
import com.translog.frota.domain.ProprietarioVeiculo.DadosProprietario;
import com.translog.frota.domain.TipoDocumentoVeiculo;
import com.translog.frota.domain.TipoVeiculo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Veículos (RF-12, RF-13) e planos de manutenção (RF-14). Veículo é identificado pelo public_id. */
@RestController
@RequestMapping("/api/v1/veiculos")
@Tag(name = "Frota")
public class VeiculoController {

    private static final String FROTA = "hasAuthority('FROTA_GERENCIAR')";
    private static final String MANUTENCAO = "hasAuthority('MANUTENCAO_GERENCIAR')";

    public record ProprietarioRequest(@NotBlank @Pattern(regexp = "[FJ]") String tipoPessoa,
            @NotBlank @Size(max = 14) String documento, @NotBlank @Size(max = 150) String nome,
            @Size(max = 8) String rntrc) {
        DadosProprietario dados() {
            return new DadosProprietario(tipoPessoa, documento, nome, rntrc);
        }
    }

    public record VeiculoRequest(@NotBlank @Size(max = 7) String placa, @NotBlank @Size(max = 11) String renavam,
            @NotBlank @Size(max = 17) String chassi, @NotBlank @Size(max = 50) String marca,
            @NotBlank @Size(max = 50) String modelo, @Min(1900) int anoFabricacao, @NotNull TipoVeiculo tipo,
            @NotNull OrigemFrota origemFrota, @NotNull @Positive BigDecimal capacidadeMaxKg,
            @NotNull @Positive BigDecimal capacidadeMaxM3, @PositiveOrZero int kmAtual, @Positive Integer taraKg,
            @Size(min = 2, max = 2) String ufLicenciamento, @Size(max = 2) String tipoRodado,
            @Size(max = 2) String tipoCarroceria, @Valid ProprietarioRequest proprietario, UUID veiculoAcopladoId) {
        DadosVeiculo dados() {
            return new DadosVeiculo(placa, renavam, chassi, marca, modelo, anoFabricacao, tipo, origemFrota,
                    capacidadeMaxKg, capacidadeMaxM3, kmAtual, taraKg, ufLicenciamento, tipoRodado,
                    tipoCarroceria);
        }

        DadosProprietario dadosProprietario() {
            return proprietario == null ? null : proprietario.dados();
        }
    }

    public record KmRequest(@PositiveOrZero int km) {
    }

    public record BloqueioRequest(@NotBlank @Size(max = 255) String motivo) {
    }

    public record DocumentoRequest(@NotNull TipoDocumentoVeiculo tipo, @Min(2000) int exercicio,
            @NotNull LocalDate dataVencimento) {
    }

    public record ApoliceRequest(@NotBlank @Size(max = 100) String seguradora,
            @NotBlank @Size(max = 40) String numeroApolice, @NotNull LocalDate dataInicio,
            @NotNull LocalDate dataVencimento, @NotNull @Positive BigDecimal valorCobertura) {
        DadosApolice dados() {
            return new DadosApolice(seguradora, numeroApolice, dataInicio, dataVencimento, valorCobertura);
        }
    }

    public record PlanoRequest(@NotBlank @Size(max = 150) String descricao, @NotNull CriterioManutencao criterio,
            @Positive Integer intervaloKm, @Positive Integer intervaloDias, @PositiveOrZero Integer kmUltimaManutencao,
            LocalDate dataUltimaManutencao) {
        DadosPlano dados() {
            return new DadosPlano(descricao, criterio, intervaloKm, intervaloDias, kmUltimaManutencao,
                    dataUltimaManutencao);
        }
    }

    private final VeiculoService veiculos;

    public VeiculoController(VeiculoService veiculos) {
        this.veiculos = veiculos;
    }

    @GetMapping
    @Operation(summary = "Lista veículos (paginado)")
    public Page<VeiculoResumo> listar(Pageable pageable) {
        return veiculos.listar(pageable);
    }

    @GetMapping("/aptos")
    @Operation(summary = "Lista os veículos disponíveis e aptos para viagem")
    public List<VeiculoResumo> aptos() {
        return veiculos.aptos();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha o veículo com documentos, apólices e planos")
    public VeiculoView obter(@PathVariable UUID id) {
        return veiculos.obter(id);
    }

    @GetMapping("/{id}/aptidao")
    @Operation(summary = "Verifica a aptidão do veículo para viagem, com os motivos de bloqueio (RN-10, RN-11)")
    public Aptidao aptidao(@PathVariable UUID id) {
        return veiculos.aptidao(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FROTA)
    @Operation(summary = "Cadastra o veículo (proprietário obrigatório se terceirizado)")
    public VeiculoView criar(@Valid @RequestBody VeiculoRequest pedido) {
        return veiculos.criar(pedido.dados(), pedido.dadosProprietario(), pedido.veiculoAcopladoId());
    }

    @PutMapping("/{id}")
    @PreAuthorize(FROTA)
    @Operation(summary = "Edita os dados cadastrais do veículo")
    public VeiculoView atualizar(@PathVariable UUID id, @Valid @RequestBody VeiculoRequest pedido) {
        return veiculos.atualizar(id, pedido.dados(), pedido.dadosProprietario(), pedido.veiculoAcopladoId());
    }

    public record FiscalVeiculo(@Positive Integer taraKg, @Pattern(regexp = "0[1-6]") String tipoRodado,
            @Pattern(regexp = "0[0-5]") String tipoCarroceria, @Size(max = 8) String rntrc,
            @NotNull Long version) {}

    @PutMapping("/{id}/dados-fiscais")
    @PreAuthorize(FROTA)
    public VeiculoView fiscal(@PathVariable UUID id, @Valid @RequestBody FiscalVeiculo dados) {
        return veiculos.fiscal(id, dados.taraKg(), dados.tipoRodado(), dados.tipoCarroceria(),
                dados.rntrc(), dados.version());
    }

    @PutMapping("/{id}/km")
    @PreAuthorize(FROTA)
    @Operation(summary = "Atualiza o km atual (recalcula o status dos planos de manutenção)")
    public VeiculoView atualizarKm(@PathVariable UUID id, @Valid @RequestBody KmRequest pedido) {
        return veiculos.atualizarKm(id, pedido.km());
    }

    @PostMapping("/{id}/bloquear")
    @PreAuthorize(FROTA)
    @Operation(summary = "Bloqueia o veículo (o motivo é obrigatório)")
    public VeiculoView bloquear(@PathVariable UUID id, @Valid @RequestBody BloqueioRequest pedido) {
        return veiculos.bloquear(id, pedido.motivo());
    }

    @PostMapping("/{id}/liberar")
    @PreAuthorize(FROTA)
    @Operation(summary = "Remove o bloqueio; recusado enquanto houver OS aberta (RN-11)")
    public VeiculoView liberar(@PathVariable UUID id) {
        return veiculos.liberar(id);
    }

    @PostMapping("/{id}/inativar")
    @PreAuthorize(FROTA)
    @Operation(summary = "Inativa o veículo")
    public VeiculoView inativar(@PathVariable UUID id) {
        return veiculos.inativar(id);
    }

    @PostMapping("/{id}/reativar")
    @PreAuthorize(FROTA)
    @Operation(summary = "Reativa um veículo inativo")
    public VeiculoView reativar(@PathVariable UUID id) {
        return veiculos.reativar(id);
    }

    @PostMapping("/{id}/documentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FROTA)
    @Operation(summary = "Registra IPVA ou licenciamento; a situação é calculada pelo vencimento")
    public DocumentoView registrarDocumento(@PathVariable UUID id, @Valid @RequestBody DocumentoRequest pedido) {
        return veiculos.registrarDocumento(id, pedido.tipo(), pedido.exercicio(), pedido.dataVencimento());
    }

    @PostMapping("/{id}/documentos/consultar")
    @PreAuthorize(FROTA)
    @Operation(summary = "Valida a documentação com dados simulados (sem órgão real)")
    public List<DocumentoView> consultarDocumentos(@PathVariable UUID id) {
        return veiculos.consultarDocumentos(id);
    }

    @PostMapping("/{id}/apolices")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(FROTA)
    @Operation(summary = "Registra a apólice de seguro")
    public ApoliceView adicionarApolice(@PathVariable UUID id, @Valid @RequestBody ApoliceRequest pedido) {
        return veiculos.adicionarApolice(id, pedido.dados());
    }

    @GetMapping("/{id}/planos")
    @Operation(summary = "Lista os planos de manutenção do veículo")
    public List<PlanoView> listarPlanos(@PathVariable UUID id) {
        return veiculos.listarPlanos(id);
    }

    @PostMapping("/{id}/planos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(MANUTENCAO)
    @Operation(summary = "Cria o plano de manutenção preventiva (calcula próxima data e km)")
    public PlanoView adicionarPlano(@PathVariable UUID id, @Valid @RequestBody PlanoRequest pedido) {
        return veiculos.adicionarPlano(id, pedido.dados());
    }
}
