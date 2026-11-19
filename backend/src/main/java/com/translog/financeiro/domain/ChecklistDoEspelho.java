package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Checklist de pendências do espelho fiscal (RF-22, RN-14). CIOT, vale-pedágio, partes, veículo, motorista e carga
 * bloqueiam a geração. Frete não calculado é só aviso.
 */
public final class ChecklistDoEspelho {

    public enum ItemChecklist {
        CIOT, VALE_PEDAGIO, PARTES, VEICULO, MOTORISTA, CARGA, FRETE
    }

    public enum Gravidade {
        BLOQUEANTE, AVISO
    }

    public record Pendencia(ItemChecklist item, String descricao, Gravidade gravidade) {
    }

    public record ParteParaChecklist(String papel, String documento, String nome, String cidade, String uf,
            String cep) {
    }

    /** {@code valorFrete} nulo significa frete não calculado (sem regra de precificação vigente). */
    public record PedidoParaChecklist(String numero, List<ParteParaChecklist> partes, BigDecimal pesoKg,
            BigDecimal valorMercadoria, BigDecimal valorFrete) {
    }

    public record DadosParaChecklist(boolean temCiot, boolean temValePedagio, String placaVeiculo,
            String nomeMotorista, List<PedidoParaChecklist> pedidos) {
    }

    public static List<Pendencia> avaliar(DadosParaChecklist dados) {
        List<Pendencia> pendencias = new ArrayList<>();
        if (!dados.temCiot()) {
            pendencias.add(pendencia(ItemChecklist.CIOT, "CIOT não registrado"));
        }
        if (!dados.temValePedagio()) {
            pendencias.add(pendencia(ItemChecklist.VALE_PEDAGIO, "Vale-pedágio não registrado"));
        }
        if (vazio(dados.placaVeiculo())) {
            pendencias.add(pendencia(ItemChecklist.VEICULO, "Veículo sem placa informada"));
        }
        if (vazio(dados.nomeMotorista())) {
            pendencias.add(pendencia(ItemChecklist.MOTORISTA, "Motorista sem nome informado"));
        }
        if (dados.pedidos().isEmpty()) {
            pendencias.add(pendencia(ItemChecklist.CARGA, "A viagem não tem pedidos"));
        }
        for (PedidoParaChecklist pedido : dados.pedidos()) {
            avaliarPedido(pedido, pendencias);
        }
        return pendencias;
    }

    private static void avaliarPedido(PedidoParaChecklist pedido, List<Pendencia> pendencias) {
        for (ParteParaChecklist parte : pedido.partes()) {
            List<String> faltas = new ArrayList<>();
            adicionarSeVazio(faltas, parte.documento(), "documento");
            adicionarSeVazio(faltas, parte.nome(), "nome");
            adicionarSeVazio(faltas, parte.cidade(), "cidade");
            adicionarSeVazio(faltas, parte.uf(), "UF");
            adicionarSeVazio(faltas, parte.cep(), "CEP");
            if (!faltas.isEmpty()) {
                pendencias.add(pendencia(ItemChecklist.PARTES, "Pedido " + pedido.numero() + ": "
                        + parte.papel() + " sem " + String.join(", ", faltas)));
            }
        }
        if (!positivo(pedido.pesoKg())) {
            pendencias.add(pendencia(ItemChecklist.CARGA, "Pedido " + pedido.numero() + ": peso não informado"));
        }
        if (!positivo(pedido.valorMercadoria())) {
            pendencias.add(pendencia(ItemChecklist.CARGA,
                    "Pedido " + pedido.numero() + ": valor da mercadoria não informado"));
        }
        if (!positivo(pedido.valorFrete())) {
            pendencias.add(pendencia(ItemChecklist.FRETE, "Pedido " + pedido.numero() + ": frete não calculado"));
        }
    }

    /** Pendência bloqueante impede a geração do espelho. Aviso (frete) não impede. */
    public static boolean bloqueia(List<Pendencia> pendencias) {
        for (Pendencia pendencia : pendencias) {
            if (pendencia.gravidade() == Gravidade.BLOQUEANTE) {
                return true;
            }
        }
        return false;
    }

    /** Texto de cada item bloqueante, na ordem do checklist. */
    public static String textoBloqueio(List<Pendencia> pendencias) {
        StringBuilder texto = new StringBuilder();
        for (Pendencia pendencia : pendencias) {
            if (pendencia.gravidade() != Gravidade.BLOQUEANTE) {
                continue;
            }
            if (!texto.isEmpty()) {
                texto.append("; ");
            }
            texto.append(pendencia.descricao());
        }
        return texto.toString();
    }

    private static Pendencia pendencia(ItemChecklist item, String descricao) {
        Gravidade gravidade = item == ItemChecklist.FRETE ? Gravidade.AVISO : Gravidade.BLOQUEANTE;
        return new Pendencia(item, descricao, gravidade);
    }

    private static void adicionarSeVazio(List<String> faltas, String valor, String campo) {
        if (vazio(valor)) {
            faltas.add(campo);
        }
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static boolean positivo(BigDecimal valor) {
        return valor != null && valor.signum() > 0;
    }

    private ChecklistDoEspelho() {
    }
}
