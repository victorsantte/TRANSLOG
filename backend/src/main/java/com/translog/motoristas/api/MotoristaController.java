package com.translog.motoristas.api;

import java.math.BigDecimal;
import java.time.Instant;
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
import com.translog.motoristas.application.MotoristaService;
import com.translog.motoristas.application.MotoristaViews.DocumentoMotoristaView;
import com.translog.motoristas.application.MotoristaViews.EscalaDescansoView;
import com.translog.motoristas.application.MotoristaViews.MotoristaResumo;
import com.translog.motoristas.application.MotoristaViews.MotoristaView;
import com.translog.motoristas.application.MotoristaViews.RegistroJornadaView;
import com.translog.motoristas.application.MotoristaViews.SituacaoJornadaView;
import com.translog.motoristas.domain.CategoriaCnh;
import com.translog.motoristas.domain.DadosDocumentoMotorista;
import com.translog.motoristas.domain.DadosMotorista;
import com.translog.motoristas.domain.TipoDocumentoMotorista;
import com.translog.motoristas.domain.TipoRegistroJornada;
import com.translog.motoristas.domain.TipoVinculo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Motoristas (RF-16, RF-17) e jornada (RF-18). Motorista é identificado pelo public_id; dados de CNH só para
 * quem tem MOTORISTA_GERENCIAR ou para o próprio motorista (NF-02).
 */
@RestController
@RequestMapping("/api/v1/motoristas")
@Tag(name = "Motoristas")
public class MotoristaController {

    private static final String GERENCIAR = "hasAuthority('MOTORISTA_GERENCIAR')";
    private static final String JORNADA = "hasAuthority('JORNADA_GERENCIAR')";
    private static final String SELECAO = "hasAnyAuthority('MOTORISTA_GERENCIAR','VIAGEM_GERENCIAR')";

    public record MotoristaRequest(@NotBlank @Size(max = 100) String nome, @NotBlank @Size(max = 14) String cpf,
            @NotBlank @Size(max = 20) String telefone, @NotBlank @Email @Size(max = 150) String email,
            @NotNull TipoVinculo tipoVinculo, @Size(max = 150) String empresaTerceirizada, Long idRegraJornada) {
        DadosMotorista dados() {
            return new DadosMotorista(nome, cpf, telefone, email, tipoVinculo, empresaTerceirizada);
        }
    }

    public record CriarMotoristaRequest(@NotNull Long idUsuario, @NotBlank @Size(max = 100) String nome,
            @NotBlank @Size(max = 14) String cpf, @NotBlank @Size(max = 20) String telefone,
            @NotBlank @Email @Size(max = 150) String email, @NotNull TipoVinculo tipoVinculo,
            @Size(max = 150) String empresaTerceirizada, Long idRegraJornada) {
        DadosMotorista dados() {
            return new DadosMotorista(nome, cpf, telefone, email, tipoVinculo, empresaTerceirizada);
        }
    }

    public record InaptidaoRequest(@NotBlank @Size(max = 255) String motivo) {
    }

    public record DocumentoRequest(@NotNull TipoDocumentoMotorista tipo, @NotBlank @Size(max = 30) String numero,
            CategoriaCnh categoria, LocalDate dataEmissao, @NotNull LocalDate dataValidade) {
        DadosDocumentoMotorista dados() {
            return new DadosDocumentoMotorista(tipo, numero, categoria, dataEmissao, dataValidade);
        }
    }

    public record JornadaRequest(@NotNull TipoRegistroJornada tipoRegistro, @NotNull Instant dataInicio,
            Instant dataFim, @PositiveOrZero BigDecimal horasDirigidas, @NotNull UUID viagemId) {
    }

    public record InicioDescansoRequest(Instant dataInicio) {
    }

    public record FimDescansoRequest(Instant dataFim) {
    }

    private final MotoristaService motoristas;

    public MotoristaController(MotoristaService motoristas) {
        this.motoristas = motoristas;
    }

    @GetMapping
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Lista motoristas (paginado, sem dados de CNH)")
    public Page<MotoristaResumo> listar(Pageable pageable) {
        return motoristas.listar(pageable);
    }

    @GetMapping("/aptos")
    @PreAuthorize(SELECAO)
    @Operation(summary = "Lista os motoristas aptos para a seleção em viagem (RF-16)")
    public List<MotoristaResumo> aptos() {
        return motoristas.aptos();
    }

