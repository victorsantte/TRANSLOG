package com.translog.rastreabilidade.domain;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;

import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.RegraDeNegocioException;

/**
 * Regras de registro de ocorrência (RF-19): só com pedido e viagem EM_ROTA, coordenadas informadas por inteiro ou
 * não informadas (nesse caso vale o endereço de destino do pedido) e registro idempotente por pedido, viagem e tipo.
 */
public final class RegrasDeOcorrencia {

    private static final String EM_ROTA = "EM_ROTA";

    public static void exigirEmRota(String statusDoPedido, String numeroDoPedido, String statusDaViagem) {
        if (!EM_ROTA.equals(statusDaViagem)) {
            throw new RegraDeNegocioException("A viagem do pedido " + numeroDoPedido + " está " + statusDaViagem
                    + ": ocorrências só são registradas com a viagem em rota");
        }
        if (!EM_ROTA.equals(statusDoPedido)) {
            throw new RegraDeNegocioException("O pedido " + numeroDoPedido + " está " + statusDoPedido
                    + ": ocorrências só são registradas com o pedido em rota");
        }
    }

    /** Latitude e longitude vêm juntas ou nenhuma; sem coordenadas usa-se o destino do pedido (premissa). */
    public static Coordenadas coordenadas(BigDecimal latitude, BigDecimal longitude, Localizacao destinoDoPedido) {
        if ((latitude == null) != (longitude == null)) {
            throw new RegraDeNegocioException("Informe latitude e longitude juntas ou nenhuma das duas");
        }
        if (latitude == null) {
            return new Coordenadas(BigDecimal.valueOf(destinoDoPedido.latitude()),
                    BigDecimal.valueOf(destinoDoPedido.longitude()));
        }
        return new Coordenadas(latitude, longitude);
    }

    /** A mesma ocorrência (mesmo tipo) do mesmo pedido na mesma viagem não é registrada de novo. */
    public static Optional<Ocorrencia> localizarDuplicada(Collection<Ocorrencia> existentes, TipoOcorrencia tipo,
            Long idPedido, Long idViagem) {
        return existentes.stream().filter(o -> o.getTipo() == tipo && o.getIdPedido().equals(idPedido)
                && o.getIdViagem().equals(idViagem)).findFirst();
    }

    public record Coordenadas(BigDecimal latitude, BigDecimal longitude) {
    }

    private RegrasDeOcorrencia() {
    }
}
