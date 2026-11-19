package com.translog.frota.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.translog.comum.domain.Aptidao;

/**
 * Aptidão do veículo para viagem (RF-12, RN-10, RN-11): apto, ou inapto com todos os motivos. Em cada tipo de
 * documento vale o do exercício mais recente.
 */
public final class AptidaoDoVeiculo {

    public static Aptidao avaliar(Veiculo veiculo, Collection<OrdemServico> ordensAbertas, LocalDate hoje) {
        List<String> motivos = new ArrayList<>();
        switch (veiculo.getStatus()) {
            case BLOQUEADO -> motivos.add("Veículo bloqueado: " + veiculo.getMotivoBloqueio());
            case MANUTENCAO -> motivos.add("Veículo em manutenção");
            case INATIVO -> motivos.add("Veículo inativo");
            default -> {
            }
        }
        documentosVigentes(veiculo).stream().filter(d -> d.vencidoEm(hoje)).forEach(d -> motivos
                .add("Documento %s %d vencido em %s".formatted(d.getTipo(), d.getExercicio(), d.getDataVencimento())));
        for (OrdemServico os : ordensAbertas) {
            motivos.add("Ordem de serviço " + os.getNumeroOs() + " aberta");
            if (os.isDefeitoCritico()) {
                motivos.add("Defeito crítico registrado na OS " + os.getNumeroOs());
            }
        }
        veiculo.getPlanos().stream().filter(p -> p.statusEm(hoje) == StatusPlano.VENCIDO)
                .forEach(p -> motivos.add("Manutenção preventiva vencida: " + p.getDescricao()));
        return Aptidao.de(motivos);
    }

    private static Collection<DocumentoVeiculo> documentosVigentes(Veiculo veiculo) {
        Map<TipoDocumentoVeiculo, DocumentoVeiculo> vigentes = new EnumMap<>(TipoDocumentoVeiculo.class);
        for (DocumentoVeiculo documento : veiculo.getDocumentos()) {
            vigentes.merge(documento.getTipo(), documento,
                    (atual, novo) -> novo.getExercicio() > atual.getExercicio() ? novo : atual);
        }
        return vigentes.values();
    }

    private AptidaoDoVeiculo() {
    }
}