    @GetMapping("/meu")
    @Operation(summary = "Ficha do motorista vinculado ao usuário autenticado")
    public MotoristaView minhaFicha() {
        return motoristas.minhaFicha();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ficha do motorista (gestor ou o próprio motorista)")
    public MotoristaView obter(@PathVariable UUID id) {
        return motoristas.obter(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Cadastra o motorista vinculado a um usuário (CPF válido e único)")
    public MotoristaView criar(@Valid @RequestBody CriarMotoristaRequest pedido) {
        return motoristas.criar(pedido.dados(), pedido.idUsuario(), pedido.idRegraJornada());
    }

    @PutMapping("/{id}")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Edita o cadastro do motorista")
    public MotoristaView atualizar(@PathVariable UUID id, @Valid @RequestBody MotoristaRequest pedido) {
        return motoristas.atualizar(id, pedido.dados(), pedido.idRegraJornada());
    }

    @PostMapping("/{id}/inapto")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Marca o motorista como inapto (o motivo é obrigatório)")
    public MotoristaView marcarInapto(@PathVariable UUID id, @Valid @RequestBody InaptidaoRequest pedido) {
        return motoristas.marcarInapto(id, pedido.motivo());
    }

    @PostMapping("/{id}/apto")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Remove a marcação de inaptidão")
    public MotoristaView marcarApto(@PathVariable UUID id) {
        return motoristas.marcarApto(id);
    }

    @PostMapping("/{id}/inativar")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Inativa o motorista")
    public MotoristaView inativar(@PathVariable UUID id) {
        return motoristas.inativar(id);
    }

    @PostMapping("/{id}/reativar")
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Reativa o motorista")
    public MotoristaView reativar(@PathVariable UUID id) {
        return motoristas.reativar(id);
    }

    @GetMapping("/{id}/documentos")
    @Operation(summary = "Documentos (CNH e exame toxicológico) - só perfis autorizados ou o próprio motorista")
    public List<DocumentoMotoristaView> listarDocumentos(@PathVariable UUID id) {
        return motoristas.listarDocumentos(id);
    }

    @PostMapping("/{id}/documentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(GERENCIAR)
    @Operation(summary = "Registra CNH ou exame toxicológico com a validade")
    public DocumentoMotoristaView adicionarDocumento(@PathVariable UUID id,
            @Valid @RequestBody DocumentoRequest pedido) {
        return motoristas.adicionarDocumento(id, pedido.dados());
    }

    @GetMapping("/{id}/aptidao")
    @PreAuthorize(SELECAO)
    @Operation(summary = "Verifica a aptidão do motorista para viagem, com os motivos (RN-12)")
    public Aptidao aptidao(@PathVariable UUID id) {
        return motoristas.aptidao(id);
    }

    @GetMapping("/{id}/jornada")
    @Operation(summary = "Horas acumuladas na janela e descanso restante (RF-18)")
    public SituacaoJornadaView situacaoJornada(@PathVariable UUID id) {
        return motoristas.situacaoJornada(id);
    }

    @PostMapping("/{id}/jornadas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(JORNADA)
    @Operation(summary = "Registra horas de direção ou jornada em uma viagem")
    public RegistroJornadaView registrarJornada(@PathVariable UUID id, @Valid @RequestBody JornadaRequest pedido) {
        return motoristas.registrarJornada(id, pedido.tipoRegistro(), pedido.dataInicio(), pedido.dataFim(),
                pedido.horasDirigidas(), pedido.viagemId());
    }

    @PostMapping("/{id}/descansos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(JORNADA)
    @Operation(summary = "Inicia um período de descanso (sem data, usa o horário atual)")
    public EscalaDescansoView iniciarDescanso(@PathVariable UUID id,
            @RequestBody(required = false) InicioDescansoRequest pedido) {
        return motoristas.iniciarDescanso(id, pedido == null ? null : pedido.dataInicio());
    }

    @PostMapping("/{id}/descansos/{idEscala}/encerrar")
    @PreAuthorize(JORNADA)
    @Operation(summary = "Encerra o descanso; libera o motorista se cumpriu o mínimo da regra de jornada")
    public EscalaDescansoView encerrarDescanso(@PathVariable UUID id, @PathVariable Long idEscala,
            @RequestBody(required = false) FimDescansoRequest pedido) {
        return motoristas.encerrarDescanso(id, idEscala, pedido == null ? null : pedido.dataFim());
    }

    @GetMapping("/contas-disponiveis")
    @PreAuthorize(GERENCIAR)
    public List<com.translog.iam.application.ConsultaUsuarios.ContaMotorista> contasDisponiveis() {
        return motoristas.contasDisponiveis();
    }

    @GetMapping("/{id}/historico-jornada")
    @PreAuthorize(JORNADA)
    public MotoristaService.HistoricoJornada historico(@PathVariable UUID id) {
        return motoristas.historico(id);
    }
}
