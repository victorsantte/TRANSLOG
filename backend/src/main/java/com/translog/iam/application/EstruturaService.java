package com.translog.iam.application;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.translog.comum.application.Auditor;
import com.translog.comum.domain.*;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;

@Service
@Transactional
public class EstruturaService {
    public record DadosSetor(@NotBlank @Size(max=60) String nome,
            @NotBlank @Size(max=150) String descricao) {}

    public record DadosUnidade(@NotBlank @Size(max=100) String nome,
            @NotNull @Pattern(regexp="MATRIZ|FILIAL") String tipo,
            @NotNull @Pattern(regexp="[0-9A-Z]{12}[0-9]{2}") String cnpj,
            @NotBlank @Size(max=150) String razaoSocial, @Size(max=20) String inscricaoEstadual, @Size(max=8) String rntrc,
            @NotBlank @Size(max=150) String logradouro, @NotBlank @Size(max=10) String numero,
            @Size(max=60) String complemento, @NotBlank @Size(max=80) String bairro,
            @NotNull @Pattern(regexp="[0-9]{7}") String codigoIbge,
            @NotNull @Pattern(regexp="[0-9]{8}") String cep,
            @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude) {}

    private static final String UNIDADES = """
        select e.id_estabelecimento as id, e.nome, e.tipo, e.cnpj, e.ativo, e.inscricao_estadual as "inscricaoEstadual", t.rntrc,
               t.razao_social as "razaoSocial", a.logradouro, a.numero, a.complemento,
               a.bairro, a.cidade, a.uf, a.cep, a.codigo_ibge as "codigoIbge", a.latitude, a.longitude
        from estabelecimento e join transportadora t using(id_transportadora)
        join endereco a using(id_endereco)
        """;
    private final JdbcTemplate db;
    private final Auditor auditor;

    public EstruturaService(JdbcTemplate db, Auditor auditor) {
        this.db = db;
        this.auditor = auditor;
    }

    private Map<String,Object> buscar(String sql, Long id) {
        return db.queryForList(sql, id).stream().findFirst()
                .orElseThrow(() -> new NaoEncontradoException("Cadastro não encontrado"));
    }

    private void registrar(String entidade, Long id, Map<String,Object> antes, Map<String,Object> depois) {
        var op = antes == null ? OperacaoAuditoria.CREATE :
                depois == null ? OperacaoAuditoria.DELETE : OperacaoAuditoria.UPDATE;
        auditor.registrar(new RegistroAuditoria(entidade, id, op, antes, depois, null));
    }

    private Map<String,Object> setorAtual(Long id) {
        return buscar("select id_setor as id,nome,descricao from setor where id_setor=? for update", id);
    }

    public Map<String,Object> setor(Long id, DadosSetor d) {
        var antes = id == null ? null : setorAtual(id);
        if (id == null) {
            id = db.queryForObject("insert into setor(nome,descricao) values (?,?) returning id_setor",
                    Long.class, d.nome().strip(), d.descricao().strip());
        } else {
            db.update("update setor set nome=?,descricao=? where id_setor=?", d.nome().strip(), d.descricao().strip(), id);
        }
        var novo = setorAtual(id);
        registrar("setor", id, antes, novo);
        return novo;
    }

    public void excluirSetor(Long id) {
        var antes = setorAtual(id);
        if (existe("select 1 from usuario where id_setor=?", id))
            throw new ConflitoException("Setor vinculado a usuários");
        db.update("delete from setor where id_setor=?", id);
        registrar("setor", id, antes, null);
    }

    private boolean existe(String sql, Object param) {
        return !db.queryForList(sql, param).isEmpty();
    }

    @Transactional(readOnly=true)
    public List<Map<String,Object>> listar() {
        return db.queryForList(UNIDADES + " order by e.nome");
    }

    private Map<String,Object> atual(Long id) {
        return buscar(UNIDADES + " where e.id_estabelecimento=? for update of e", id);
    }

