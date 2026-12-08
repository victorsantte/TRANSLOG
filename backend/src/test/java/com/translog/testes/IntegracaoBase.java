package com.translog.testes;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.translog.TestcontainersConfiguration;
import com.translog.iam.api.CapturaDeCodigo;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Base dos testes de integração: sobe o app com PostgreSQL, RabbitMQ e MongoDB reais (Testcontainers). */
@SpringBootTest(properties = {
        "translog.bootstrap.admin-email=admin@translog.test",
        "translog.bootstrap.admin-senha=Admin@12345",
        "translog.armazenamento.diretorio=target/storage-testes",
        "spring.mongodb.representation.uuid=standard"
})
@AutoConfigureMockMvc
@Import({ TestcontainersConfiguration.class, CapturaDeCodigo.class })
public abstract class IntegracaoBase {

    protected static final String SENHA = "Senha@12345";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JsonMapper json;

    private String admin;

    protected JsonNode ler(String corpo) {
        return json.readTree(corpo);
    }

    protected ResultActions enviar(MockHttpServletRequestBuilder req, String token, Object corpo) throws Exception {
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        if (corpo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(corpo));
        }
        return mvc.perform(req);
    }

    protected JsonNode corpo(ResultActions resultado) throws Exception {
        return ler(resultado.andReturn().getResponse().getContentAsString());
    }

    protected String login(String email, String senha) throws Exception {
        String corpo = enviar(post("/api/v1/auth/login"), null, Map.of("email", email, "senha", senha))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return ler(corpo).get("accessToken").asString();
    }

    protected String tokenAdmin() throws Exception {
        if (admin == null) {
            admin = login("admin@translog.test", "Admin@12345");
        }
        return admin;
    }

    protected long idPorNome(String caminho, String nome) throws Exception {
        JsonNode lista = ler(enviar(get(caminho), tokenAdmin(), null).andReturn().getResponse().getContentAsString());
        for (JsonNode item : lista) {
            if (item.get("nome").asString().equals(nome)) {
                return item.get("id").asLong();
            }
        }
        throw new IllegalStateException(nome);
    }

    protected long criarUsuario(String email, String perfil, List<Long> estabelecimentos) throws Exception {
        Map<String, Object> corpo = Map.of("nome", "Usuário " + email, "email", email, "telefone", "11999990000",
                "senha", SENHA, "idPerfil", idPorNome("/api/v1/perfis", perfil),
                "idSetor", idPorNome("/api/v1/setores", "Administração"), "estabelecimentoIds", estabelecimentos);
        String resposta = enviar(post("/api/v1/usuarios"), tokenAdmin(), corpo)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ler(resposta).get("id").asLong();
    }

    /** Cria o usuário (se preciso) e devolve o token de login. */
    protected String tokenDe(String email, String perfil) throws Exception {
        criarUsuario(email, perfil, List.of());
        return login(email, SENHA);
    }
}
