package com.translog.notificacoes.domain;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Decide se um evento vira notificação e para quais perfis (RF-26). A mesma origem não gera de novo
 * (consumidor idempotente). Estoque de peça usa o tipo OUTRO e os perfis da regra de manutenção, porque
 * regra_notificacao não tem um tipo próprio de estoque.
 */
public final class GeracaoDeNotificacao {

    public record Regra(TipoEventoNotificacao tipo, long idPerfil, int antecedenciaDias, boolean ativa) {
    }

    public record Rascunho(TipoEventoNotificacao tipo, Severidade severidade, List<Long> idsPerfis) {
    }

    public static Optional<Rascunho> gerar(TipoEventoNotificacao tipo, List<Regra> regras, boolean jaExiste) {
        if (jaExiste) {
            return Optional.empty();
        }
        TipoEventoNotificacao tipoDaRegra = tipo == TipoEventoNotificacao.OUTRO
                ? TipoEventoNotificacao.MANUTENCAO_PENDENTE : tipo;
        Set<Long> perfis = new LinkedHashSet<>();
        for (Regra regra : regras) {
            if (regra.ativa() && regra.tipo() == tipoDaRegra) {
                perfis.add(regra.idPerfil());
            }
        }
        if (perfis.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Rascunho(tipo, severidadeDe(tipo), List.copyOf(perfis)));
    }

    /**
     * Origem do alerta de documento. O vencimento entra na chave: o documento do veículo é a mesma linha com nova
     * data, então a renovação volta a alertar; o mesmo prazo não gera outro alerta.
     */
    public static String origemDoDocumento(String entidade, LocalDate vencimento) {
        return entidade + "#" + vencimento;
    }

    /** Documento entra no alerta diário se já venceu ou vence dentro da antecedência de alguma regra ativa. */
    public static boolean documentoNoPrazoDeAviso(LocalDate vencimento, LocalDate hoje, List<Regra> regras) {
        for (Regra regra : regras) {
            if (regra.ativa() && regra.tipo() == TipoEventoNotificacao.DOCUMENTO_VENCIDO
                    && !vencimento.isAfter(hoje.plusDays(regra.antecedenciaDias()))) {
                return true;
            }
        }
        return false;
    }

    public static Severidade severidadeDe(TipoEventoNotificacao tipo) {
        return switch (tipo) {
            case DESVIO_ROTA -> Severidade.CRITICO;
            case DOCUMENTO_VENCIDO, SLA_EM_RISCO, MANUTENCAO_PENDENTE -> Severidade.ALERTA;
            case OUTRO -> Severidade.INFO;
        };
    }

    private GeracaoDeNotificacao() {
    }
}
