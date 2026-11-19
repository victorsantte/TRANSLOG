package com.translog.iam.application;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.iam.application.UsuarioViews.PerfilView;
import com.translog.iam.application.UsuarioViews.SetorView;
import com.translog.iam.infrastructure.PerfilRepository;
import com.translog.iam.infrastructure.SetorRepository;

/** Listas de apoio (perfis e setores) para formulários de usuário. */
@Service
public class ReferenciaService {

    private final PerfilRepository perfis;
    private final SetorRepository setores;

    public ReferenciaService(PerfilRepository perfis, SetorRepository setores) {
        this.perfis = perfis;
        this.setores = setores;
    }

    @Transactional(readOnly = true)
    public List<PerfilView> perfis() {
        return perfis.findAll(Sort.by("nome")).stream().map(PerfilView::de).toList();
    }

    @Transactional(readOnly = true)
    public List<SetorView> setores() {
        return setores.findAll(Sort.by("nome")).stream().map(SetorView::de).toList();
    }
}