    public Map<String,Object> unidade(Long id, DadosUnidade d) {
        String raiz = d.cnpj().substring(0,8);
        boolean matriz = d.tipo().equals("MATRIZ");
        if (matriz && id == null) {
            db.update("insert into transportadora(razao_social,cnpj_raiz) values (?,?) on conflict(cnpj_raiz) do nothing",
                    d.razaoSocial().strip(), raiz);
        }
        var empresa = db.queryForList("select * from transportadora where cnpj_raiz=? for update", raiz)
                .stream().findFirst().orElseThrow(() -> new ConflitoException("Cadastre primeiro a matriz dessa raiz de CNPJ"));
        Long empresaId = (Long) empresa.get("id_transportadora");
        var antes = id == null ? null : atual(id);
        if (antes != null && (!d.tipo().equals(antes.get("tipo")) || !d.cnpj().equals(antes.get("cnpj"))))
            throw new ConflitoException("Tipo e CNPJ identificam a unidade e não podem mudar");
        boolean temMatriz = existe("select 1 from estabelecimento where tipo='MATRIZ' and id_transportadora=?", empresaId);
        if (id == null && matriz == temMatriz)
            throw new ConflitoException(matriz ? "Já existe matriz para esta empresa" : "Cadastre a matriz primeiro");
        if (matriz)
            db.update("update transportadora set razao_social=? where id_transportadora=?", d.razaoSocial().strip(), empresaId);
        else if (!empresa.get("razao_social").equals(d.razaoSocial().strip()))
            throw new ConflitoException("Informe a razão social da matriz");
        var municipio = db.queryForList("select nome,uf from municipio where codigo_ibge=?", d.codigoIbge())
                .stream().findFirst().orElseThrow(() -> new RegraDeNegocioException("Código IBGE não encontrado"));
        Long endereco = db.queryForObject("""
            insert into endereco(logradouro,numero,complemento,bairro,cidade,uf,cep,codigo_ibge,latitude,longitude)
            values (?,?,?,?,?,?,?,?,?,?) returning id_endereco
            """, Long.class, d.logradouro().strip(), d.numero().strip(), d.complemento()==null?"":d.complemento(),
                d.bairro().strip(), municipio.get("nome"), municipio.get("uf"), d.cep(), d.codigoIbge(), d.latitude(), d.longitude());
        if (id == null) {
            id = db.queryForObject("""
                insert into estabelecimento(id_transportadora,tipo,nome,cnpj,id_endereco)
                values (?,?,?,?,?) returning id_estabelecimento
                """, Long.class, empresaId, d.tipo(), d.nome().strip(), d.cnpj(), endereco);
        } else {
            db.update("update estabelecimento set nome=?,id_endereco=? where id_estabelecimento=?", d.nome().strip(), endereco, id);
        }
        if (d.inscricaoEstadual() != null)
            db.update("update estabelecimento set inscricao_estadual=nullif(?, '') where id_estabelecimento=?",
                    d.inscricaoEstadual().strip(), id);
        if (matriz && d.rntrc() != null)
            db.update("update transportadora set rntrc=nullif(?, '') where id_transportadora=?",
                    d.rntrc().strip(), empresaId);
        var novo = atual(id);
        registrar("estabelecimento", id, antes, novo);
        return novo;
    }

    public void excluirUnidade(Long id) {
        db.queryForList("select t.id_transportadora from transportadora t join estabelecimento e using(id_transportadora) where e.id_estabelecimento=? for update of t", id);
        var antes = atual(id);
        if ("MATRIZ".equals(antes.get("tipo")) && existe("""
                select 1 from estabelecimento where tipo='FILIAL' and id_transportadora=
                (select id_transportadora from estabelecimento where id_estabelecimento=?)
                """, id)) throw new ConflitoException("A matriz possui filiais");
        if (existe("select 1 from usuario_estabelecimento where id_estabelecimento=?",id)
                || existe("select 1 from centro_distribuicao where id_estabelecimento=?",id))
            throw new ConflitoException("Unidade vinculada a usuários ou centros de distribuição");
        db.update("delete from estabelecimento where id_estabelecimento=?", id);
        registrar("estabelecimento",id,antes,null);
    }
}
