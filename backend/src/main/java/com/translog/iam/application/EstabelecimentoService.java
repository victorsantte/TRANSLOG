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

    /** A Administração precisa listar todas as unidades para gerenciar vínculos. */
    @Transactional(readOnly = true)
    public Page<EstabelecimentoView> listarDoUsuario(Pageable pageable) {
        var usuario = usuarioAtual.exigir();
        var pagina = usuario.possui("USUARIO_GERENCIAR")
                ? estabelecimentos.findAll(pageable)
                : estabelecimentos.findDoUsuario(usuario.id(), pageable);
        return pagina.map(EstabelecimentoView::de);
    }
}
