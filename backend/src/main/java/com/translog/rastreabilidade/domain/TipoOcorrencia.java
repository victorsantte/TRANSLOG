package com.translog.rastreabilidade.domain;

/** Tipos de ocorrência de entrega (RF-19) e o efeito de cada um sobre o pedido. */
public enum TipoOcorrencia {
    ENTREGUE(EfeitoNoPedido.ENTREGAR),
    AVARIA(EfeitoNoPedido.AVARIAR),
    ATRASO(EfeitoNoPedido.NENHUM),
    DEVOLUCAO(EfeitoNoPedido.DEVOLVER);

    public enum EfeitoNoPedido {
        ENTREGAR, AVARIAR, DEVOLVER, NENHUM
    }

    private final EfeitoNoPedido efeito;

    TipoOcorrencia(EfeitoNoPedido efeito) {
        this.efeito = efeito;
    }

    public EfeitoNoPedido efeito() {
        return efeito;
    }

    /** ENTREGUE, AVARIA e DEVOLUCAO encerram a carga; ATRASO só informa. */
    public boolean encerraCarga() {
        return efeito != EfeitoNoPedido.NENHUM;
    }
}
