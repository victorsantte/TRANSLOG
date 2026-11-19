package com.translog.wms.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.translog.comum.domain.TipoCarga;
import com.translog.wms.domain.Avaria;
import com.translog.wms.domain.CentroDistribuicao;
import com.translog.wms.domain.Doca;
import com.translog.wms.domain.Endereco;
import com.translog.wms.domain.ItemCarga;
import com.translog.wms.domain.LoteCarga;
import com.translog.wms.domain.MovimentacaoInterna;
import com.translog.wms.domain.Parte;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.domain.PosicaoEstoque;
import com.translog.wms.domain.StatusAvaria;
import com.translog.wms.domain.StatusDoca;
import com.translog.wms.domain.StatusLote;
import com.translog.wms.domain.StatusPedido;
import com.translog.wms.domain.TipoDoca;
import com.translog.wms.domain.TipoMovimentacao;
import com.translog.wms.domain.Tomador;

/** Visões de leitura do WMS. Pedido é identificado pelo public_id; as demais entidades pelo id numérico. */
public final class WmsViews {

    public record EnderecoView(Long id, String logradouro, String numero, String complemento, String bairro,
            String cidade, String uf, String cep, BigDecimal latitude, BigDecimal longitude, String codigoIbge) {
        static EnderecoView de(Endereco e) {
            return new EnderecoView(e.getId(), e.getLogradouro(), e.getNumero(), e.getComplemento(), e.getBairro(),
                    e.getCidade(), e.getUf(), e.getCep(), e.getLatitude(), e.getLongitude(), e.getCodigoIbge());
        }
    }

    public record ParteView(Long id, String tipoPessoa, String documento, String nome, String inscricaoEstadual,
            String email, String telefone, EnderecoView endereco) {
        static ParteView de(Parte p) {
            return p == null ? null
                    : new ParteView(p.getId(), p.getTipoPessoa(), p.getDocumento(), p.getNome(),
                            p.getInscricaoEstadual(), p.getEmail(), p.getTelefone(),
                            EnderecoView.de(p.getEndereco()));
        }
    }

    public record CentroView(Long id, String nome, boolean ativo, Long idEstabelecimento, EnderecoView endereco) {
        static CentroView de(CentroDistribuicao c) {
            return new CentroView(c.getId(), c.getNome(), c.isAtivo(), c.getIdEstabelecimento(),
                    EnderecoView.de(c.getEndereco()));
        }
    }

    public record DocaView(Long id, String codigo, TipoDoca tipo, StatusDoca status, Long idCd) {
        static DocaView de(Doca d) {
            return new DocaView(d.getId(), d.getCodigo(), d.getTipo(), d.getStatus(), d.getCentro().getId());
        }
    }

    public record PosicaoView(Long id, String codigo, String corredor, String prateleira, int nivel,
            BigDecimal capacidadeMaxKg, boolean ocupada, Long idCd) {
        static PosicaoView de(PosicaoEstoque p) {
            return new PosicaoView(p.getId(), p.getCodigo(), p.getCorredor(), p.getPrateleira(), p.getNivel(),
                    p.getCapacidadeMaxKg(), p.isOcupada(), p.getCentro().getId());
        }
    }

    public record ItemView(Long id, String descricao, int quantidade, BigDecimal pesoKg, BigDecimal volumeM3,
            BigDecimal valorDeclarado) {
        static ItemView de(ItemCarga i) {
            return new ItemView(i.getId(), i.getDescricao(), i.getQuantidade(), i.getPesoKg(), i.getVolumeM3(),
                    i.getValorDeclarado());
        }
    }

    public record PedidoResumo(UUID id, String numeroPedido, TipoCarga tipoCarga, BigDecimal pesoTotalKg,
            BigDecimal volumeTotalM3, StatusPedido status, Long idCliente, Long idCd, Instant janelaEntregaInicio,
            Instant janelaEntregaFim) {
        static PedidoResumo de(PedidoTransporte p) {
            return new PedidoResumo(p.getPublicId(), p.getNumeroPedido(), p.getTipoCarga(), p.getPesoTotalKg(),
                    p.getVolumeTotalM3(), p.getStatus(), p.getIdCliente(), p.getIdCd(), p.getJanelaEntregaInicio(),
                    p.getJanelaEntregaFim());
        }
    }

    public record PedidoView(UUID id, String numeroPedido, TipoCarga tipoCarga, BigDecimal pesoTotalKg,
            BigDecimal volumeTotalM3, Instant janelaEntregaInicio, Instant janelaEntregaFim, StatusPedido status,
            Instant dataCriacao, Long idCliente, Long idCd, EnderecoView origem, EnderecoView destino,
            ParteView remetente, ParteView destinatario, Tomador tomador, ParteView parteTomadora,
            Instant atualizadoEm, long version, List<ItemView> itens) {
        static PedidoView de(PedidoTransporte p) {
            return new PedidoView(p.getPublicId(), p.getNumeroPedido(), p.getTipoCarga(), p.getPesoTotalKg(),
                    p.getVolumeTotalM3(), p.getJanelaEntregaInicio(), p.getJanelaEntregaFim(), p.getStatus(),
                    p.getDataCriacao(), p.getIdCliente(), p.getIdCd(), EnderecoView.de(p.getOrigem()),
                    EnderecoView.de(p.getDestino()), ParteView.de(p.getRemetente()),
                    ParteView.de(p.getDestinatario()), p.getTomador(), ParteView.de(p.getParteTomadora()),
                    p.getAtualizadoEm(), p.getVersion(), p.getItens().stream().map(ItemView::de).toList());
        }
    }

    public record LoteView(Long id, String codigoLote, StatusLote status, Instant dataRecebimento, UUID pedidoId,
            Long posicaoAtualId) {
        static LoteView de(LoteCarga l) {
            return new LoteView(l.getId(), l.getCodigoLote(), l.getStatus(), l.getDataRecebimento(),
                    l.getPedido().getPublicId(), l.getPosicaoAtual() == null ? null : l.getPosicaoAtual().getId());
        }
    }

    public record MovimentacaoView(Long id, TipoMovimentacao tipo, Instant dataMovimentacao, String observacao,
            Long loteId, Long posicaoOrigemId, Long posicaoDestinoId, Long docaId, Long usuarioId) {
        static MovimentacaoView de(MovimentacaoInterna m) {
            return new MovimentacaoView(m.getId(), m.getTipo(), m.getDataMovimentacao(), m.getObservacao(),
                    m.getLote().getId(), m.getOrigem() == null ? null : m.getOrigem().getId(),
                    m.getDestino() == null ? null : m.getDestino().getId(), m.getDoca().getId(), m.getIdUsuario());
        }
    }

    public record EvidenciaView(UUID id, String nomeOriginal, String tipoMime, long tamanhoBytes) {
    }

    public record AvariaView(Long id, String descricao, StatusAvaria status, String justificativa,
            Instant dataRegistro, Instant dataTratamento, UUID pedidoId, Long loteId, EvidenciaView evidencia) {
        static AvariaView de(Avaria a) {
            var arquivo = a.getEvidencia();
            return new AvariaView(a.getId(), a.getDescricao(), a.getStatus(), a.getJustificativa(),
                    a.getDataRegistro(), a.getDataTratamento(), a.getPedido().getPublicId(), a.getLote().getId(),
                    arquivo == null ? null
                            : new EvidenciaView(arquivo.getPublicId(), arquivo.getNomeOriginal(),
                                    arquivo.getTipoMime(), arquivo.getTamanhoBytes()));
        }
    }

    private WmsViews() {
    }
}
