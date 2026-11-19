package com.translog.iam.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.ResultActions;

import com.translog.testes.IntegracaoBase;

import tools.jackson.databind.JsonNode;

class IamIntegracaoTest extends IntegracaoBase {

    @Autowired
    private JdbcClient jdbc;

    private long criarEstabelecimento(String cnpj, String nome) {
        long endereco = jdbc.sql("""
                INSERT INTO endereco (logradouro, numero, complemento, bairro, cidade, uf, cep, latitude, longitude,
                                      codigo_ibge)
                VALUES ('Rua A', '1', '-', 'Centro', 'Cidade', 'SP', '01001000', 0, 0,
                        (SELECT min(codigo_ibge) FROM municipio)) RETURNING id_endereco
                """).query(Long.class).single();
        long transportadora = jdbc.sql("""
                INSERT INTO transportadora (razao_social, cnpj_raiz)
                VALUES ('TransLog', :raiz) ON CONFLICT (cnpj_raiz) DO UPDATE SET ativa = TRUE
                RETURNING id_transportadora
                """).param("raiz", cnpj.substring(0, 8)).query(Long.class).single();
        return jdbc.sql("""
                INSERT INTO estabelecimento (id_transportadora, tipo, nome, cnpj, id_endereco)
                VALUES (:t, 'FILIAL', :nome, :cnpj, :e) RETURNING id_estabelecimento
                """).param("t", transportadora).param("nome", nome).param("cnpj", cnpj).param("e", endereco)
                .query(Long.class).single();
    }

