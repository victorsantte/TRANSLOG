package com.translog.motoristas.domain;

/** Dados cadastrais do motorista. O CPF é normalizado para 11 dígitos. */
public record DadosMotorista(String nome, String cpf, String telefone, String email, TipoVinculo tipoVinculo,
        String empresaTerceirizada) {

    public DadosMotorista {
        cpf = Cpf.normalizar(cpf);
    }
}
