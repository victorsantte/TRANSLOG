package com.translog.frota.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.translog.frota.domain.ApoliceSeguro;
import com.translog.frota.domain.CategoriaPeca;
import com.translog.frota.domain.CriterioManutencao;
import com.translog.frota.domain.DocumentoVeiculo;
import com.translog.frota.domain.ItemOrdemServico;
import com.translog.frota.domain.OrdemServico;
import com.translog.frota.domain.OrigemFrota;
import com.translog.frota.domain.Peca;
import com.translog.frota.domain.PlanoManutencao;
import com.translog.frota.domain.ProprietarioVeiculo;
import com.translog.frota.domain.SituacaoDocumento;
import com.translog.frota.domain.StatusOrdemServico;
import com.translog.frota.domain.StatusPlano;
import com.translog.frota.domain.StatusVeiculo;
import com.translog.frota.domain.TipoDocumentoVeiculo;
import com.translog.frota.domain.TipoOrdemServico;
import com.translog.frota.domain.TipoVeiculo;
import com.translog.frota.domain.Veiculo;

/** Visões de leitura do contexto de frota. Veículo é identificado pelo public_id. */
public final class FrotaViews {

    public record ProprietarioView(Long id, String tipoPessoa, String documento, String nome, String rntrc) {
        static ProprietarioView de(ProprietarioVeiculo p) {
            return p == null ? null
                    : new ProprietarioView(p.getId(), p.getTipoPessoa(), p.getDocumento(), p.getNome(), p.getRntrc());
        }
    }

    public record DocumentoView(Long id, TipoDocumentoVeiculo tipo, int exercicio, LocalDate dataVencimento,
            SituacaoDocumento situacao) {
        static DocumentoView de(DocumentoVeiculo d) {
            return new DocumentoView(d.getId(), d.getTipo(), d.getExercicio(), d.getDataVencimento(),
                    d.getSituacao());
        }
    }

    public record ApoliceView(Long id, String seguradora, String numeroApolice, LocalDate dataInicio,
            LocalDate dataVencimento, BigDecimal valorCobertura) {
        static ApoliceView de(ApoliceSeguro a) {
            return new ApoliceView(a.getId(), a.getSeguradora(), a.getNumeroApolice(), a.getDataInicio(),
                    a.getDataVencimento(), a.getValorCobertura());
        }
    }

    /** kmProxima/dataProxima são nulos quando o critério do plano não usa a dimensão. */
    public record PlanoView(Long id, String descricao, CriterioManutencao criterio, Integer intervaloKm,
            Integer intervaloDias, Integer kmUltimaManutencao, LocalDate dataUltimaManutencao, Integer kmProxima,
            LocalDate dataProxima, StatusPlano status) {
        static PlanoView de(PlanoManutencao p) {
            return new PlanoView(p.getId(), p.getDescricao(), p.getCriterio(), p.getIntervaloKm(),
                    p.getIntervaloDias(), p.getKmUltimaManutencao(), p.getDataUltimaManutencao(),
                    p.usaKm() ? p.getKmProxima() : null, p.usaTempo() ? p.getDataProxima() : null, p.getStatus());
        }
    }

    public record VeiculoResumo(UUID id, String placa, String marca, String modelo, TipoVeiculo tipo,
            StatusVeiculo status, int kmAtual) {
        static VeiculoResumo de(Veiculo v) {
            return new VeiculoResumo(v.getPublicId(), v.getPlaca(), v.getMarca(), v.getModelo(), v.getTipo(),
                    v.getStatus(), v.getKmAtual());
        }
    }

    public record VeiculoView(UUID id, String placa, String renavam, String chassi, String marca, String modelo,
            int anoFabricacao, TipoVeiculo tipo, OrigemFrota origemFrota, BigDecimal capacidadeMaxKg,
            BigDecimal capacidadeMaxM3, int kmAtual, StatusVeiculo status, String motivoBloqueio,
            UUID veiculoAcopladoId, Integer taraKg, String ufLicenciamento, String tipoRodado,
            String tipoCarroceria, ProprietarioView proprietario, Instant atualizadoEm, long version,
            List<DocumentoView> documentos, List<ApoliceView> apolices, List<PlanoView> planos) {
        static VeiculoView de(Veiculo v) {
            return new VeiculoView(v.getPublicId(), v.getPlaca(), v.getRenavam(), v.getChassi(), v.getMarca(),
                    v.getModelo(), v.getAnoFabricacao(), v.getTipo(), v.getOrigemFrota(), v.getCapacidadeMaxKg(),
                    v.getCapacidadeMaxM3(), v.getKmAtual(), v.getStatus(), v.getMotivoBloqueio(),
                    v.getVeiculoAcoplado() == null ? null : v.getVeiculoAcoplado().getPublicId(), v.getTaraKg(),
                    v.getUfLicenciamento(), v.getTipoRodado(), v.getTipoCarroceria(),
                    ProprietarioView.de(v.getProprietario()), v.getAtualizadoEm(), v.getVersion(),
                    v.getDocumentos().stream().map(DocumentoView::de).toList(),
                    v.getApolices().stream().map(ApoliceView::de).toList(),
                    v.getPlanos().stream().map(PlanoView::de).toList());
        }
    }

    public record PecaView(Long id, String codigo, String descricao, CategoriaPeca categoria,
            int quantidadeEstoque, int estoqueMinimo, BigDecimal custoUnitario, long version) {
        static PecaView de(Peca p) {
            return new PecaView(p.getId(), p.getCodigo(), p.getDescricao(), p.getCategoria(),
                    p.getQuantidadeEstoque(), p.getEstoqueMinimo(), p.getCustoUnitario(), p.getVersion());
        }
    }

    public record ItemOsView(Long id, Long idPeca, String codigoPeca, String descricaoPeca, int quantidade,
            BigDecimal custoUnitario) {
        static ItemOsView de(ItemOrdemServico i) {
            return new ItemOsView(i.getId(), i.getPeca().getId(), i.getPeca().getCodigo(),
                    i.getPeca().getDescricao(), i.getQuantidade(), i.getCustoUnitario());
        }
    }

    public record OrdemServicoView(Long id, String numeroOs, TipoOrdemServico tipo, String descricao,
            boolean defeitoCritico, StatusOrdemServico status, Instant dataAbertura, Instant dataConclusao,
            UUID veiculoId, Long planoId, Long idUsuarioResponsavel, long version, List<ItemOsView> itens) {
        static OrdemServicoView de(OrdemServico o) {
            return new OrdemServicoView(o.getId(), o.getNumeroOs(), o.getTipo(), o.getDescricao(),
                    o.isDefeitoCritico(), o.getStatus(), o.getDataAbertura(), o.getDataConclusao(),
                    o.getVeiculo().getPublicId(), o.getPlano() == null ? null : o.getPlano().getId(),
                    o.getIdUsuarioResponsavel(), o.getVersion(), o.getItens().stream().map(ItemOsView::de).toList());
        }
    }

    public record ResultadoRotina(int documentosAtualizados, int planosAtualizados) {
    }

    private FrotaViews() {
    }
}
