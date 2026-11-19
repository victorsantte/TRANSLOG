package com.translog.comercial.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.translog.comercial.domain.ClienteEmbarcador;
import com.translog.comercial.domain.ContatoCliente;
import com.translog.comercial.domain.ContratoCliente;
import com.translog.comercial.domain.RegraPrecificacao;
import com.translog.comercial.domain.StatusContrato;
import com.translog.comercial.domain.TabelaFrete;
import com.translog.comercial.domain.TipoCalculo;

/** Visões de leitura do contexto comercial. */
public final class ClienteViews {

    public record ContatoView(Long id, String nome, String cargo, String email, String telefone, boolean principal) {
        static ContatoView de(ContatoCliente c) {
            return new ContatoView(c.getId(), c.getNome(), c.getCargo(), c.getEmail(), c.getTelefone(),
                    c.isPrincipal());
        }
    }

    public record RegraView(Long id, TipoCalculo tipoCalculo, String ufOrigem, String ufDestino,
            BigDecimal pesoMinKg, BigDecimal pesoMaxKg, BigDecimal valorBase, BigDecimal valorPorKm,
            BigDecimal valorPorKg, BigDecimal percentualAdValorem) {
        static RegraView de(RegraPrecificacao r) {
            return new RegraView(r.getId(), r.getTipoCalculo(), r.getUfOrigem(), r.getUfDestino(), r.getPesoMinKg(),
                    r.getPesoMaxKg(), r.getValorBase(), r.getValorPorKm(), r.getValorPorKg(),
                    r.getPercentualAdValorem());
        }
    }

    public record TabelaFreteView(Long id, String nome, LocalDate vigenciaInicio, LocalDate vigenciaFim,
            boolean ativa, List<RegraView> regras) {
        static TabelaFreteView de(TabelaFrete t) {
            return new TabelaFreteView(t.getId(), t.getNome(), t.getVigenciaInicio(), t.getVigenciaFim(),
                    t.isAtiva(), t.getRegras().stream().map(RegraView::de).toList());
        }
    }

    public record ContratoView(Long id, String numeroContrato, LocalDate dataInicio, LocalDate dataFim,
            int prazoSlaHoras, BigDecimal percentualAlertaSla, BigDecimal percentualMultaAtraso,
            StatusContrato status, List<TabelaFreteView> tabelasFrete) {
        static ContratoView de(ContratoCliente c) {
            return new ContratoView(c.getId(), c.getNumeroContrato(), c.getDataInicio(), c.getDataFim(),
                    c.getPrazoSlaHoras(), c.getPercentualAlertaSla(), c.getPercentualMultaAtraso(), c.getStatus(),
                    c.getTabelas().stream().map(TabelaFreteView::de).toList());
        }
    }

    public record ClienteResumo(Long id, String razaoSocial, String nomeFantasia, String cnpj, boolean ativo) {
        static ClienteResumo de(ClienteEmbarcador c) {
            return new ClienteResumo(c.getId(), c.getRazaoSocial(), c.getNomeFantasia(), c.getCnpj(), c.isAtivo());
        }
    }

    public record ClienteView(Long id, String razaoSocial, String nomeFantasia, String cnpj, String email,
            String telefone, boolean ativo, Instant dataCadastro, List<ContatoView> contatos,
            List<ContratoView> contratos) {
        static ClienteView de(ClienteEmbarcador c) {
            return new ClienteView(c.getId(), c.getRazaoSocial(), c.getNomeFantasia(), c.getCnpj(), c.getEmail(),
                    c.getTelefone(), c.isAtivo(), c.getDataCadastro(),
                    c.getContatos().stream().map(ContatoView::de).toList(),
                    c.getContratos().stream().map(ContratoView::de).toList());
        }
    }

    private ClienteViews() {
    }
}
