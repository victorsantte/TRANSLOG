package com.translog.viagens.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.translog.comum.domain.TipoCarga;
import com.translog.viagens.domain.StatusParada;
import com.translog.viagens.domain.StatusViagem;
import com.translog.viagens.domain.TipoParada;

/** Visões de leitura de viagens: a viagem é identificada pelo public_id; as paradas pelo id numérico. */
public final class ViagemViews {

    public record VeiculoRef(UUID id, String placa) {
    }

    public record MotoristaRef(UUID id, String nome) {
    }

    public record ParadaView(Long id, Integer sequencia, int sequenciaSugerida, TipoParada tipo, StatusParada status,
            Instant dataChegadaPrevista, Instant dataChegadaReal, Long idEndereco) {
    }

    public record PedidoDaViagem(UUID id, String numero, String status, TipoCarga tipoCarga, BigDecimal pesoKg,
            BigDecimal volumeM3, Long idCliente, Long idParadaEntrega) {
    }

    public record ViagemView(UUID id, String codigoViagem, StatusViagem status, VeiculoRef veiculo,
            MotoristaRef motorista, Long idCdOrigem, BigDecimal distanciaPrevistaKm, BigDecimal pesoTotalKg,
            BigDecimal volumeTotalM3, BigDecimal capacidadeUtilizadaPct, Instant dataSaidaPrevista,
            Instant dataInicioReal, Instant dataFimReal, Instant dataCriacao, List<ParadaView> paradas,
            List<PedidoDaViagem> pedidos, long version) {
    }

    public record ViagemResumo(UUID id, String codigoViagem, StatusViagem status, VeiculoRef veiculo,
            MotoristaRef motorista, int quantidadePedidos, BigDecimal capacidadeUtilizadaPct,
            BigDecimal distanciaPrevistaKm, Instant dataSaidaPrevista, Instant dataInicioReal, Instant dataFimReal) {
    }

    private ViagemViews() {
    }
}
