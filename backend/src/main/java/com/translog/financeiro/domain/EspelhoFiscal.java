package com.translog.financeiro.domain;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.ColumnTransformer;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.comum.domain.Validacoes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Espelho fiscal da viagem (RF-22): retrato dos dados que irão para os documentos, em JSON. Cada geração cria uma
 * versão nova e a anterior fica SUBSTITUIDA; versão com retorno fiscal completo (CONCLUIDO) não se substitui.
 */
@Entity
@Table(name = "espelho_fiscal")
public class EspelhoFiscal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_espelho_fiscal")
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "id_viagem", nullable = false, updatable = false)
    private Long idViagem;

    @Column(name = "versao", nullable = false, updatable = false)
    private long versao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusEspelho status = StatusEspelho.GERADO;

    @Column(name = "dados", nullable = false, updatable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String dados;

    @Column(name = "data_geracao", nullable = false, updatable = false)
    private Instant dataGeracao;

    @Column(name = "id_arquivo_pdf")
    private Long idArquivoPdf;

    @Column(name = "id_usuario_geracao", nullable = false, updatable = false)
    private Long idUsuarioGeracao;

    protected EspelhoFiscal() {
    }

    public EspelhoFiscal(Long idViagem, long versao, String dadosJson, Long idUsuario, Instant agora) {
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        if (versao < 1) {
            throw new RegraDeNegocioException("A versão do espelho começa em 1");
        }
        this.versao = versao;
        this.dados = Validacoes.texto(dadosJson, "Dados do espelho");
        this.idUsuarioGeracao = Validacoes.obrigatorio(idUsuario, "Usuário");
        this.dataGeracao = agora;
    }

    public boolean vigente() {
        return status != StatusEspelho.SUBSTITUIDO && status != StatusEspelho.CANCELADO;
    }

    /** A nova versão substitui esta; CONCLUIDO (fiscal completo) não pode ser substituído. */
    public void substituir() {
        if (!vigente()) {
            throw new RegraDeNegocioException("O espelho versão " + versao + " já está " + status);
        }
        if (status == StatusEspelho.CONCLUIDO) {
            throw new RegraDeNegocioException("O espelho versão " + versao
                    + " está CONCLUIDO (retorno fiscal completo) e não pode ser substituído");
        }
        this.status = StatusEspelho.SUBSTITUIDO;
    }

    /** O dicionário prevê CANCELADO. A viagem PLANEJADA cancelada encerra o espelho vigente. */
    public void cancelar() {
        if (!vigente()) {
            throw new RegraDeNegocioException("O espelho versão " + versao + " já está " + status);
        }
        this.status = StatusEspelho.CANCELADO;
    }

    /** Aplica o retorno fiscal apurado dos documentos; espelho substituído ou cancelado não muda. */
    public void aplicarRetorno(StatusEspelho apurado) {
        if (!vigente()) {
            return;
        }
        if (apurado != StatusEspelho.GERADO && apurado != StatusEspelho.RETORNO_PARCIAL
                && apurado != StatusEspelho.CONCLUIDO) {
            throw new RegraDeNegocioException("Status de retorno inválido: " + apurado);
        }
        this.status = apurado;
    }

    public void anexarPdf(Long idArquivo) {
        this.idArquivoPdf = Validacoes.obrigatorio(idArquivo, "Arquivo PDF");
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> retrato = new LinkedHashMap<>();
        retrato.put("id_espelho_fiscal", id);
        retrato.put("id_viagem", idViagem);
        retrato.put("versao", versao);
        retrato.put("status", status.name());
        return retrato;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public long getVersao() {
        return versao;
    }

    public StatusEspelho getStatus() {
        return status;
    }

    public String getDados() {
        return dados;
    }

    public Instant getDataGeracao() {
        return dataGeracao;
    }

    public Long getIdArquivoPdf() {
        return idArquivoPdf;
    }

    public Long getIdUsuarioGeracao() {
        return idUsuarioGeracao;
    }
}