    @Test
    void semCredencialRetorna401ComProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
        enviar(get("/api/v1/usuarios"), "token.invalido.aqui", null).andExpect(status().isUnauthorized());
    }

    @Test
    void loginValidoDevolveJwtEInvalidoRetorna401() throws Exception {
        String corpo = enviar(post("/api/v1/auth/login"), null,
                Map.of("email", "ADMIN@translog.test", "senha", "Admin@12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.perfil").value("Administração"))
                .andReturn().getResponse().getContentAsString();
        assertThat(ler(corpo).get("permissoes").toString()).contains("USUARIO_GERENCIAR", "AUDITORIA_CONSULTAR");

        enviar(post("/api/v1/auth/login"), null, Map.of("email", "admin@translog.test", "senha", "errada!!"))
                .andExpect(status().isUnauthorized());
        enviar(post("/api/v1/auth/login"), null, Map.of("email", "ninguem@translog.test", "senha", SENHA))
                .andExpect(status().isUnauthorized());
        enviar(post("/api/v1/auth/login"), null, Map.of("email", "invalido", "senha", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.email").exists());
    }

    @Test
    void permissoesDoPerfilControlamOAcessoE403SemPermissao() throws Exception {
        criarUsuario("fin@translog.test", "Financeiro", List.of());
        criarUsuario("dir@translog.test", "Diretoria", List.of());
        String financeiro = login("fin@translog.test", SENHA);
        String diretoria = login("dir@translog.test", SENHA);

        enviar(get("/api/v1/usuarios"), financeiro, null).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        enviar(post("/api/v1/usuarios"), financeiro, Map.of("nome", "X", "email", "x@translog.test", "telefone", "1",
                "senha", SENHA, "idPerfil", 1, "idSetor", 1)).andExpect(status().isForbidden());
        enviar(get("/api/v1/usuarios"), tokenAdmin(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray()).andExpect(jsonPath("$.page.totalElements").exists());

        String conta = enviar(get("/api/v1/me"), diretoria, null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(ler(conta).get("permissoes").toString()).contains("FATURAMENTO_EMITIR", "AUDITORIA_CONSULTAR");
    }

    @Test
    void usuarioInativadoNaoLogaENaoHaExclusao() throws Exception {
        long id = criarUsuario("inativo@translog.test", "Operacional", List.of());

        enviar(post("/api/v1/usuarios/" + id + "/inativar"), tokenAdmin(), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        enviar(post("/api/v1/usuarios/" + id + "/inativar"), tokenAdmin(), null)
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/auth/login"), null, Map.of("email", "inativo@translog.test", "senha", SENHA))
                .andExpect(status().isUnauthorized());
        enviar(delete("/api/v1/usuarios/" + id), tokenAdmin(), null).andExpect(status().isMethodNotAllowed());
        enviar(get("/api/v1/usuarios/" + id), tokenAdmin(), null).andExpect(status().isOk());

        enviar(post("/api/v1/usuarios"), tokenAdmin(), Map.of("nome", "Dup", "email", "inativo@translog.test",
                "telefone", "1", "senha", SENHA, "idPerfil", idPorNome("/api/v1/perfis", "Operacional"),
                "idSetor", idPorNome("/api/v1/setores", "Administração"))).andExpect(status().isConflict());
    }

    @Test
    void motoristaSoAcessaOsProprioDadosEUsuarioSoVeSeusEstabelecimentos() throws Exception {
        long vinculado = criarEstabelecimento("11222333000181", "Filial Vinculada");
        criarEstabelecimento("11222333000262", "Filial Alheia");
        long idMotorista = criarUsuario("motorista@translog.test", "Motorista", List.of(vinculado));
        String motorista = login("motorista@translog.test", SENHA);
        long idAdmin = ler(enviar(get("/api/v1/me"), tokenAdmin(), null).andReturn().getResponse().getContentAsString())
                .get("usuario").get("id").asLong();

        enviar(get("/api/v1/usuarios/" + idMotorista), motorista, null).andExpect(status().isOk());
        enviar(get("/api/v1/usuarios/" + idAdmin), motorista, null).andExpect(status().isForbidden());
        enviar(get("/api/v1/usuarios/" + idMotorista), tokenAdmin(), null).andExpect(status().isOk());

        enviar(get("/api/v1/estabelecimentos"), motorista, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Filial Vinculada"));
        enviar(get("/api/v1/estabelecimentos"), tokenAdmin(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void usuarioAlteraSeusDadosEARecuperaASenhaComCodigoDeUsoUnico() throws Exception {
        criarUsuario("conta@translog.test", "Gestão", List.of());
        String token = login("conta@translog.test", SENHA);

        enviar(put("/api/v1/me/contato"), token, Map.of("email", "Novo.Conta@translog.test", "telefone", "11888880000"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("novo.conta@translog.test"));
        enviar(put("/api/v1/me/senha"), token, Map.of("senhaAtual", "errada123", "novaSenha", "OutraSenha@1"))
                .andExpect(status().isUnprocessableEntity());
        enviar(put("/api/v1/me/senha"), token, Map.of("senhaAtual", SENHA, "novaSenha", "OutraSenha@1"))
                .andExpect(status().isNoContent());
        login("novo.conta@translog.test", "OutraSenha@1");

        String email = "novo.conta@translog.test";
        enviar(post("/api/v1/auth/senha/solicitar-redefinicao"), null, Map.of("email", email))
                .andExpect(status().isAccepted());
        enviar(post("/api/v1/auth/senha/solicitar-redefinicao"), null, Map.of("email", "desconhecido@translog.test"))
                .andExpect(status().isAccepted());
        String codigo = CapturaDeCodigo.CODIGOS.get(email);
        assertThat(codigo).isNotBlank();
        assertThat(CapturaDeCodigo.CODIGOS).doesNotContainKey("desconhecido@translog.test");
        assertThat(jdbc.sql("SELECT codigo_hash FROM token_redefinicao_senha").query(String.class).list())
                .doesNotContain(codigo);

        enviar(post("/api/v1/auth/senha/redefinir"), null,
                Map.of("email", email, "codigo", "CODIGO00", "novaSenha", "SenhaNova@123"))
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/v1/auth/senha/redefinir"), null,
                Map.of("email", email, "codigo", codigo, "novaSenha", "SenhaNova@123"))
                .andExpect(status().isNoContent());
        login(email, "SenhaNova@123");
        enviar(post("/api/v1/auth/senha/redefinir"), null,
                Map.of("email", email, "codigo", codigo, "novaSenha", "SenhaNova@456"))
                .andExpect(status().isUnprocessableEntity());

        enviar(post("/api/v1/auth/senha/solicitar-redefinicao"), null, Map.of("email", email));
        jdbc.sql("UPDATE token_redefinicao_senha SET data_expiracao = now() - interval '1 minute' WHERE NOT utilizado")
                .update();
        enviar(post("/api/v1/auth/senha/redefinir"), null,
                Map.of("email", email, "codigo", CapturaDeCodigo.CODIGOS.get(email), "novaSenha", "SenhaNova@789"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Código expirado"));
    }

    @Test
    void auditoriaRegistraSemDadosSensiveisESoPermiteLeitura() throws Exception {
        long id = criarUsuario("auditado@translog.test", "Operacional", List.of());
        criarUsuario("semauditoria@translog.test", "Financeiro", List.of());
        String financeiro = login("semauditoria@translog.test", SENHA);

        String resposta = enviar(get("/api/v1/auditoria?entidade=usuario&idRegistro=" + id), tokenAdmin(), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].operacao").value("CREATE"))
                .andExpect(jsonPath("$.content[0].valoresNovos.email").value("auditado@translog.test"))
                .andExpect(jsonPath("$.content[0].valoresNovos.senha_hash").value("[PROTEGIDO]"))
                .andExpect(jsonPath("$.content[0].ipOrigem").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        assertThat(resposta).doesNotContain("$2a$");

        enviar(get("/api/v1/auditoria"), financeiro, null).andExpect(status().isForbidden());
        enviar(put("/api/v1/auditoria/1"), tokenAdmin(), Map.of()).andExpect(status().isNotFound());
        enviar(delete("/api/v1/auditoria"), tokenAdmin(), null).andExpect(status().isMethodNotAllowed());
        enviar(post("/api/v1/auditoria"), tokenAdmin(), Map.of()).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void openApiExpoeOsEndpointsComEsquemaBearer() throws Exception {
        String api = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();

        assertThat(api).contains("/api/v1/auth/login", "/api/v1/usuarios", "/api/v1/auditoria", "/api/v1/me",
                "/api/v1/estabelecimentos", "bearer", "JWT");
    }
}
