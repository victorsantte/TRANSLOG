package com.translog.financeiro.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.financeiro.application.FinanceiroViews.CiotView;
import com.translog.financeiro.application.FinanceiroViews.ValePedagioView;
import com.translog.financeiro.domain.Ciot;
import com.translog.financeiro.domain.ValePedagio;
import com.translog.financeiro.infrastructure.CiotRepository;
import com.translog.financeiro.infrastructure.ValePedagioRepository;
import com.translog.viagens.application.ViagensParaFinanceiro.ViagemFinanceira;

/** CIOT e vale-pedágio da viagem (RF-24), registrados manualmente. */
@Service
@Transactional
public class CiotEValeService {

    public record RegistrarCiot(String numero, BigDecimal valor) {
    }

    public record RegistrarVale(String numero, BigDecimal valor) {
    }

    private final CiotRepository ciots;
    private final ValePedagioRepository vales;
    private final ViagemDoFinanceiro viagens;

    public CiotEValeService(CiotRepository ciots, ValePedagioRepository vales, ViagemDoFinanceiro viagens) {
        this.ciots = ciots;
        this.vales = vales;
        this.viagens = viagens;
    }

    public CiotView registrarCiot(UUID viagemId, RegistrarCiot pedido) {
        ViagemFinanceira viagem = viagens.obterAtiva(viagemId);
        if (ciots.findByIdViagem(viagem.id()).isPresent()) {
            throw new RegraDeNegocioException("A viagem já tem CIOT registrado");
        }
        if (ciots.existsByNumero(pedido.numero())) {
            throw new ConflitoException("Número de CIOT já cadastrado");
        }
        Ciot salvo = ciots.saveAndFlush(new Ciot(viagem.id(), pedido.numero(), pedido.valor()));
        return visaoCiot(salvo, viagem.publicId());
    }

    public ValePedagioView registrarVale(UUID viagemId, RegistrarVale pedido) {
        ViagemFinanceira viagem = viagens.obterAtiva(viagemId);
        ValePedagio salvo = vales.saveAndFlush(new ValePedagio(viagem.id(), pedido.numero(), pedido.valor()));
        return visaoVale(salvo, viagem.publicId());
    }

    @Transactional(readOnly = true)
    public CiotView consultarCiot(UUID viagemId) {
        ViagemFinanceira viagem = viagens.obter(viagemId);
        return ciots.findByIdViagem(viagem.id()).map(c -> visaoCiot(c, viagem.publicId()))
                .orElseThrow(() -> new NaoEncontradoException("CIOT não encontrado para a viagem"));
    }

    @Transactional(readOnly = true)
    public List<ValePedagioView> listarVales(UUID viagemId) {
        ViagemFinanceira viagem = viagens.obter(viagemId);
        return vales.findByIdViagemOrderByIdAsc(viagem.id()).stream().map(v -> visaoVale(v, viagem.publicId()))
                .toList();
    }

    void encerrarCiot(Long idViagem) {
        ciots.findByIdViagem(idViagem).ifPresent(Ciot::encerrar);
        ciots.flush();
    }

    private CiotView visaoCiot(Ciot c, UUID viagemPublicId) {
        return new CiotView(c.getId(), viagemPublicId, c.getNumero(), c.getValor(), c.getStatus());
    }

    private ValePedagioView visaoVale(ValePedagio v, UUID viagemPublicId) {
        return new ValePedagioView(v.getId(), viagemPublicId, v.getNumero(), v.getValor());
    }
}