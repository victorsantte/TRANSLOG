package com.translog.wms.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.wms.domain.Endereco;
import com.translog.wms.domain.ItemCarga;
import com.translog.wms.domain.Parte;
import com.translog.wms.domain.PedidoTransporte;
import com.translog.wms.infrastructure.PedidoRepository;

@Service
@Transactional(readOnly = true)
public class PedidosParaFinanceiroService implements PedidosParaFinanceiro {

    private final PedidoRepository pedidos;

    public PedidosParaFinanceiroService(PedidoRepository pedidos) {
        this.pedidos = pedidos;
    }

    @Override
    public List<PedidoFinanceiro> porIds(Collection<Long> ids) {
        return pedidos.findAllById(ids).stream().sorted(Comparator.comparing(PedidoTransporte::getId))
                .map(PedidosParaFinanceiroService::resumir).toList();
    }

    @Override
    public Optional<PedidoFinanceiro> porPublicId(UUID publicId) {
        return pedidos.findByPublicId(publicId).map(PedidosParaFinanceiroService::resumir);
    }

    private static PedidoFinanceiro resumir(PedidoTransporte p) {
        BigDecimal distancia = BigDecimal.valueOf(p.getOrigem().localizacao().distanciaKm(
                p.getDestino().localizacao())).setScale(2, RoundingMode.HALF_UP);
        BigDecimal valor = p.getItens().stream().map(ItemCarga::getValorDeclarado).reduce(BigDecimal.ZERO,
                BigDecimal::add);
        List<ParteDoPedido> partes = new ArrayList<>();
        partes.add(parte("REMETENTE", p.getRemetente()));
        partes.add(parte("DESTINATARIO", p.getDestinatario()));
        if (p.getParteTomadora() != null) {
            partes.add(parte("TOMADOR", p.getParteTomadora()));
        }
        return new PedidoFinanceiro(p.getId(), p.getPublicId(), p.getNumeroPedido(), p.getIdCliente(), p.getStatus().name(),
                p.getOrigem().getUf(), p.getDestino().getUf(), p.getPesoTotalKg(), distancia, valor, partes);
    }

    private static ParteDoPedido parte(String papel, Parte parte) {
        Endereco e = parte.getEndereco();
        return new ParteDoPedido(papel, parte.getDocumento(), parte.getNome(), e == null ? null : e.getCidade(),
                e == null ? null : e.getUf(), e == null ? null : e.getCep());
    }
}
