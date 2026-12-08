package com.translog.rastreabilidade.domain;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

/**
 * Leitura pontual do GPS do motorista durante uma viagem, guardada em MongoDB por ser escrita em alta frequência.
 * Latitude e longitude são sempre reais: não há fallback para o destino do pedido, como há na ocorrência.
 */
@Document(collection = "posicoes_viagem")
public class PosicaoViagem {

    @Id
    private String id;

    @Indexed
    private UUID idViagem;

    private UUID idMotorista;

    private double latitude;

    private double longitude;

    private Instant capturadoEm;

    private Instant recebidoEm;

    protected PosicaoViagem() {
    }

    public PosicaoViagem(UUID idViagem, UUID idMotorista, double latitude, double longitude, Instant capturadoEm,
            Instant recebidoEm) {
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        this.idMotorista = Validacoes.obrigatorio(idMotorista, "Motorista");
        this.latitude = latitudeValida(latitude);
        this.longitude = longitudeValida(longitude);
        this.capturadoEm = Validacoes.obrigatorio(capturadoEm, "Momento da captura");
        this.recebidoEm = Validacoes.obrigatorio(recebidoEm, "Momento de recebimento");
    }

    /** Latitude em graus decimais, entre -90 e 90; NaN e infinito caem fora da faixa. */
    public static double latitudeValida(double latitude) {
        if (!(latitude >= -90 && latitude <= 90)) {
            throw new RegraDeNegocioException("Latitude fora do intervalo permitido");
        }
        return latitude;
    }

    /** Longitude em graus decimais, entre -180 e 180; NaN e infinito caem fora da faixa. */
    public static double longitudeValida(double longitude) {
        if (!(longitude >= -180 && longitude <= 180)) {
            throw new RegraDeNegocioException("Longitude fora do intervalo permitido");
        }
        return longitude;
    }

    public String getId() {
        return id;
    }

    public UUID getIdViagem() {
        return idViagem;
    }

    public UUID getIdMotorista() {
        return idMotorista;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public Instant getCapturadoEm() {
        return capturadoEm;
    }

    public Instant getRecebidoEm() {
        return recebidoEm;
    }
}
