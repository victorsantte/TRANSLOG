package com.translog.wms.api;

import java.math.BigDecimal;
import java.util.Locale;

import com.translog.wms.domain.Endereco.DadosEndereco;
import com.translog.wms.domain.ItemCarga.DadosItem;
import com.translog.wms.domain.Parte.DadosParte;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Corpos de requisição compartilhados pelos controllers do WMS. */
public final class WmsRequests {

    public record EnderecoRequest(@NotBlank @Size(max = 150) String logradouro, @NotBlank @Size(max = 10) String numero,
            @Size(max = 60) String complemento, @NotBlank @Size(max = 80) String bairro,
            @NotBlank @Size(max = 80) String cidade, @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String uf,
            @NotBlank @Pattern(regexp = "[0-9]{5}-?[0-9]{3}") String cep,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude,
            @NotBlank @Pattern(regexp = "[0-9]{7}") String codigoIbge) {
        public DadosEndereco dados() {
            return new DadosEndereco(logradouro, numero, complemento, bairro, cidade, uf.toUpperCase(Locale.ROOT),
                    cep.replace("-", ""), latitude, longitude, codigoIbge);
        }
    }

    public record ParteRequest(@NotBlank @Pattern(regexp = "[FJ]") String tipoPessoa,
            @NotBlank @Size(max = 18) String documento, @NotBlank @Size(max = 150) String nome,
            @Size(max = 20) String inscricaoEstadual, @Size(max = 150) String email, @Size(max = 20) String telefone,
            @NotNull @Valid EnderecoRequest endereco) {
        public DadosParte dados() {
            return new DadosParte(tipoPessoa, documento, nome, inscricaoEstadual, email, telefone, endereco.dados());
        }
    }

    public record ItemRequest(@NotBlank @Size(max = 200) String descricao, @NotNull @Positive Integer quantidade,
            @NotNull @Positive BigDecimal pesoKg, @NotNull @Positive BigDecimal volumeM3,
            @NotNull @PositiveOrZero BigDecimal valorDeclarado) {
        public DadosItem dados() {
            return new DadosItem(descricao, quantidade, pesoKg, volumeM3, valorDeclarado);
        }
    }

    private WmsRequests() {
    }
}
