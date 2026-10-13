package com.lab_programacao.sistema_monitoria;

import com.lab_programacao.sistema_monitoria.repository.UsuarioRepository;
import com.lab_programacao.sistema_monitoria.service.UsuarioService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioService usuarios;
    @Autowired UsuarioRepository repository;
    @Autowired org.springframework.core.env.Environment environment;
    private static final String SENHA = "senha-segura-123!";
    record Token(MockHttpSession session, String headerName, String token) {}
    Token token(MockHttpSession session) throws Exception {
        var request = get("/api/auth/csrf");
        if (session != null) request.session(session);
        var result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        var json = tools.jackson.databind.json.JsonMapper.builder().build().readTree(result.getResponse().getContentAsString());
        return new Token((MockHttpSession)result.getRequest().getSession(false), json.get("headerName").asText(), json.get("token").asText());
    }
    @Test void rotasProtegidasExigemLogin() throws Exception {
        for (String path : new String[]{"/api/auth/me", "/api/usuarios", "/api/turmas", "/api/disciplinas", "/api/encontros/1"})
            mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }
    @Test void cadastroPublicoCriaContaSemPrivilegiosENaoRetornaSenha() throws Exception {
        String email = UUID.randomUUID() + "@ufma.br";
        mvc.perform(post("/api/auth/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Pessoa\",\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.professorHabilitado").value(false))
            .andExpect(jsonPath("$.senha").doesNotExist()).andExpect(jsonPath("$.senhaHash").doesNotExist());
        var salvo = repository.findByEmail(email).orElseThrow();
        assertThat(salvo.isAdministrador()).isFalse();
        assertThat(salvo.getSenhaHash()).startsWith("$2");
    }
    @Test void cadastroInvalidoEDuplicado() throws Exception {
        String email = UUID.randomUUID() + "@ufma.br";
        usuarios.cadastrar("A", email, SENHA);
        mvc.perform(post("/api/auth/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Pessoa\",\"email\":\"" + email + "\",\"senha\":\"" + SENHA + "\"}"))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"\",\"email\":\"invalido\",\"senha\":\"123\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.senha").exists());
    }
    @Test void cadastroRejeitaCamposDePrivilegio() throws Exception {
        mvc.perform(post("/api/auth/cadastro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Pessoa\",\"email\":\"a@ufma.br\",\"senha\":\"" + SENHA + "\",\"administrador\":true,\"professorHabilitado\":true}"))
            .andExpect(status().isBadRequest());
    }
    @Test void cadastroLoginELogoutExigemCsrf() throws Exception {
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").param("email", "a@ufma.br").param("senha", SENHA))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout")).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").with(csrf().useInvalidToken())).andExpect(status().isForbidden());
    }
    @Test void loginRealRotacionaSessaoELogoutInvalidaAutenticacao() throws Exception {
        String email = UUID.randomUUID() + "@ufma.br";
        var u = usuarios.cadastrar("Pessoa", email, SENHA);
        Token antes = token(null);
        String idAnterior = antes.session().getId();
        var login = mvc.perform(post("/api/auth/login").session(antes.session()).header(antes.headerName(), antes.token())
            .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("email", " " + email.toUpperCase() + " ").param("senha", SENHA))
            .andExpect(status().isNoContent()).andExpect(authenticated()).andReturn();
        var sessao = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(sessao.getId()).isNotEqualTo(idAnterior);
        mvc.perform(get("/api/auth/me").session(sessao)).andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(u.getId())).andExpect(jsonPath("$.senhaHash").doesNotExist());
        Token depois = token(sessao);
        mvc.perform(post("/api/auth/logout").session(sessao).header(depois.headerName(), depois.token()))
            .andExpect(status().isNoContent()).andExpect(unauthenticated());
        assertThat(sessao.isInvalid()).isTrue();
        mvc.perform(get("/api/auth/me").cookie(new jakarta.servlet.http.Cookie("JSESSIONID", sessao.getId())))
            .andExpect(status().isUnauthorized());
    }
    @Test void senhaErradaEUsuarioAusenteRetornamMesmoErro() throws Exception {
        String email = UUID.randomUUID() + "@ufma.br";
        usuarios.cadastrar("Pessoa", email, SENHA);
        for (String tentativa : new String[]{email, "nao-existe-" + email}) {
            mvc.perform(post("/api/auth/login").with(csrf()).param("email", tentativa).param("senha", "senha-errada-123"))
                .andExpect(status().isUnauthorized()).andExpect(unauthenticated())
                .andExpect(content().json("{\"status\":401,\"mensagem\":\"Credenciais inválidas\"}"));
        }
    }
    @Test void csrfAindaEExigidoDepoisDoLogin() throws Exception {
        String email = UUID.randomUUID() + "@ufma.br";
        usuarios.cadastrar("Pessoa", email, SENHA);
        var login = mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("senha", SENHA))
            .andExpect(status().isNoContent()).andReturn();
        var sessao = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(post("/api/turmas").session(sessao).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());
    }
    @Test void timeoutECookieConfigurados() {
        assertThat(environment.getProperty("server.servlet.session.timeout")).isEqualTo("30m");
        assertThat(environment.getProperty("server.servlet.session.cookie.http-only")).isEqualTo("true");
        assertThat(environment.getProperty("server.servlet.session.cookie.same-site")).isEqualTo("lax");
    }
    @Test void senhaExcessivaEFaltaDeCredenciaisRetornamErroGenerico() throws Exception {
        String email = UUID.randomUUID() + "@ufma.br";
        usuarios.cadastrar("Pessoa", email, SENHA);
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", email).param("senha", "x".repeat(100)))
            .andExpect(status().isUnauthorized()).andExpect(unauthenticated());
        mvc.perform(post("/api/auth/login").with(csrf()))
            .andExpect(status().isUnauthorized()).andExpect(unauthenticated());
        mvc.perform(get("/api/auth/me").with(httpBasic(email, SENHA))).andExpect(status().isUnauthorized());
    }
}
