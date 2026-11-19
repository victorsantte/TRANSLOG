package com.translog.iam.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.iam.application.UsuarioViews.EstabelecimentoView;
import com.translog.iam.infrastructure.EstabelecimentoRepository;

@Service
public class EstabelecimentoService {

    private final EstabelecimentoRepository estabelecimentos;
    private final UsuarioAtual usuarioAtual;

    public EstabelecimentoService(EstabelecimentoRepository estabelecimentos, UsuarioAtual usuarioAtual) {
        this.estabelecimentos = estabelecimentos;
        this.usuarioAtual = usuarioAtual;
    }

    /** O usuário só enxerga os estabelecimentos aos quais está vinculado. */
    @Transactional(readOnly = true)
    public Page<EstabelecimentoView> listarDoUsuario(Pageable pageable) {
        return estabelecimentos.findDoUsuario(usuarioAtual.exigir().id(), pageable).map(EstabelecimentoView::de);
    }
}
