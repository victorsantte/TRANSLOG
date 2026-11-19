package com.translog.rastreabilidade.application;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.translog.comum.domain.AcessoNegadoException;
import com.translog.iam.application.UsuarioAtual;
import com.translog.iam.domain.Perfis;
import com.translog.motoristas.application.MotoristaDaViagem;
import com.translog.viagens.application.ViagensParaRastreabilidade.ViagemRef;

/** O perfil Motorista só vê e registra o que é das próprias viagens. */
@Component
public class AcessoDoMotorista {

    private final UsuarioAtual usuarioAtual;
    private final MotoristaDaViagem motoristas;

    public AcessoDoMotorista(UsuarioAtual usuarioAtual, MotoristaDaViagem motoristas) {
        this.usuarioAtual = usuarioAtual;
        this.motoristas = motoristas;
    }

    /** Para o perfil Motorista a viagem deve existir e ser dele; os demais perfis passam. */
    public void exigirViagemPropria(Optional<ViagemRef> viagem) {
        var usuario = usuarioAtual.exigir();
        if (!Perfis.MOTORISTA.equals(usuario.perfil())) {
            return;
        }
        Long proprio = motoristas.idPorUsuario(usuario.id()).orElse(-1L);
        if (viagem.isEmpty() || !proprio.equals(viagem.get().idMotorista())) {
            throw new AcessoNegadoException("O motorista só acessa os próprios pedidos em viagem");
        }
    }

    public Long exigirMotoristaDoUsuario() {
        return motoristas.idPorUsuario(usuarioAtual.exigir().id())
                .orElseThrow(() -> new AcessoNegadoException("O usuário não está vinculado a um motorista"));
    }
}
