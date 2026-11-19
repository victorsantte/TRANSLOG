package com.translog.wms.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.application.UsuarioAtual;
import com.translog.wms.application.WmsViews.LoteView;
import com.translog.wms.application.WmsViews.MovimentacaoView;
import com.translog.wms.domain.Doca;
import com.translog.wms.domain.LoteCarga;
import com.translog.wms.domain.MovimentacaoInterna;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.domain.PosicaoEstoque;
import com.translog.wms.domain.StatusLote;
import com.translog.wms.domain.TipoMovimentacao;
import com.translog.wms.infrastructure.DocaRepository;
import com.translog.wms.infrastructure.LoteRepository;
import com.translog.wms.infrastructure.MovimentacaoRepository;
import com.translog.wms.infrastructure.PedidoRepository;
import com.translog.wms.infrastructure.PosicaoEstoqueRepository;

/** Lotes e movimentações internas do armazém (RF-07); a trilha da carga é a tabela movimentacao_interna. */
@Service
@Transactional
public class LoteService {

    private final LoteRepository lotes;
    private final MovimentacaoRepository movimentacoes;
    private final PedidoRepository pedidos;
    private final PosicaoEstoqueRepository posicoes;
    private final DocaRepository docas;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final Clock relogio;

    public LoteService(LoteRepository lotes, MovimentacaoRepository movimentacoes, PedidoRepository pedidos,
            PosicaoEstoqueRepository posicoes, DocaRepository docas, Auditor auditor, UsuarioAtual usuarioAtual,
            Clock relogio) {
        this.lotes = lotes;
        this.movimentacoes = movimentacoes;
        this.pedidos = pedidos;
        this.posicoes = posicoes;
        this.docas = docas;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<LoteView> listar(UUID idPedido, StatusLote status, Pageable pageable) {
        List<Specification<LoteCarga>> filtros = new ArrayList<>();
        if (idPedido != null) {
            filtros.add((l, q, cb) -> cb.equal(l.get("pedido").get("publicId"), idPedido));
        }
        if (status != null) {
            filtros.add((l, q, cb) -> cb.equal(l.get("status"), status));
        }
        return lotes.findAll(Specification.allOf(filtros), pageable).map(LoteView::de);
    }

    @Transactional(readOnly = true)
    public LoteView obter(Long id) {
        return LoteView.de(buscar(id));
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoView> movimentacoes(Long id) {
        buscar(id);
        return movimentacoes.findByLoteIdOrderByIdAsc(id).stream().map(MovimentacaoView::de).toList();
    }

    /** Cria o lote no status RECEBIDO (sem posição); o RECEBIMENTO o armazena. */
    public LoteView criar(UUID idPedido) {
        PedidoTransporte pedido = pedidos.findByPublicId(idPedido)
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        LoteCarga lote = lotes.saveAndFlush(new LoteCarga(gerarCodigo(), pedido, relogio.instant()));
        auditor.registrar(new RegistroAuditoria("lote_carga", lote.getId(), OperacaoAuditoria.CREATE,
                java.util.Map.of(), lote.snapshot(), null));
        return LoteView.de(lote);
    }

    public LoteView iniciarSeparacao(Long id) {
        LoteCarga lote = buscar(id);
        var antes = lote.snapshot();
        lote.iniciarSeparacao();
        lotes.flush();
        auditor.registrar(new RegistroAuditoria("lote_carga", id, OperacaoAuditoria.UPDATE, antes, lote.snapshot(),
                null));
        return LoteView.de(lote);
    }

    /**
     * RECEBIMENTO e TRANSFERENCIA exigem a posição de destino; EXPEDICAO não usa destino. A origem é sempre a
     * posição atual do lote.
     */
    public MovimentacaoView movimentar(Long idLote, TipoMovimentacao tipo, Long idPosicaoDestino, Long idDoca,
            String observacao) {
        LoteCarga lote = buscar(idLote);
        Doca doca = docas.findById(idDoca).orElseThrow(() -> new NaoEncontradoException("Doca não encontrada"));
        Long idUsuario = usuarioAtual.exigir().id();
        var antes = lote.snapshot();
        var agora = relogio.instant();
        MovimentacaoInterna movimentacao = switch (tipo) {
            case RECEBIMENTO -> lote.armazenar(destino(idPosicaoDestino), doca, observacao, idUsuario, agora);
            case TRANSFERENCIA -> lote.transferir(destino(idPosicaoDestino), doca, observacao, idUsuario, agora);
            case EXPEDICAO -> {
                if (idPosicaoDestino != null) {
                    throw new RegraDeNegocioException("A expedição não tem posição de destino");
                }
                yield lote.expedir(doca, observacao, idUsuario, agora);
            }
        };
        movimentacoes.saveAndFlush(movimentacao);
        auditor.registrar(new RegistroAuditoria("movimentacao_interna", movimentacao.getId(),
                OperacaoAuditoria.CREATE, antes, lote.snapshot(), null));
        return MovimentacaoView.de(movimentacao);
    }

    private PosicaoEstoque destino(Long idPosicao) {
        if (idPosicao == null) {
            throw new RegraDeNegocioException("A posição de destino é obrigatória");
        }
        return posicoes.findById(idPosicao).orElseThrow(() -> new NaoEncontradoException("Posição não encontrada"));
    }

    private LoteCarga buscar(Long id) {
        return lotes.findById(id).orElseThrow(() -> new NaoEncontradoException("Lote não encontrado"));
    }

    private String gerarCodigo() {
        String codigo;
        do {
            String data = LocalDate.now(relogio.withZone(ZoneOffset.UTC)).toString().replace("-", "");
            String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            codigo = "LT-" + data + "-" + sufixo;
        } while (lotes.existsByCodigoLote(codigo));
        return codigo;
    }
}
