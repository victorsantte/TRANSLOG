package com.translog.wms.api;

import java.io.IOException;
import java.io.UncheckedIOException;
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

import com.translog.wms.application.AvariaService;
import com.translog.wms.application.AvariaService.Evidencia;
import com.translog.wms.application.AvariaService.EvidenciaArmazenada;
import com.translog.wms.application.WmsViews.AvariaView;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/** Avarias de mercadoria (RF-08, RN-08): registro com evidência por upload e tratamento. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "WMS - Avarias")
public class AvariaController {

    private static final String ARMAZEM = "hasAuthority('ARMAZEM_GERENCIAR')";
    private static final String LEITURA = "hasAnyAuthority('PEDIDO_GERENCIAR','ARMAZEM_GERENCIAR','VIAGEM_GERENCIAR')";

    public record TratamentoRequest(@NotBlank String justificativa) {
    }

    private final AvariaService avarias;

    public AvariaController(AvariaService avarias) {
        this.avarias = avarias;
    }

    @GetMapping("/pedidos/{pedidoId}/avarias")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Lista as avarias do pedido")
    public List<AvariaView> listar(@PathVariable UUID pedidoId) {
        return avarias.listarDoPedido(pedidoId);
    }

    @PostMapping(path = "/pedidos/{pedidoId}/avarias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Registra a avaria de um lote do pedido; evidência opcional (JPEG, PNG ou PDF)")
    public AvariaView registrar(@PathVariable UUID pedidoId, @RequestParam Long loteId,
            @RequestParam @NotBlank String descricao, @RequestPart(required = false) MultipartFile evidencia) {
        return avarias.registrar(pedidoId, loteId, descricao, evidencia(evidencia));
    }

    @PostMapping("/avarias/{id}/justificar")
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Trata a avaria PENDENTE com uma justificativa (JUSTIFICADA)")
    public AvariaView justificar(@PathVariable Long id, @Valid @RequestBody TratamentoRequest pedido) {
        return avarias.justificar(id, pedido.justificativa());
    }

    @PostMapping("/avarias/{id}/encerrar")
    @PreAuthorize(ARMAZEM)
    @Operation(summary = "Encerra a avaria (PENDENTE ou JUSTIFICADA) com uma justificativa")
    public AvariaView encerrar(@PathVariable Long id, @Valid @RequestBody TratamentoRequest pedido) {
        return avarias.encerrar(id, pedido.justificativa());
    }

    @GetMapping("/avarias/{id}/evidencia")
    @PreAuthorize(LEITURA)
    @Operation(summary = "Baixa o arquivo de evidência da avaria")
    public ResponseEntity<InputStreamResource> evidencia(@PathVariable Long id) {
        EvidenciaArmazenada arquivo = avarias.evidencia(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(arquivo.tipoMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(arquivo.nomeOriginal(), StandardCharsets.UTF_8).build().toString())
                .body(new InputStreamResource(arquivo.conteudo()));
    }

    private static Evidencia evidencia(MultipartFile arquivo) {
        if (arquivo == null) {
            return null;
        }
        try {
            String nome = arquivo.getOriginalFilename() == null ? "evidencia" : arquivo.getOriginalFilename();
            return new Evidencia(arquivo.getInputStream(), nome, arquivo.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
