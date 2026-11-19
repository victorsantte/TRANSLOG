package com.translog.wms.application;

import com.translog.comum.domain.Localizacao;

/** Interface do WMS para viagens: ponto de partida do roteiro e disponibilidade do CD. */
public interface CentrosParaViagem {

    /** Localização do endereço do CD; inexistente: 404. */
    Localizacao localizacaoDoCd(Long idCd);

    /** Exige o CD ativo: inexistente 404, inativo 422. */
    void exigirAtivo(Long idCd);
}
