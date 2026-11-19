package com.translog.wms.application;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.Localizacao;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;
import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.iam.application.ConsultaEstabelecimentos;
import com.translog.wms.application.WmsViews.CentroView;
import com.translog.wms.application.WmsViews.DocaView;
import com.translog.wms.application.WmsViews.PosicaoView;
import com.translog.wms.domain.CentroDistribuicao;
import com.translog.wms.domain.Doca;
import com.translog.wms.domain.Endereco.DadosEndereco;
import com.translog.wms.domain.PosicaoEstoque;
import com.translog.wms.domain.PosicaoEstoque.DadosPosicao;
import com.translog.wms.domain.StatusDoca;
import com.translog.wms.domain.TipoDoca;
import com.translog.wms.infrastructure.CentroDistribuicaoRepository;
import com.translog.wms.infrastructure.DocaRepository;
import com.translog.wms.infrastructure.PosicaoEstoqueRepository;

/** Cadastro do centro de distribuição, docas e posições de estoque (RF-07). */
@Service
@Transactional
public class CentroDistribuicaoService implements CentrosParaViagem {

    private final CentroDistribuicaoRepository centros;
    private final DocaRepository docas;
    private final PosicaoEstoqueRepository posicoes;
    private final CadastroDeEnderecos enderecos;
    private final ConsultaEstabelecimentos estabelecimentos;
    private final Auditor auditor;

