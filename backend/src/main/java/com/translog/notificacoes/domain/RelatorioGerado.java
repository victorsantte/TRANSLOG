package com.translog.notificacoes.domain;

import java.time.Instant;

import org.hibernate.annotations.ColumnTransformer;

import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "relatorio_gerado")
public class RelatorioGerado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_relatorio")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_relatorio", nullable = false, updatable = false)
    private TipoRelatorio tipoRelatorio;

    @Enumerated(EnumType.STRING)
    @Column(name = "formato", nullable = false, updatable = false)
    private FormatoRelatorio formato;

    @Column(name = "parametros", nullable = false, updatable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String parametros;

    @Column(name = "id_arquivo", nullable = false, updatable = false)
    private Long idArquivo;

    @Column(name = "data_geracao", nullable = false, updatable = false)
    private Instant dataGeracao;

    @Column(name = "id_usuario", nullable = false, updatable = false)
    private Long idUsuario;

    protected RelatorioGerado() {
    }

    public RelatorioGerado(TipoRelatorio tipo, FormatoRelatorio formato, String parametrosJson, Long idArquivo,
            Long idUsuario, Instant agora) {
        this.tipoRelatorio = Validacoes.obrigatorio(tipo, "Tipo do relatório");
        this.formato = Validacoes.obrigatorio(formato, "Formato");
        this.parametros = Validacoes.texto(parametrosJson, "Parâmetros");
        this.idArquivo = Validacoes.obrigatorio(idArquivo, "Arquivo");
        this.idUsuario = Validacoes.obrigatorio(idUsuario, "Usuário");
        this.dataGeracao = agora;
    }

    public Long getId() {
        return id;
    }

    public TipoRelatorio getTipoRelatorio() {
        return tipoRelatorio;
    }

    public FormatoRelatorio getFormato() {
        return formato;
    }

    public String getParametros() {
        return parametros;
    }

    public Long getIdArquivo() {
        return idArquivo;
    }

    public Instant getDataGeracao() {
        return dataGeracao;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }
}
