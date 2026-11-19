package com.translog.viagens.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.translog.comum.domain.Localizacao;

/**
 * RF-10: sugere a ordem das paradas pelo vizinho mais próximo (Haversine), partindo do CD. Primeiro todas as coletas
 * (endereços de origem diferentes do CD), depois as entregas. O trajeto vai do CD até a última parada, sem retorno, e
 * os horários previstos usam velocidade média constante (premissa).
 */
public final class GeradorDeRoteiro {

    public static final double VELOCIDADE_MEDIA_KMH = 60.0;

    public record PontoDoRoteiro(TipoParada tipo, Localizacao local) {
    }

    public record ParadaDoRoteiro(int sequencia, TipoParada tipo, Localizacao local, Instant chegadaPrevista) {
    }

    public record Roteiro(List<ParadaDoRoteiro> paradas, BigDecimal distanciaKm) {
    }

    public static Roteiro sugerir(Localizacao cd, Collection<CargaDoPedido> cargas, Instant saida) {
        Map<Long, Localizacao> coletas = new LinkedHashMap<>();
        Map<Long, Localizacao> entregas = new LinkedHashMap<>();
        for (CargaDoPedido carga : cargas) {
            if (!Objects.equals(carga.origem().idEndereco(), cd.idEndereco())) {
                coletas.putIfAbsent(carga.origem().idEndereco(), carga.origem());
            }
            entregas.putIfAbsent(carga.destino().idEndereco(), carga.destino());
        }
        List<PontoDoRoteiro> ordem = new ArrayList<>();
        Localizacao atual = ordenar(ordem, cd, TipoParada.COLETA, new ArrayList<>(coletas.values()));
        ordenar(ordem, atual, TipoParada.ENTREGA, new ArrayList<>(entregas.values()));
        return cronometrar(cd, ordem, saida);
    }

    /** Calcula distância total e horários previstos para uma ordem já definida (sugerida ou manual). */
    public static Roteiro cronometrar(Localizacao cd, List<PontoDoRoteiro> ordem, Instant saida) {
        List<ParadaDoRoteiro> paradas = new ArrayList<>();
        double acumulado = 0;
        Localizacao anterior = cd;
        for (PontoDoRoteiro ponto : ordem) {
            acumulado += anterior.distanciaKm(ponto.local());
            long segundos = Math.round(acumulado / VELOCIDADE_MEDIA_KMH * 3600);
            paradas.add(new ParadaDoRoteiro(paradas.size() + 1, ponto.tipo(), ponto.local(),
                    saida.plusSeconds(segundos)));
            anterior = ponto.local();
        }
        return new Roteiro(paradas, BigDecimal.valueOf(acumulado).setScale(2, RoundingMode.HALF_UP));
    }

    private static Localizacao ordenar(List<PontoDoRoteiro> ordem, Localizacao inicio, TipoParada tipo,
            List<Localizacao> pendentes) {
        Localizacao atual = inicio;
        while (!pendentes.isEmpty()) {
            Localizacao proximo = pendentes.get(0);
            for (Localizacao candidato : pendentes) {
                if (atual.distanciaKm(candidato) < atual.distanciaKm(proximo)) {
                    proximo = candidato;
                }
            }
            pendentes.remove(proximo);
            ordem.add(new PontoDoRoteiro(tipo, proximo));
            atual = proximo;
        }
        return atual;
    }

    private GeradorDeRoteiro() {
    }
}
