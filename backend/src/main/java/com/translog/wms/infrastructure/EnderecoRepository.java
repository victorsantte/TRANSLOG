package com.translog.wms.infrastructure;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.wms.domain.Endereco;

public interface EnderecoRepository extends JpaRepository<Endereco, Long> {

    /** Endereços idênticos ao candidato (mesmos campos e coordenadas), para reaproveitar o registro. */
    @Query("""
            select e from Endereco e where e.logradouro = :#{#c.logradouro} and e.numero = :#{#c.numero}
            and e.complemento = :#{#c.complemento} and e.bairro = :#{#c.bairro} and e.cidade = :#{#c.cidade}
            and e.uf = :#{#c.uf} and e.cep = :#{#c.cep} and e.latitude = :#{#c.latitude}
            and e.longitude = :#{#c.longitude} and e.codigoIbge = :#{#c.codigoIbge} order by e.id
            """)
    List<Endereco> procurarIguais(@Param("c") Endereco candidato);
}
