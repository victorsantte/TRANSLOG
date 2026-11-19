package com.translog.financeiro.domain;

public enum TipoDocumentoFiscal {
    NFE("55", "NF-e", false),
    CTE("57", "CT-e", true),
    MDFE("58", "MDF-e", true);

    private final String modelo;
    private final String rotulo;
    private final boolean exigeXml;

    TipoDocumentoFiscal(String modelo, String rotulo, boolean exigeXml) {
        this.modelo = modelo;
        this.rotulo = rotulo;
        this.exigeXml = exigeXml;
    }

    public String modelo() {
        return modelo;
    }

    public String rotulo() {
        return rotulo;
    }

    /** RF-23: o XML é obrigatório para CT-e e MDF-e. */
    public boolean exigeXml() {
        return exigeXml;
    }
}
