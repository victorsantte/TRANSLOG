package com.translog.rastreabilidade.api;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.translog.rastreabilidade.application.MinhaViagemService;
import com.translog.rastreabilidade.application.OcorrenciaService.NovoComprovante;
import com.translog.rastreabilidade.application.RastreabilidadeViews.MinhaViagemView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.OcorrenciaView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoOcorrencia;
import com.translog.rastreabilidade.domain.TipoComprovante;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Fluxo enxuto do motorista (NF-07): consultar a viagem atual e marcar a entrega em poucas interações. */
@RestController
@RequestMapping("/api/v1/motorista/minha-viagem")
@Tag(name = "Motorista")
public class MinhaViagemController {

    private final MinhaViagemService minhaViagem;

    public MinhaViagemController(MinhaViagemService minhaViagem) {
        this.minhaViagem = minhaViagem;
    }

    @GetMapping
    @PreAuthorize(RastreabilidadeController.REGISTRO)
    @Operation(summary = "Viagem atual do motorista com as entregas na ordem prevista")
    public MinhaViagemView atual() {
        return minhaViagem.atual();
    }

    @PostMapping(path = "/pedidos/{pedidoId}/entregar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(RastreabilidadeController.REGISTRO)
    @Operation(summary = "Marca o pedido como entregue em uma chamada; só o que importa é opcional "
            + "(descrição, coordenadas, comprovante com recebedor). Idempotente: 201 na primeira vez, 200 ao repetir")
    public ResponseEntity<OcorrenciaView> entregar(@PathVariable UUID pedidoId,
            @RequestParam(required = false) String descricao, @RequestParam(required = false) BigDecimal latitude,
            @RequestParam(required = false) BigDecimal longitude,
            @RequestParam(required = false) TipoComprovante tipoComprovante,
            @RequestParam(required = false) String nomeRecebedor,
            @RequestParam(required = false) String documentoRecebedor,
            @RequestPart(required = false) MultipartFile arquivo) {
        NovoComprovante comprovante = arquivo == null ? null : RastreabilidadeController.novoComprovante(
                tipoComprovante == null ? TipoComprovante.FOTO : tipoComprovante, nomeRecebedor, documentoRecebedor,
                arquivo);
        ResultadoOcorrencia resultado = minhaViagem.entregar(pedidoId, descricao, latitude, longitude, comprovante);
        return ResponseEntity.status(resultado.criada() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(resultado.ocorrencia());
    }
}
