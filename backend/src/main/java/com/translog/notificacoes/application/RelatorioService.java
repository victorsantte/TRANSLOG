package com.translog.notificacoes.application;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.ArmazenamentoArquivos;
import com.translog.comum.domain.Arquivo;
import com.translog.comum.domain.NaoEncontradoException;
import com.translog.comum.infrastructure.ArquivoRepository;
import com.translog.notificacoes.application.DadosDoDashboard.Periodo;
import com.translog.notificacoes.domain.AcessoAosRelatorios;
import com.translog.notificacoes.domain.FormatoRelatorio;
import com.translog.notificacoes.domain.RelatorioGerado;
import com.translog.notificacoes.domain.TipoRelatorio;
import com.translog.notificacoes.infrastructure.ArquivoTabular;
import com.translog.notificacoes.infrastructure.RelatorioGeradoRepository;

@Service
@Transactional
public class RelatorioService {

    public record PedidoRelatorio(TipoRelatorio tipo, FormatoRelatorio formato, LocalDate de, LocalDate ate) {
    }

    public record RelatorioView(Long id, TipoRelatorio tipo, FormatoRelatorio formato, UUID arquivoId) {
    }

    private final DadosDoDashboard dados;
    private final ArmazenamentoArquivos arquivos;
    private final RelatorioGeradoRepository relatorios;
    private final ArquivoRepository arquivosRepo;
    private final Clock relogio;

    public RelatorioService(DadosDoDashboard dados, ArmazenamentoArquivos arquivos, RelatorioGeradoRepository relatorios,
            ArquivoRepository arquivosRepo, Clock relogio) {
        this.dados = dados;
        this.arquivos = arquivos;
        this.relatorios = relatorios;
        this.arquivosRepo = arquivosRepo;
        this.relogio = relogio;
    }

    public RelatorioView gerar(PedidoRelatorio pedido, Long idUsuario, boolean operacional, boolean financeiro) {
        AcessoAosRelatorios.exigir(pedido.tipo(), operacional, financeiro);
        LocalDate de = pedido.de();
        LocalDate ate = pedido.ate() == null ? de : pedido.ate();
        var linhas = dados.linhas(pedido.tipo().name(), new Periodo(de, ate));
        byte[] conteudo = ArquivoTabular.gerar(pedido.formato(), "Relatorio " + pedido.tipo(), linhas);
        String nome = "relatorio-" + pedido.tipo().name().toLowerCase() + "."
                + pedido.formato().name().toLowerCase();
        Arquivo arquivo = arquivos.armazenar(new ByteArrayInputStream(conteudo), nome,
                ArquivoTabular.mime(pedido.formato()), idUsuario);
        String parametros = "{\"de\":\"" + de + "\",\"ate\":\"" + ate + "\"}";
        RelatorioGerado salvo = relatorios.saveAndFlush(new RelatorioGerado(pedido.tipo(), pedido.formato(),
                parametros, arquivo.getId(), idUsuario, relogio.instant()));
        return new RelatorioView(salvo.getId(), salvo.getTipoRelatorio(), salvo.getFormato(), arquivo.getPublicId());
    }

    public record ArquivoParaDownload(FormatoRelatorio formato, TipoRelatorio tipo, InputStream conteudo) {
    }

    public ArquivoParaDownload abrir(Long id, Long idUsuario, boolean operacional, boolean financeiro) {
        RelatorioGerado relatorio = relatorios.findByIdAndIdUsuario(id, idUsuario)
                .orElseThrow(() -> new NaoEncontradoException("Relatório não encontrado"));
        AcessoAosRelatorios.exigir(relatorio.getTipoRelatorio(), operacional, financeiro);
        Arquivo arquivo = arquivosRepo.findById(relatorio.getIdArquivo())
                .orElseThrow(() -> new NaoEncontradoException("Arquivo não encontrado"));
        return new ArquivoParaDownload(relatorio.getFormato(), relatorio.getTipoRelatorio(),
                arquivos.abrir(arquivo.getPublicId()));
    }
}
