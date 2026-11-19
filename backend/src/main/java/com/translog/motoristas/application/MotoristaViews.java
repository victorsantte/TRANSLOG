package com.translog.motoristas.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.translog.motoristas.domain.CategoriaCnh;
import com.translog.motoristas.domain.DocumentoMotorista;
import com.translog.motoristas.domain.EscalaDescanso;
import com.translog.motoristas.domain.Motorista;
import com.translog.motoristas.domain.RegistroJornada;
import com.translog.motoristas.domain.RegraJornada;
import com.translog.motoristas.domain.SituacaoDocumentoMotorista;
import com.translog.motoristas.domain.SituacaoJornada;
import com.translog.motoristas.domain.StatusMotorista;
import com.translog.motoristas.domain.TipoDocumentoMotorista;
import com.translog.motoristas.domain.TipoRegistroJornada;
import com.translog.motoristas.domain.TipoVinculo;

/** Visões de leitura do contexto de motoristas. Motorista é identificado pelo public_id. */
public final class MotoristaViews {

    public record RegraJornadaView(Long id, String nome, BigDecimal limiteHorasDirecaoDia,
            BigDecimal limiteHorasJornadaDia, BigDecimal descansoMinimoHoras, LocalDate vigenciaInicio,
            boolean ativa) {
        static RegraJornadaView de(RegraJornada r) {
            return new RegraJornadaView(r.getId(), r.getNome(), r.getLimiteHorasDirecaoDia(),
                    r.getLimiteHorasJornadaDia(), r.getDescansoMinimoHoras(), r.getVigenciaInicio(), r.isAtiva());
        }
    }

    /** Resumo sem dados pessoais nem de CNH, usado nas listas de seleção. */
    public record MotoristaResumo(UUID id, String nome, TipoVinculo tipoVinculo, StatusMotorista status,
            boolean ativo) {
        static MotoristaResumo de(Motorista m) {
            return new MotoristaResumo(m.getPublicId(), m.getNome(), m.getTipoVinculo(), m.getStatus(),
                    m.isAtivo());
        }
    }

    /** Ficha do motorista; os documentos (CNH) têm endpoint próprio, restrito a perfis autorizados. */
    public record MotoristaView(UUID id, String nome, String cpf, String telefone, String email,
            TipoVinculo tipoVinculo, String empresaTerceirizada, StatusMotorista status, String motivoInaptidao,
            boolean ativo, Instant dataCadastro, Long idUsuario, RegraJornadaView regraJornada, long version) {
        static MotoristaView de(Motorista m) {
            return new MotoristaView(m.getPublicId(), m.getNome(), m.getCpf(), m.getTelefone(), m.getEmail(),
                    m.getTipoVinculo(), m.getEmpresaTerceirizada(), m.getStatus(), m.getMotivoInaptidao(),
                    m.isAtivo(), m.getDataCadastro(), m.getIdUsuario(), RegraJornadaView.de(m.getRegraJornada()),
                    m.getVersion());
        }
    }

    public record DocumentoMotoristaView(Long id, TipoDocumentoMotorista tipo, String numero, CategoriaCnh categoria,
            LocalDate dataEmissao, LocalDate dataValidade, SituacaoDocumentoMotorista situacao) {
        static DocumentoMotoristaView de(DocumentoMotorista d) {
            return new DocumentoMotoristaView(d.getId(), d.getTipo(), d.getNumero(), d.getCategoria(),
                    d.getDataEmissao(), d.getDataValidade(), d.getSituacao());
        }
    }

    public record RegistroJornadaView(Long id, TipoRegistroJornada tipoRegistro, Instant dataInicio,
            Instant dataFim, BigDecimal horasDirigidas) {
        static RegistroJornadaView de(RegistroJornada r) {
            return new RegistroJornadaView(r.getId(), r.getTipoRegistro(), r.getDataInicio(), r.getDataFim(),
                    r.getHorasDirigidas());
        }
    }

    public record EscalaDescansoView(Long id, Instant dataInicioDescanso, Instant dataFimDescanso,
            BigDecimal horasDescansoCumpridas, boolean liberado) {
        static EscalaDescansoView de(EscalaDescanso e) {
            return new EscalaDescansoView(e.getId(), e.getDataInicioDescanso(), e.getDataFimDescanso(),
                    e.getHorasDescansoCumpridas(), e.isLiberado());
        }
    }

    public record SituacaoJornadaView(BigDecimal horasDirigidas, BigDecimal horasJornada,
            BigDecimal limiteHorasDirecao, BigDecimal limiteHorasJornada, BigDecimal descansoRestanteHoras,
            boolean direcaoExcedida, boolean jornadaExcedida, boolean emDescanso) {
        static SituacaoJornadaView de(SituacaoJornada s) {
            return new SituacaoJornadaView(s.horasDirigidas(), s.horasJornada(), s.limiteHorasDirecao(),
                    s.limiteHorasJornada(), s.descansoRestanteHoras(), s.direcaoExcedida(), s.jornadaExcedida(),
                    s.emDescanso());
        }
    }

    public record ResultadoRotina(int documentosAtualizados) {
    }

    private MotoristaViews() {
    }
}
