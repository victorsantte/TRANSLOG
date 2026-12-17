package com.translog.wms.application;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.domain.RegraDeNegocioException;
import com.translog.wms.domain.Endereco;
import com.translog.wms.domain.Endereco.DadosEndereco;
import com.translog.wms.domain.Parte;
import com.translog.wms.domain.Parte.DadosParte;
import com.translog.wms.infrastructure.ConsultaMunicipios;
import com.translog.wms.infrastructure.EnderecoRepository;
import com.translog.wms.infrastructure.ParteRepository;

/** Cadastra endereços e partes recebidos inline nos pedidos e centros, reaproveitando registros idênticos. */
@Component
@Transactional
public class CadastroDeEnderecos {

    private final EnderecoRepository enderecos;
    private final ParteRepository partes;
    private final ConsultaMunicipios municipios;

    public CadastroDeEnderecos(EnderecoRepository enderecos, ParteRepository partes, ConsultaMunicipios municipios) {
        this.enderecos = enderecos;
        this.partes = partes;
        this.municipios = municipios;
    }

    public Endereco obter(DadosEndereco dados) {
        Endereco candidato = new Endereco(dados);
        if (!municipios.existe(candidato.getCodigoIbge())) {
            throw new RegraDeNegocioException("Município não encontrado para o código IBGE " + candidato.getCodigoIbge());
        }
        return enderecos.procurarIguais(candidato).stream().findFirst().orElseGet(() -> enderecos.save(candidato));
    }

    /** A parte é identificada pelo documento: somente os campos fiscais e contatos informados são atualizados. */
    public Parte obterParte(DadosParte dados) {
        String documento = Parte.documentoValido(dados.tipoPessoa(), dados.documento());
        return partes.findByDocumento(documento).map(parte -> {
            parte.atualizarContatos(dados);
            return parte;
        })
                .orElseGet(() -> partes.save(new Parte(dados, obter(dados.endereco()))));
    }
}
