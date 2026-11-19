package com.translog.comercial.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comercial.application.ClienteViews.ClienteResumo;
import com.translog.comercial.application.ClienteViews.ClienteView;
import com.translog.comercial.application.ClienteViews.ContratoView;
import com.translog.comercial.application.ClienteViews.TabelaFreteView;
import com.translog.comercial.domain.CalculadoraDeFrete;
import com.translog.comercial.domain.ClienteEmbarcador;
import com.translog.comercial.domain.ClienteEmbarcador.DadosCliente;
import com.translog.comercial.domain.ContatoCliente.DadosContato;
import com.translog.comercial.domain.ContratoCliente;
import com.translog.comercial.domain.ContratoCliente.DadosContrato;
import com.translog.comercial.domain.DadosRegra;
import com.translog.comercial.domain.EntradaFrete;
import com.translog.comercial.domain.ResultadoFrete;
import com.translog.comercial.domain.TabelaFrete;
import com.translog.comercial.infrastructure.ClienteRepository;
import com.translog.comercial.infrastructure.ContratoRepository;
import com.translog.comum.application.Auditor;
import com.translog.comum.domain.ConflitoException;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.domain.OperacaoAuditoria;
import com.translog.comum.domain.RegistroAuditoria;

/** Clientes embarcadores, contratos e tabelas de frete (RF-03, RF-04). */
@Service
@Transactional
public class ClienteService {

    public record DadosTabela(String nome, LocalDate vigenciaInicio, LocalDate vigenciaFim, boolean ativa,
            List<DadosRegra> regras) {
        TabelaFrete criar() {
            return new TabelaFrete(nome, vigenciaInicio, vigenciaFim, ativa, regras);
        }
    }

    private final ClienteRepository clientes;
    private final ContratoRepository contratos;
    private final Auditor auditor;
    private final Clock relogio;

    public ClienteService(ClienteRepository clientes, ContratoRepository contratos, Auditor auditor, Clock relogio) {
        this.clientes = clientes;
        this.contratos = contratos;
        this.auditor = auditor;
        this.relogio = relogio;
    }

    @Transactional(readOnly = true)
    public Page<ClienteResumo> listar(Pageable pageable) {
        return clientes.findAll(pageable).map(ClienteResumo::de);
    }

    @Transactional(readOnly = true)
    public ClienteView obter(Long id) {
        return ClienteView.de(buscar(id));
    }

    public ClienteView criar(DadosCliente dados, List<DadosContato> contatos, DadosContrato contrato,
            DadosTabela tabela) {
        validarCnpjLivre(dados.cnpj(), null);
        validarNumeroLivre(contrato.numeroContrato(), null);
        ClienteEmbarcador cliente = new ClienteEmbarcador(dados, relogio.instant());
        cliente.substituirContatos(contatos);
        ContratoCliente novoContrato = new ContratoCliente(contrato);
        novoContrato.adicionarTabela(tabela.criar());
        cliente.adicionarContrato(novoContrato);
        cliente.validarParaSalvar();
        clientes.saveAndFlush(cliente);
        auditar("cliente_embarcador", cliente.getId(), OperacaoAuditoria.CREATE, Map.of(), cliente.snapshot());
        auditar("contrato_cliente", novoContrato.getId(), OperacaoAuditoria.CREATE, Map.of(), novoContrato.snapshot());
        TabelaFrete nova = novoContrato.getTabelas().get(0);
        auditar("tabela_frete", nova.getId(), OperacaoAuditoria.CREATE, Map.of(), nova.snapshot());
        return ClienteView.de(cliente);
    }

    public ClienteView atualizar(Long id, DadosCliente dados) {
        ClienteEmbarcador cliente = buscar(id);
        validarCnpjLivre(dados.cnpj(), id);
        var antes = cliente.snapshot();
        cliente.atualizar(dados);
        auditar("cliente_embarcador", id, OperacaoAuditoria.UPDATE, antes, cliente.snapshot());
        return ClienteView.de(cliente);
    }

    public ClienteView substituirContatos(Long id, List<DadosContato> contatos) {
        ClienteEmbarcador cliente = buscar(id);
        var antes = cliente.snapshot();
        cliente.substituirContatos(contatos);
        auditar("cliente_embarcador", id, OperacaoAuditoria.UPDATE, antes, cliente.snapshot());
        clientes.flush();
        return ClienteView.de(cliente);
    }

