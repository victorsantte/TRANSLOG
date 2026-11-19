package com.translog.financeiro.application;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.viagens.application.ViagensParaFinanceiro;
import com.translog.viagens.application.ViagensParaFinanceiro.ViagemFinanceira;

/** Resolve a viagem pelo public_id (404 se não existir) e aplica as exigências comuns do financeiro. */
@Component
public class ViagemDoFinanceiro {

    private final ViagensParaFinanceiro viagens;

    public ViagemDoFinanceiro(ViagensParaFinanceiro viagens) {
        this.viagens = viagens;
    }

    public ViagemFinanceira obter(UUID publicId) {
        return viagens.porPublicId(publicId).orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
    }

    public ViagemFinanceira obterAtiva(UUID publicId) {
        ViagemFinanceira viagem = obter(publicId);
        if ("CANCELADA".equals(viagem.status())) {
            throw new RegraDeNegocioException("A viagem " + viagem.codigo() + " está cancelada");
        }
        return viagem;
    }

    public ViagemFinanceira porId(Long id) {
        return viagens.porId(id).orElseThrow(() -> new NaoEncontradoException("Viagem não encontrada"));
    }
}
