package com.translog.rastreabilidade.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.translog.rastreabilidade.application.OcorrenciaService;
import com.translog.rastreabilidade.application.OcorrenciaService.ArquivoEnviado;
import com.translog.rastreabilidade.application.OcorrenciaService.ComprovanteArmazenado;
import com.translog.rastreabilidade.application.OcorrenciaService.NovoComprovante;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ComprovanteView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.EventoView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.OcorrenciaView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoOcorrencia;
import com.translog.rastreabilidade.application.RastreabilidadeViews.SlaView;
import com.translog.rastreabilidade.application.SlaService;
import com.translog.rastreabilidade.application.TrilhaService;
import com.translog.rastreabilidade.domain.TipoComprovante;
import com.translog.rastreabilidade.domain.TipoOcorrencia;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Rastreabilidade do pedido: trilha, ocorrências de entrega com comprovantes e SLA (RF-19, RN-15). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Rastreabilidade")
public class RastreabilidadeController {

    static final String REGISTRO = "hasAuthority('OCORRENCIA_REGISTRAR')";
    static final String LEITURA = "hasAnyAuthority('OCORRENCIA_REGISTRAR','VIAGEM_CONSULTAR','VIAGEM_GERENCIAR',"
            + "'PEDIDO_GERENCIAR','RELATORIO_OPERACIONAL')";

    public record RegistrarOcorrenciaRequest(@NotNull TipoOcorrencia tipo, @NotBlank String descricao,
            BigDecimal latitude, BigDecimal longitude) {
    }

    private final TrilhaService trilha;
    private final OcorrenciaService ocorrencias;
    private final SlaService sla;

    public RastreabilidadeController(TrilhaService trilha, OcorrenciaService ocorrencias, SlaService sla) {
        this.trilha = trilha;
        this.ocorrencias = ocorrencias;
        this.sla = sla;
    }

    @GetMapping("/pedidos/{pedidoId}/rastreamento")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Linha do tempo do pedido: cada mudança de status, com usuário e viagem")
    public List<EventoView> linhaDoTempo(@PathVariable UUID pedidoId) {
        return trilha.linhaDoTempo(pedidoId);
    }

    @GetMapping("/pedidos/{pedidoId}/ocorrencias")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Lista as ocorrências de entrega do pedido, com comprovantes")
    public List<OcorrenciaView> listar(@PathVariable UUID pedidoId) {
        return ocorrencias.listarDoPedido(pedidoId);
    }

    @PostMapping("/pedidos/{pedidoId}/ocorrencias")
    @PreAuthorize(REGISTRO)
    @Operation(summary = "Registra ENTREGUE, AVARIA, ATRASO ou DEVOLUCAO (pedido e viagem EM_ROTA). "
            + "Idempotente por pedido, viagem e tipo: 201 na primeira vez, 200 ao repetir")
    public ResponseEntity<OcorrenciaView> registrar(@PathVariable UUID pedidoId,
            @Valid @RequestBody RegistrarOcorrenciaRequest pedido) {
        ResultadoOcorrencia resultado = ocorrencias.registrar(pedidoId, pedido.tipo(), pedido.descricao(),
                pedido.latitude(), pedido.longitude(), null);
        return ResponseEntity.status(resultado.criada() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(resultado.ocorrencia());
    }

    @PostMapping(path = "/ocorrencias/{id}/comprovantes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(REGISTRO)
    @Operation(summary = "Anexa foto, assinatura ou documento (JPEG, PNG ou PDF) à ocorrência")
    public ComprovanteView anexar(@PathVariable Long id, @RequestParam TipoComprovante tipo,
            @RequestParam @NotBlank String nomeRecebedor, @RequestParam @NotBlank String documentoRecebedor,
            @RequestPart MultipartFile arquivo) {
        return ocorrencias.anexarComprovante(id, novoComprovante(tipo, nomeRecebedor, documentoRecebedor, arquivo));
    }

    @GetMapping("/comprovantes/{id}/arquivo")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Baixa o arquivo do comprovante")
    public ResponseEntity<InputStreamResource> baixar(@PathVariable Long id) {
        ComprovanteArmazenado arquivo = ocorrencias.baixarComprovante(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(arquivo.tipoMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(arquivo.nomeOriginal(), StandardCharsets.UTF_8).build().toString())
                .body(new InputStreamResource(arquivo.conteudo()));
    }

    @GetMapping("/pedidos/{pedidoId}/sla")
    @PreAuthorize(LEITURA)
    @Operation(summary = "SLA do pedido: prazo limite, tempo restante (%) e status (RN-15)")
    public SlaView sla(@PathVariable UUID pedidoId) {
        return sla.obterDoPedido(pedidoId);
    }

    static NovoComprovante novoComprovante(TipoComprovante tipo, String nomeRecebedor, String documentoRecebedor,
            MultipartFile arquivo) {
        try {
            String nome = arquivo.getOriginalFilename() == null ? "comprovante" : arquivo.getOriginalFilename();
            return new NovoComprovante(tipo, nomeRecebedor, documentoRecebedor,
                    new ArquivoEnviado(arquivo.getInputStream(), nome, arquivo.getContentType()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
