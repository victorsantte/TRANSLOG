package com.translog.financeiro.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.financeiro.application.FinanceiroViews.LancamentoView;
import com.translog.financeiro.application.FinanceiroViews.ResultadoRotinaLancamentos;
import com.translog.financeiro.domain.Faturamento;
import com.translog.financeiro.domain.LancamentoFinanceiro;
import com.translog.financeiro.domain.StatusLancamento;
import com.translog.financeiro.domain.TipoLancamento;
import com.translog.financeiro.infrastructure.FaturamentoRepository;
import com.translog.financeiro.infrastructure.LancamentoRepository;
import com.translog.iam.application.UsuarioAtual;

/** Lançamentos a pagar e a receber (RF-21, D2): consulta filtrada e liquidação manual. */
@Service
@Transactional
public class LancamentoService {

    public record FiltroLancamentos(StatusLancamento status, TipoLancamento tipo, LocalDate vencimentoDe,
            LocalDate vencimentoAte) {
    }

    public record Liquidar(LocalDate dataLiquidacao) {
    }

    private final LancamentoRepository lancamentos;
    private final FaturamentoRepository faturamentos;
    private final Auditor auditor;
    private final UsuarioAtual usuarioAtual;
    private final Clock relogio;

    public LancamentoService(LancamentoRepository lancamentos, FaturamentoRepository faturamentos, Auditor auditor,
            UsuarioAtual usuarioAtual, Clock relogio) {
        this.lancamentos = lancamentos;
        this.faturamentos = faturamentos;
        this.auditor = auditor;
        this.usuarioAtual = usuarioAtual;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<LancamentoView> listar(FiltroLancamentos filtro, Pageable pageable) {
        Specification<LancamentoFinanceiro> spec = (raiz, q, cb) -> cb.conjunction();
        if (filtro.status() != null) {
            spec = spec.and((raiz, q, cb) -> cb.equal(raiz.get("status"), filtro.status()));
        }
        if (filtro.tipo() != null) {
            spec = spec.and((raiz, q, cb) -> cb.equal(raiz.get("tipo"), filtro.tipo()));
        }
        if (filtro.vencimentoDe() != null) {
            spec = spec.and((raiz, q, cb) -> cb.greaterThanOrEqualTo(raiz.get("dataVencimento"), filtro.vencimentoDe()));
        }
        if (filtro.vencimentoAte() != null) {
            spec = spec.and((raiz, q, cb) -> cb.lessThanOrEqualTo(raiz.get("dataVencimento"), filtro.vencimentoAte()));
        }
        return lancamentos.findAll(spec, pageable).map(this::visao);
    }

    public LancamentoView liquidar(Long id, Liquidar pedido) {
        LancamentoFinanceiro l = lancamentos.findById(id).orElseThrow(() -> new NaoEncontradoException(
                "Lançamento não encontrado"));
        var antes = l.snapshot();
        l.liquidar(pedido.dataLiquidacao());
        lancamentos.flush();
        auditor.registrar(new RegistroAuditoria("lancamento_financeiro", l.getId(), OperacaoAuditoria.UPDATE, antes,
                l.snapshot(), null));
        return visao(l);
    }

    /** Marca PENDENTE vencido como ATRASADO (RF-21). */
    public ResultadoRotinaLancamentos marcarAtrasados() {
        LocalDate hoje = LocalDate.now(relogio.withZone(ZoneOffset.UTC));
        List<LancamentoFinanceiro> pendentes = lancamentos
                .findByStatusAndDataVencimentoBeforeOrderByIdAsc(StatusLancamento.PENDENTE, hoje);
        int alterados = 0;
        for (LancamentoFinanceiro l : pendentes) {
            var antes = l.snapshot();
            if (l.atualizarAtraso(hoje)) {
                alterados++;
                lancamentos.flush();
                usuarioAtual.autenticado().ifPresent(u -> auditor.registrar(
                        new RegistroAuditoria("lancamento_financeiro", l.getId(), OperacaoAuditoria.UPDATE, antes,
                                l.snapshot(), u.id())));
            }
        }
        return new ResultadoRotinaLancamentos(alterados);
    }

    private LancamentoView visao(LancamentoFinanceiro l) {
        java.util.UUID faturamentoId = null;
        if (l.getIdFaturamento() != null) {
            faturamentoId = faturamentos.findById(l.getIdFaturamento()).map(Faturamento::getPublicId).orElse(null);
        }
        return new LancamentoView(l.getId(), l.getTipo(), l.getDescricao(), l.getValor(), l.getDataVencimento(),
                l.getDataLiquidacao(), l.getStatus(), faturamentoId, l.getIdCusto());
    }
}