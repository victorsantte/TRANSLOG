package com.translog.rastreabilidade.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.translog.rastreabilidade.domain.ComprovanteEntrega;
import com.translog.rastreabilidade.domain.EventoRastreamento;
import com.translog.rastreabilidade.domain.Ocorrencia;
import com.translog.rastreabilidade.domain.PosicaoViagem;
import com.translog.rastreabilidade.domain.SlaPedido;
import com.translog.rastreabilidade.domain.StatusSla;
import com.translog.rastreabilidade.domain.TipoComprovante;
import com.translog.rastreabilidade.domain.TipoEvento;
import com.translog.rastreabilidade.domain.TipoOcorrencia;

public final class RastreabilidadeViews {

    public record ComprovanteView(Long id, TipoComprovante tipo, UUID arquivoId, String nomeRecebedor,
            String documentoRecebedor, Instant dataRegistro) {

        static ComprovanteView de(ComprovanteEntrega c) {
            return new ComprovanteView(c.getId(), c.getTipo(), c.getArquivo().getPublicId(), c.getNomeRecebedor(),
                    c.getDocumentoRecebedor(), c.getDataRegistro());
        }
    }

    public record OcorrenciaView(Long id, TipoOcorrencia tipo, String descricao, BigDecimal latitude,
            BigDecimal longitude, Instant dataOcorrencia, UUID pedidoId, UUID viagemId, Long motoristaId,
            List<ComprovanteView> comprovantes) {

        static OcorrenciaView de(Ocorrencia o, UUID pedidoId, UUID viagemId) {
            return new OcorrenciaView(o.getId(), o.getTipo(), o.getDescricao(), o.getLatitude(), o.getLongitude(),
                    o.getDataOcorrencia(), pedidoId, viagemId, o.getIdMotorista(),
                    o.getComprovantes().stream().map(ComprovanteView::de).toList());
        }
    }

    /** {@code criada} é falso quando o registro repetido devolveu a ocorrência já existente. */
    public record ResultadoOcorrencia(OcorrenciaView ocorrencia, boolean criada) {
    }

    public record EventoView(Long id, TipoEvento tipoEvento, String statusAnterior, String statusNovo,
            String descricao, Instant dataEvento, UUID viagemId, Long usuarioId) {

        static EventoView de(EventoRastreamento e, UUID viagemId) {
            return new EventoView(e.getId(), e.getTipoEvento(), e.getStatusAnterior(), e.getStatusNovo(),
                    e.getDescricao(), e.getDataEvento(), viagemId, e.getIdUsuario());
        }
    }

    public record SlaView(UUID pedidoId, StatusSla status, Instant prazoLimite, BigDecimal tempoRestantePct,
            Instant dataEntregaReal, boolean entregueNoPrazo, Instant dataAtualizacao) {

        static SlaView de(SlaPedido s, UUID pedidoId) {
            return new SlaView(pedidoId, s.getStatus(), s.getPrazoLimite(), s.getTempoRestantePct(),
                    s.getDataEntregaReal(), s.isEntregueNoPrazo(), s.getDataAtualizacao());
        }
    }

    public record ResultadoRotinaSla(int avaliados, int alertas) {
    }

    /** Endereço de entrega visível ao motorista: apenas logística, sem dados pessoais (LGPD). */
    public record EnderecoView(String logradouro, String numero, String complemento, String bairro, String cidade,
            String uf, String cep) {
    }

    /** Janela de entrega em ISO-8601 (mesmo formato dos outros campos de data da API). */
    public record JanelaEntregaView(Instant inicio, Instant fim) {
    }

    /** Entrega da viagem em curso, na ordem prevista; {@code pendente} é verdadeiro até haver desfecho. */
    public record EntregaDaViagem(UUID pedidoId, String numero, String status, boolean pendente, double latitude,
            double longitude, String destinatario, EnderecoView endereco, JanelaEntregaView janelaEntrega) {
    }

    public record MinhaViagemView(UUID viagemId, String codigo, String status, List<EntregaDaViagem> entregas) {
    }

    /** Posição de GPS recebida do motorista; {@code capturadoEm} vem do aparelho, {@code recebidoEm} do servidor. */
    public record PosicaoViagemView(String id, UUID viagemId, double latitude, double longitude, Instant capturadoEm,
            Instant recebidoEm) {

        public static PosicaoViagemView de(PosicaoViagem p) {
            return new PosicaoViagemView(p.getId(), p.getIdViagem(), p.getLatitude(), p.getLongitude(),
                    p.getCapturadoEm(), p.getRecebidoEm());
        }
    }

    private RastreabilidadeViews() {
    }
}
