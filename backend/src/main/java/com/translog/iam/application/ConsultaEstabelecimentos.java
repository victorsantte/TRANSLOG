package com.translog.iam.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.infrastructure.EstabelecimentoRepository;

/** Consulta de estabelecimentos para outros contextos (que não acessam o repositório do IAM). */
@Service
@Transactional(readOnly = true)
public class ConsultaEstabelecimentos {

    private final EstabelecimentoRepository estabelecimentos;

    public ConsultaEstabelecimentos(EstabelecimentoRepository estabelecimentos) {
        this.estabelecimentos = estabelecimentos;
    }

    /** O centro de distribuição só pode pertencer a um estabelecimento existente e ativo. */
    public void exigirAtivo(Long idEstabelecimento) {
        var estabelecimento = estabelecimentos.findById(idEstabelecimento)
                .orElseThrow(() -> new NaoEncontradoException("Estabelecimento não encontrado"));
        if (!estabelecimento.isAtivo()) {
            throw new RegraDeNegocioException("O estabelecimento está inativo");
        }
    }
}
