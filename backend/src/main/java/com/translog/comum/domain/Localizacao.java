package com.translog.comum.domain;

/** Ponto geográfico de um endereço; a distância é em linha reta (Haversine), sem malha viária. */
public record Localizacao(Long idEndereco, double latitude, double longitude) {

    private static final double RAIO_DA_TERRA_KM = 6371.0088;

    public double distanciaKm(Localizacao outro) {
        double lat1 = Math.toRadians(latitude);
        double lat2 = Math.toRadians(outro.latitude);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(outro.longitude - longitude);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RAIO_DA_TERRA_KM * Math.asin(Math.sqrt(a));
    }
}
