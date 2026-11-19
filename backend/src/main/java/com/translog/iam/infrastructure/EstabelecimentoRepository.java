package com.translog.iam.infrastructure;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.translog.iam.domain.Estabelecimento;

public interface EstabelecimentoRepository extends JpaRepository<Estabelecimento, Long> {

    @Query(value = "select e from Usuario u join u.estabelecimentos e where u.id = :idUsuario order by e.nome",
            countQuery = "select count(e) from Usuario u join u.estabelecimentos e where u.id = :idUsuario")
    Page<Estabelecimento> findDoUsuario(@Param("idUsuario") Long idUsuario, Pageable pageable);
}