    public CentroDistribuicaoService(CentroDistribuicaoRepository centros, DocaRepository docas,
            PosicaoEstoqueRepository posicoes, CadastroDeEnderecos enderecos,
            ConsultaEstabelecimentos estabelecimentos, Auditor auditor) {
        this.centros = centros;
        this.docas = docas;
        this.posicoes = posicoes;
        this.enderecos = enderecos;
        this.estabelecimentos = estabelecimentos;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public Page<CentroView> listar(Pageable pageable) {
        return centros.findAll(pageable).map(CentroView::de);
    }

    @Transactional(readOnly = true)
    public CentroView obter(Long id) {
        return CentroView.de(buscar(id));
    }

    public CentroView criar(String nome, DadosEndereco endereco, Long idEstabelecimento) {
        estabelecimentos.exigirAtivo(idEstabelecimento);
        CentroDistribuicao centro = centros.saveAndFlush(
                new CentroDistribuicao(nome, enderecos.obter(endereco), idEstabelecimento));
        auditar("centro_distribuicao", centro.getId(), OperacaoAuditoria.CREATE, Map.of(), centro.snapshot());
        return CentroView.de(centro);
    }

    public CentroView atualizar(Long id, String nome, boolean ativo, DadosEndereco endereco,
            Long idEstabelecimento) {
        CentroDistribuicao centro = buscar(id);
        estabelecimentos.exigirAtivo(idEstabelecimento);
        var antes = centro.snapshot();
        centro.atualizar(nome, ativo, enderecos.obter(endereco), idEstabelecimento);
        centros.flush();
        auditar("centro_distribuicao", id, OperacaoAuditoria.UPDATE, antes, centro.snapshot());
        return CentroView.de(centro);
    }

    @Override
    @Transactional(readOnly = true)
    public Localizacao localizacaoDoCd(Long idCd) {
        return buscar(idCd).getEndereco().localizacao();
    }

    /** O CD precisa existir e estar ativo para receber pedidos e originar viagens. */
    @Override
    @Transactional(readOnly = true)
    public void exigirAtivo(Long idCd) {
        CentroDistribuicao centro = buscar(idCd);
        if (!centro.isAtivo()) {
            throw new RegraDeNegocioException("O centro de distribuição " + centro.getNome() + " está inativo");
        }
    }

    @Transactional(readOnly = true)
    public List<DocaView> listarDocas(Long idCd) {
        buscar(idCd);
        return docas.findByCentroIdOrderByCodigo(idCd).stream().map(DocaView::de).toList();
    }

    public DocaView criarDoca(Long idCd, String codigo, TipoDoca tipo) {
        CentroDistribuicao centro = buscar(idCd);
        if (docas.existsByCentroIdAndCodigo(idCd, codigo.trim())) {
            throw new ConflitoException("Já existe a doca " + codigo + " neste centro de distribuição");
        }
        Doca doca = docas.saveAndFlush(new Doca(centro, codigo, tipo));
        auditar("doca", doca.getId(), OperacaoAuditoria.CREATE, Map.of(), doca.snapshot());
        return DocaView.de(doca);
    }

    public DocaView atualizarDoca(Long id, String codigo, TipoDoca tipo, StatusDoca status) {
        Doca doca = docas.findById(id).orElseThrow(() -> new NaoEncontradoException("Doca não encontrada"));
        if (docas.existsByCentroIdAndCodigoAndIdNot(doca.getCentro().getId(), codigo.trim(), id)) {
            throw new ConflitoException("Já existe a doca " + codigo + " neste centro de distribuição");
        }
        var antes = doca.snapshot();
        doca.atualizar(codigo, tipo, status);
        docas.flush();
        auditar("doca", id, OperacaoAuditoria.UPDATE, antes, doca.snapshot());
        return DocaView.de(doca);
    }

    /** A exclusão é recusada (409) se a doca já foi usada em alguma movimentação. */
    public void excluirDoca(Long id) {
        Doca doca = docas.findById(id).orElseThrow(() -> new NaoEncontradoException("Doca não encontrada"));
        var antes = doca.snapshot();
        docas.delete(doca);
        docas.flush();
        auditar("doca", id, OperacaoAuditoria.DELETE, antes, Map.of());
    }

    @Transactional(readOnly = true)
    public Page<PosicaoView> listarPosicoes(Long idCd, Pageable pageable) {
        buscar(idCd);
        return posicoes.findByCentroId(idCd, pageable).map(PosicaoView::de);
    }

    public PosicaoView criarPosicao(Long idCd, DadosPosicao dados) {
        CentroDistribuicao centro = buscar(idCd);
        if (posicoes.existsByCentroIdAndCodigo(idCd, dados.codigo().trim())) {
            throw new ConflitoException("Já existe a posição " + dados.codigo() + " neste centro de distribuição");
        }
        PosicaoEstoque posicao = posicoes.saveAndFlush(new PosicaoEstoque(centro, dados));
        auditar("posicao_estoque", posicao.getId(), OperacaoAuditoria.CREATE, Map.of(), posicao.snapshot());
        return PosicaoView.de(posicao);
    }

    public PosicaoView atualizarPosicao(Long id, DadosPosicao dados) {
        PosicaoEstoque posicao = posicoes.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Posição não encontrada"));
        if (posicoes.existsByCentroIdAndCodigoAndIdNot(posicao.getCentro().getId(), dados.codigo().trim(), id)) {
            throw new ConflitoException("Já existe a posição " + dados.codigo() + " neste centro de distribuição");
        }
        var antes = posicao.snapshot();
        posicao.atualizar(dados);
        posicoes.flush();
        auditar("posicao_estoque", id, OperacaoAuditoria.UPDATE, antes, posicao.snapshot());
        return PosicaoView.de(posicao);
    }

    /** A exclusão é recusada (409) se a posição já guardou algum lote. */
    public void excluirPosicao(Long id) {
        PosicaoEstoque posicao = posicoes.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Posição não encontrada"));
        var antes = posicao.snapshot();
        posicoes.delete(posicao);
        posicoes.flush();
        auditar("posicao_estoque", id, OperacaoAuditoria.DELETE, antes, Map.of());
    }

    private CentroDistribuicao buscar(Long id) {
        return centros.findById(id).orElseThrow(() -> new NaoEncontradoException("Centro de distribuição não encontrado"));
    }

    private void auditar(String entidade, Long id, OperacaoAuditoria operacao, Map<String, Object> antes,
            Map<String, Object> depois) {
        auditor.registrar(new RegistroAuditoria(entidade, id, operacao, antes, depois, null));
    }
}
