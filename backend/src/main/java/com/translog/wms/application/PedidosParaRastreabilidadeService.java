package com.translog.wms.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.wms.domain.Avaria;
import com.translog.wms.domain.LoteCarga;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.infrastructure.AvariaRepository;
import com.translog.wms.infrastructure.LoteRepository;
import com.translog.wms.infrastructure.PedidoRepository;

/** Implementação, no WMS, da interface usada pela rastreabilidade para dar o desfecho da carga (RF-19, RN-08). */
@Service
@Transactional
public class PedidosParaRastreabilidadeService implements PedidosParaRastreabilidade {

    private final PedidoRepository pedidos;
    private final LoteRepository lotes;
    private final AvariaRepository avarias;
    private final Auditor auditor;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public PedidosParaRastreabilidadeService(PedidoRepository pedidos, LoteRepository lotes, AvariaRepository avarias,
            Auditor auditor, ApplicationEventPublisher eventos, Clock relogio) {
        this.pedidos = pedidos;
        this.lotes = lotes;
        this.avarias = avarias;
        this.auditor = auditor;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PedidoRastreavel> obter(UUID publicId) {
        return pedidos.findByPublicId(publicId).map(PedidosParaRastreabilidadeService::resumir);
    }

    @Override
    public Optional<PedidoRastreavel> bloquear(UUID publicId) {
        return pedidos.bloquearPorPublicId(List.of(publicId)).stream().findFirst()
                .map(PedidosParaRastreabilidadeService::resumir);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoRastreavel> porIds(Collection<Long> ids) {
        return pedidos.findAllComDestinoEDestinatarioPorIds(ids).stream()
                .sorted(Comparator.comparing(PedidoTransporte::getId))
                .map(PedidosParaRastreabilidadeService::resumir).toList();
    }

    @Override
    public void registrarEntrega(Long idPedido, Long idUsuario) {
        transitar(idPedido, idUsuario, PedidoTransporte::registrarEntrega);
    }

    @Override
    public void registrarAvaria(Long idPedido, String descricao, Long idUsuario) {
        PedidoTransporte pedido = buscar(idPedido);
        LoteCarga lote = lotes.findFirstByPedidoIdOrderByIdDesc(idPedido).orElseGet(
                () -> lotes.saveAndFlush(LoteCarga.expedidoEmRota(gerarCodigoDeLote(), pedido, relogio.instant())));
        Avaria avaria = avarias.saveAndFlush(new Avaria(descricao, null, lote, idUsuario, relogio.instant()));
        auditor.registrar(new RegistroAuditoria("avaria", avaria.getId(), OperacaoAuditoria.CREATE, Map.of(),
                avaria.snapshot(), null));
        transitar(pedido, idUsuario, PedidoTransporte::registrarAvaria);
    }

    @Override
    public void registrarDevolucao(Long idPedido, Long idUsuario) {
        transitar(idPedido, idUsuario, PedidoTransporte::registrarDevolucao);
    }

    private void transitar(Long idPedido, Long idUsuario, Consumer<PedidoTransporte> transicao) {
        transitar(buscar(idPedido), idUsuario, transicao);
    }

    private void transitar(PedidoTransporte pedido, Long idUsuario, Consumer<PedidoTransporte> transicao) {
        String anterior = pedido.getStatus().name();
        transicao.accept(pedido);
        pedidos.flush();
        eventos.publishEvent(new StatusDoPedidoAlterado(pedido.getId(), anterior, pedido.getStatus().name(),
                idUsuario));
    }

    private PedidoTransporte buscar(Long id) {
        return pedidos.findById(id).orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
    }

    private String gerarCodigoDeLote() {
        String codigo;
        do {
            String data = LocalDate.now(relogio.withZone(ZoneOffset.UTC)).toString().replace("-", "");
            String sufixo = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            codigo = "LT-" + data + "-" + sufixo;
        } while (lotes.existsByCodigoLote(codigo));
        return codigo;
    }

    private static PedidoRastreavel resumir(PedidoTransporte p) {
        var dest = p.getDestino();
        var endereco = new PedidosParaRastreabilidade.EnderecoEntrega(
                dest.getLogradouro(), dest.getNumero(), dest.getComplemento(),
                dest.getBairro(), dest.getCidade(), dest.getUf(), dest.getCep());
        var janela = new PedidosParaRastreabilidade.JanelaEntrega(
                p.getJanelaEntregaInicio(), p.getJanelaEntregaFim());
        return new PedidoRastreavel(p.getId(), p.getPublicId(), p.getNumeroPedido(), p.getIdCliente(),
                p.getStatus().name(), p.getDestino().localizacao(),
                p.getDestinatario().getNome(), endereco, janela);
    }
}
