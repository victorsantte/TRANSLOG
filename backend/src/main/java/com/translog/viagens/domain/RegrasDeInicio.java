package com.translog.viagens.domain;

import java.util.ArrayList;
import java.util.List;

import com.translog.comum.domain.Aptidao;
import com.translog.comum.domain.RegraDeNegocioException;

/** Validações de designação e de início de viagem (RN-07, RN-10, RN-12, RN-14). */
public final class RegrasDeInicio {

    /** RN-07: veículo e motorista devem estar aptos ao mesmo tempo; todos os motivos são devolvidos. */
    public static void exigirAmbosAptos(Aptidao veiculo, Aptidao motorista) {
        List<String> motivos = new ArrayList<>();
        if (!veiculo.apto()) {
            motivos.add("Veículo inapto: " + veiculo.mensagem());
        }
        if (!motorista.apto()) {
            motivos.add("Motorista inapto: " + motorista.mensagem());
        }
        if (!motivos.isEmpty()) {
            throw new RegraDeNegocioException(String.join(" | ", motivos));
        }
    }

    /** RN-14: a viagem só inicia com CT-e e MDF-e registrados; as pendências vêm do contexto fiscal. */
    public static void exigirDocumentosFiscais(List<String> pendencias) {
        if (!pendencias.isEmpty()) {
            throw new RegraDeNegocioException(
                    "A viagem só pode iniciar com CT-e e MDF-e registrados (RN-14): " + String.join("; ", pendencias));
        }
    }

    private RegrasDeInicio() {
    }
}