    public ContratoView criarContrato(Long idCliente, DadosContrato dados, DadosTabela tabela) {
        ClienteEmbarcador cliente = buscar(idCliente);
        validarNumeroLivre(dados.numeroContrato(), null);
        ContratoCliente contrato = new ContratoCliente(dados);
        if (tabela != null) {
            contrato.adicionarTabela(tabela.criar());
        }
        cliente.adicionarContrato(contrato);
        cliente.validarParaSalvar();
        clientes.flush();
        auditar("contrato_cliente", contrato.getId(), OperacaoAuditoria.CREATE, Map.of(), contrato.snapshot());
        contrato.getTabelas().forEach(t -> auditar("tabela_frete", t.getId(), OperacaoAuditoria.CREATE, Map.of(),
                t.snapshot()));
        return ContratoView.de(contrato);
    }

    public ContratoView atualizarContrato(Long idCliente, Long idContrato, DadosContrato dados) {
        ContratoCliente contrato = buscar(idCliente).buscarContrato(idContrato);
        validarNumeroLivre(dados.numeroContrato(), idContrato);
        var antes = contrato.snapshot();
        contrato.atualizar(dados);
        auditar("contrato_cliente", idContrato, OperacaoAuditoria.UPDATE, antes, contrato.snapshot());
        return ContratoView.de(contrato);
    }

    public TabelaFreteView criarTabela(Long idCliente, Long idContrato, DadosTabela dados) {
        ClienteEmbarcador cliente = buscar(idCliente);
        TabelaFrete tabela = dados.criar();
        cliente.buscarContrato(idContrato).adicionarTabela(tabela);
        clientes.flush();
        auditar("tabela_frete", tabela.getId(), OperacaoAuditoria.CREATE, Map.of(), tabela.snapshot());
        return TabelaFreteView.de(tabela);
    }

    /** Edita vigência e substitui as regras (cadastro, edição e exclusão de regras, RF-04). */
    public TabelaFreteView atualizarTabela(Long idCliente, Long idContrato, Long idTabela, DadosTabela dados) {
        ClienteEmbarcador cliente = buscar(idCliente);
        TabelaFrete tabela = cliente.buscarContrato(idContrato).buscarTabela(idTabela);
        var antes = tabela.snapshot();
        tabela.atualizar(dados.nome(), dados.vigenciaInicio(), dados.vigenciaFim(), dados.ativa());
        tabela.substituirRegras(dados.regras());
        cliente.validarParaSalvar();
        clientes.flush();
        auditar("tabela_frete", idTabela, OperacaoAuditoria.UPDATE, antes, tabela.snapshot());
        return TabelaFreteView.de(tabela);
    }

    public void excluirTabela(Long idCliente, Long idContrato, Long idTabela) {
        ClienteEmbarcador cliente = buscar(idCliente);
        ContratoCliente contrato = cliente.buscarContrato(idContrato);
        var antes = contrato.buscarTabela(idTabela).snapshot();
        contrato.removerTabela(idTabela);
        cliente.validarParaSalvar();
        clientes.flush();
        auditar("tabela_frete", idTabela, OperacaoAuditoria.DELETE, antes, Map.of());
    }

    /** Usado no faturamento: calcula o frete com as tabelas vigentes do cliente. */
    @Transactional(readOnly = true)
    public ResultadoFrete calcularFrete(Long idCliente, String ufOrigem, String ufDestino, BigDecimal pesoKg,
            BigDecimal distanciaKm, BigDecimal valorMercadoria, LocalDate data) {
        LocalDate dataCalculo = data == null ? LocalDate.now(relogio) : data;
        EntradaFrete entrada = new EntradaFrete(ufOrigem, ufDestino, pesoKg, distanciaKm, valorMercadoria,
                dataCalculo);
        return CalculadoraDeFrete.calcular(buscar(idCliente).tabelasVigentes(dataCalculo), entrada);
    }

    private ClienteEmbarcador buscar(Long id) {
        return clientes.findById(id).orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado"));
    }

    private void validarCnpjLivre(String cnpj, Long idAtual) {
        String normalizado = cnpj.trim().toUpperCase(Locale.ROOT);
        boolean existe = idAtual == null ? clientes.existsByCnpj(normalizado)
                : clientes.existsByCnpjAndIdNot(normalizado, idAtual);
        if (existe) {
            throw new ConflitoException("CNPJ já cadastrado");
        }
    }

    private void validarNumeroLivre(String numero, Long idAtual) {
        boolean existe = idAtual == null ? contratos.existsByNumeroContrato(numero)
                : contratos.existsByNumeroContratoAndIdNot(numero, idAtual);
        if (existe) {
            throw new ConflitoException("Número de contrato já cadastrado");
        }
    }

    private void auditar(String entidade, Long id, OperacaoAuditoria operacao, Map<String, Object> antes,
            Map<String, Object> depois) {
        auditor.registrar(new RegistroAuditoria(entidade, id, operacao, antes, depois, null));
    }
}
