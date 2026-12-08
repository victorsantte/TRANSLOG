package com.translog.viagens.application;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.viagens.domain.StatusViagem;
import com.translog.viagens.domain.Viagem;
import com.translog.viagens.domain.VinculoPedido;
import com.translog.viagens.infrastructure.ViagemRepository;

@Service
@Transactional(readOnly = true)
public class ConsultaViagensService implements ViagensParaRastreabilidade {

    private static final List<StatusViagem> ATIVAS = List.of(StatusViagem.PLANEJADA, StatusViagem.EM_ROTA);

    private final ViagemRepository viagens;

    public ConsultaViagensService(ViagemRepository viagens) {
        this.viagens = viagens;
    }

    @Override
    public Optional<ViagemRef> viagemDoPedido(Long idPedido) {
        return viagens.findDoPedido(idPedido).map(ConsultaViagensService::ref);
    }

    @Override
    public Optional<ViagemRef> porId(Long idViagem) {
        return viagens.findById(idViagem).map(ConsultaViagensService::ref);
    }

    @Override
    public Optional<ViagemRef> porPublicId(UUID idViagem) {
        return viagens.findByPublicId(idViagem).map(ConsultaViagensService::ref);
    }

    @Override
    public Optional<ViagemAtual> viagemAtualDoMotorista(Long idMotorista) {
        return viagens.findByIdMotoristaAndStatusIn(idMotorista, ATIVAS).map(v -> new ViagemAtual(ref(v),
                v.getVinculos().stream().filter(VinculoPedido::isAtivo)
                        .sorted(Comparator.comparingInt(ConsultaViagensService::ordemDeEntrega))
                        .map(VinculoPedido::getIdPedido).toList()));
    }

    private static int ordemDeEntrega(VinculoPedido vinculo) {
        return vinculo.getParadaEntrega() == null ? Integer.MAX_VALUE : vinculo.getParadaEntrega().sequenciaEfetiva();
    }

    private static ViagemRef ref(Viagem v) {
        return new ViagemRef(v.getId(), v.getPublicId(), v.getCodigoViagem(), v.getStatus().name(),
                v.getIdMotorista());
    }
}
