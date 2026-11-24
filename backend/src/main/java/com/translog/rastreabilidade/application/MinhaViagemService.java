package com.translog.rastreabilidade.application;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.NaoEncontradoException;
import com.translog.rastreabilidade.application.OcorrenciaService.NovoComprovante;
import com.translog.rastreabilidade.application.RastreabilidadeViews.EnderecoView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.EntregaDaViagem;
import com.translog.rastreabilidade.application.RastreabilidadeViews.JanelaEntregaView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.MinhaViagemView;
import com.translog.rastreabilidade.application.RastreabilidadeViews.ResultadoOcorrencia;
import com.translog.rastreabilidade.domain.TipoOcorrencia;
import com.translog.viagens.application.ViagensParaRastreabilidade;
import com.translog.viagens.application.ViagensParaRastreabilidade.ViagemAtual;
import com.translog.wms.application.PedidosParaRastreabilidade;
import com.translog.wms.application.PedidosParaRastreabilidade.PedidoRastreavel;

/** Fluxo enxuto do motorista (NF-07): ver a viagem atual e marcar a entrega em uma única chamada. */
@Service
@Transactional
public class MinhaViagemService {

    static final String DESCRICAO_DA_ENTREGA = "Entrega realizada";

    private final AcessoDoMotorista acesso;
    private final ViagensParaRastreabilidade viagens;
    private final PedidosParaRastreabilidade pedidos;
    private final OcorrenciaService ocorrencias;

    public MinhaViagemService(AcessoDoMotorista acesso, ViagensParaRastreabilidade viagens,
            PedidosParaRastreabilidade pedidos, OcorrenciaService ocorrencias) {
        this.acesso = acesso;
        this.viagens = viagens;
        this.pedidos = pedidos;
        this.ocorrencias = ocorrencias;
    }

    @Transactional(readOnly = true)
    public MinhaViagemView atual() {
        ViagemAtual atual = viagens.viagemAtualDoMotorista(acesso.exigirMotoristaDoUsuario())
                .orElseThrow(() -> new NaoEncontradoException("Nenhuma viagem em andamento para o motorista"));
        var porId = pedidos.porIds(atual.idsPedidosEmOrdem()).stream()
                .collect(Collectors.toMap(PedidoRastreavel::id, Function.identity()));
        var entregas = atual.idsPedidosEmOrdem().stream().map(porId::get).map(p -> {
            var end = p.enderecoEntrega();
            var endView = new EnderecoView(end.logradouro(), end.numero(), end.complemento(),
                    end.bairro(), end.cidade(), end.uf(), end.cep());
            var janView = new JanelaEntregaView(p.janelaEntrega().inicio(), p.janelaEntrega().fim());
            return new EntregaDaViagem(p.publicId(), p.numero(), p.status(), "EM_ROTA".equals(p.status()),
                    p.destino().latitude(), p.destino().longitude(),
                    p.nomeDestinatario(), endView, janView);
        }).toList();
        return new MinhaViagemView(atual.viagem().publicId(), atual.viagem().codigo(), atual.viagem().status(),
                entregas);
    }

    /** Marca o pedido como entregue; o comprovante é opcional e a descrição tem um texto padrão. */
    public ResultadoOcorrencia entregar(UUID pedidoId, String descricao, BigDecimal latitude, BigDecimal longitude,
            NovoComprovante comprovante) {
        acesso.exigirMotoristaDoUsuario();
        String texto = descricao == null || descricao.isBlank() ? DESCRICAO_DA_ENTREGA : descricao;
        return ocorrencias.registrar(pedidoId, TipoOcorrencia.ENTREGUE, texto, latitude, longitude, comprovante);
    }
}
