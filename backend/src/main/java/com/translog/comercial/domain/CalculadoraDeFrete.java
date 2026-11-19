package com.translog.comercial.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import com.translog.comum.domain.RegraDeNegocioException;

/**
 * Calculadora de frete (RF-04). Escolhe a regra vigente e calcula o valor.
 *
 * <p>Seleção: entre as tabelas vigentes na data, a de vigência iniciada mais recentemente; dentro dela, a
 * primeira regra cujas UFs coincidem e cuja faixa de peso contém o peso. Fórmulas (premissa, ver DECISOES.md):
 * FIXO = valor_base; POR_KM = valor_por_km x km; POR_KG = valor_por_kg x kg; MISTO = soma dos três. Em
 * todos os tipos soma-se o ad valorem (percentual sobre o valor da mercadoria). Arredondamento HALF_UP, 2 casas.
 */
public final class CalculadoraDeFrete {

    public static ResultadoFrete calcular(Collection<TabelaFrete> tabelas, EntradaFrete entrada) {
        List<TabelaFrete> vigentes = tabelas.stream().filter(t -> t.vigenteEm(entrada.data()))
                .sorted(Comparator.comparing(TabelaFrete::getVigenciaInicio).reversed()).toList();
        for (TabelaFrete tabela : vigentes) {
            for (RegraPrecificacao regra : tabela.getRegras()) {
                if (regra.aplicavel(entrada.ufOrigem(), entrada.ufDestino(), entrada.pesoKg())) {
                    var frete = regra.valorDoFrete(entrada.distanciaKm(), entrada.pesoKg());
                    var adValorem = regra.adValorem(entrada.valorMercadoria());
                    return new ResultadoFrete(regra.getId(), regra.getTipoCalculo(), frete, adValorem,
                            frete.add(adValorem));
                }
            }
        }
        throw new RegraDeNegocioException("Nenhuma regra de precificação vigente para %s -> %s com %s kg"
                .formatted(entrada.ufOrigem(), entrada.ufDestino(), entrada.pesoKg().toPlainString()));
    }

    private CalculadoraDeFrete() {
    }
}
