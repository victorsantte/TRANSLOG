package com.translog.financeiro.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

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

/** CIOT da viagem (RF-24), registrado manualmente; um por viagem. Encerra junto com a viagem. */
@Entity
@Table(name = "ciot")
public class Ciot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ciot")
    private Long id;

    @Column(name = "id_viagem", nullable = false, updatable = false)
    private Long idViagem;

    @Column(name = "numero", nullable = false, updatable = false)
    private String numero;

    @Column(name = "valor", nullable = false, updatable = false)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private StatusCiot status = StatusCiot.ATIVO;

    protected Ciot() {
    }

    public Ciot(Long idViagem, String numero, BigDecimal valor) {
        this.idViagem = Validacoes.obrigatorio(idViagem, "Viagem");
        this.numero = Numeros.numeroDeAte20(numero, "Número do CIOT");
        this.valor = Validacoes.naoNegativo(valor, "Valor do CIOT").setScale(2, RoundingMode.HALF_UP);
    }

    /** Devolve se encerrou agora (já encerrado não muda). */
    public boolean encerrar() {
        if (status == StatusCiot.ENCERRADO) {
            return false;
        }
        this.status = StatusCiot.ENCERRADO;
        return true;
    }

    public Long getId() {
        return id;
    }

    public Long getIdViagem() {
        return idViagem;
    }

    public String getNumero() {
        return numero;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public StatusCiot getStatus() {
        return status;
    }

    /** Validação comum aos números de CIOT e de vale-pedágio (VARCHAR(20)). */
    static final class Numeros {

        static String numeroDeAte20(String numero, String campo) {
            String texto = Validacoes.texto(numero, campo);
            if (texto.length() > 20) {
                throw new RegraDeNegocioException(campo + " excede 20 caracteres");
            }
            return texto;
        }

        private Numeros() {
        }
    }
}
