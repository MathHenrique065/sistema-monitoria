package com.lab_programacao.sistema_monitoria;

import com.lab_programacao.sistema_monitoria.entity.*;
import com.lab_programacao.sistema_monitoria.enums.*;
import com.lab_programacao.sistema_monitoria.repository.*;
import com.lab_programacao.sistema_monitoria.security.UsuarioAutenticado;
import com.lab_programacao.sistema_monitoria.service.UsuarioService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.Instant;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ControllersTest {
    @Autowired MockMvc mvc;
    @Autowired UsuarioRepository usuarios;
    @Autowired DisciplinaRepository disciplinas;
    @Autowired TurmaRepository turmas;
    @Autowired ParticipacaoRepository participacoes;
    @Autowired EncontroRepository encontros;
    @Autowired UsuarioService usuarioService;
    Usuario professor, monitor, aluno, externo, admin;
    Turma turma;
    Disciplina disciplina;

    Usuario criarUsuario(String nome) {
        var u = new Usuario(nome, UUID.randomUUID() + "@ufma.br");
        u.definirSenhaHash("hash-nao-usado-nestes-testes");
        return usuarios.saveAndFlush(u);
    }
    @BeforeEach void setup() {
        professor = criarUsuario("Professor"); professor.habilitarProfessor(); professor = usuarios.saveAndFlush(professor);
        monitor = criarUsuario("Monitor"); aluno = criarUsuario("Aluno"); externo = criarUsuario("Externo");
        admin = criarUsuario("Admin"); admin.habilitarAdministrador(); admin = usuarios.saveAndFlush(admin);
        disciplina = disciplinas.saveAndFlush(new Disciplina("Algoritmos", UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT)));
        turma = turmas.saveAndFlush(new Turma("A", "2026.2", "America/Fortaleza", StatusTurma.ATIVA, disciplina, professor));
        participacoes.saveAndFlush(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, turma));
        participacoes.saveAndFlush(new Participacao(PapelTurma.MONITOR, StatusParticipacao.ATIVA, monitor, turma));
        participacoes.saveAndFlush(new Participacao(PapelTurma.ALUNO, StatusParticipacao.ATIVA, aluno, turma));
    }
    MockHttpServletRequestBuilder como(MockHttpServletRequestBuilder request, Usuario usuario) {
        return request.with(user(new UsuarioAutenticado(usuario))).with(csrf());
    }
    String turmaJson() {
        return "{\"titulo\":\"Nova\",\"periodoLetivo\":\"2026.2\",\"fusoHorario\":\"UTC\",\"disciplinaId\":" + disciplina.getId() + "}";
    }
    String encontroJson() {
        return "{\"titulo\":\"Revisão\",\"inicio\":\"2030-01-01T10:00:00Z\",\"fim\":\"2030-01-01T11:00:00Z\",\"modalidade\":\"PRESENCIAL\",\"local\":\"Sala 1\"}";
    }
    Encontro encontro() {
        return encontros.saveAndFlush(new Encontro("Revisão", null, Instant.parse("2030-01-01T10:00:00Z"),
            Instant.parse("2030-01-01T11:00:00Z"), ModalidadeEncontro.PRESENCIAL, "Sala", null,
            StatusEncontro.AGENDADO, turma, monitor));
    }
    @Test void usuarioConsultaProprioPerfilSemHash() throws Exception {
        mvc.perform(como(get("/api/usuarios/{id}", aluno.getId()), aluno)).andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(aluno.getEmail())).andExpect(jsonPath("$.senhaHash").doesNotExist())
            .andExpect(jsonPath("$.senha").doesNotExist()).andExpect(jsonPath("$.administrador").doesNotExist());
    }
    @Test void naoConsultaOutroUsuarioNemListaContas() throws Exception {
        mvc.perform(como(get("/api/usuarios/{id}", monitor.getId()), aluno)).andExpect(status().isForbidden());
        mvc.perform(como(get("/api/usuarios"), aluno)).andExpect(status().isForbidden());
    }
    @Test void adminListaContasEHabilitaProfessor() throws Exception {
        mvc.perform(como(get("/api/usuarios"), admin)).andExpect(status().isOk()).andExpect(jsonPath("$[0].senhaHash").doesNotExist());
        mvc.perform(como(put("/api/usuarios/{id}/habilitacao-professor", externo.getId()), admin))
            .andExpect(status().isOk()).andExpect(jsonPath("$.professorHabilitado").value(true));
        assertThat(usuarios.findById(externo.getId()).orElseThrow().isAdministrador()).isFalse();
    }
    @Test void naoPodeAutoconcederProfessor() throws Exception {
        mvc.perform(como(put("/api/usuarios/{id}/habilitacao-professor", aluno.getId()), aluno)).andExpect(status().isForbidden());
        assertThat(usuarios.findById(aluno.getId()).orElseThrow().isProfessorHabilitado()).isFalse();
    }
    @Test void serviceAdministrativoTambemExigeAutorizacao() {
        assertThatThrownBy(() -> usuarioService.habilitarProfessor(aluno.getId()))
            .isInstanceOf(org.springframework.security.authentication.AuthenticationCredentialsNotFoundException.class);
        assertThatThrownBy(() -> usuarioService.listar())
            .isInstanceOf(org.springframework.security.authentication.AuthenticationCredentialsNotFoundException.class);
    }
    @Test void cadastraDisciplinaComLocationEConsulta() throws Exception {
        String codigo = "D-" + UUID.randomUUID();
        mvc.perform(como(post("/api/disciplinas"), professor).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Banco de dados\",\"codigo\":\"" + codigo + "\"}"))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.codigo").value(codigo.toUpperCase()));
        mvc.perform(como(get("/api/disciplinas/{id}", disciplina.getId()), aluno)).andExpect(status().isOk());
        mvc.perform(como(get("/api/disciplinas"), aluno)).andExpect(status().isOk());
    }
    @Test void alunoNaoCadastraDisciplina() throws Exception {
        mvc.perform(como(post("/api/disciplinas"), aluno).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Banco\",\"codigo\":\"BD\"}")).andExpect(status().isForbidden());
    }
    @Test void validaDisciplinaEDuplicidade() throws Exception {
        mvc.perform(como(post("/api/disciplinas"), professor).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\" \",\"codigo\":\"BD\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.nome").exists());
        mvc.perform(como(post("/api/disciplinas"), professor).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Outra\",\"codigo\":\"" + disciplina.getCodigo() + "\"}"))
            .andExpect(status().isConflict());
    }
    @Test void criaTurmaEmPreparacaoComResponsavelDaSessao() throws Exception {
        mvc.perform(como(post("/api/turmas"), professor).contentType(MediaType.APPLICATION_JSON).content(turmaJson()))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.status").value("EM_PREPARACAO"))
            .andExpect(jsonPath("$.professorResponsavelId").value(professor.getId()));
    }
    @Test void alunoNaoCriaTurmaMesmoEnviandoExecutorNaQuery() throws Exception {
        mvc.perform(como(post("/api/turmas").param("executorId", professor.getId().toString()), aluno)
            .contentType(MediaType.APPLICATION_JSON).content(turmaJson())).andExpect(status().isForbidden());
    }
    @Test void jsonNaoPermiteInjetarResponsavel() throws Exception {
        mvc.perform(como(post("/api/turmas"), professor).contentType(MediaType.APPLICATION_JSON)
            .content(turmaJson().replace("}", ",\"responsavelId\":" + externo.getId() + "}")))
            .andExpect(status().isBadRequest());
    }
    @Test void turmaInvalidaEReferenciaAusente() throws Exception {
        mvc.perform(como(post("/api/turmas"), professor).contentType(MediaType.APPLICATION_JSON)
            .content(turmaJson().replace("UTC", "Fuso/Inexistente"))).andExpect(status().isBadRequest());
        mvc.perform(como(post("/api/turmas"), professor).contentType(MediaType.APPLICATION_JSON)
            .content(turmaJson().replace("\"disciplinaId\":" + disciplina.getId(), "\"disciplinaId\":9999999")))
            .andExpect(status().isNotFound());
    }
    @Test void consultaTurmaComDtoSemLazyLoading() throws Exception {
        mvc.perform(como(get("/api/turmas/{id}", turma.getId()), aluno)).andExpect(status().isOk())
            .andExpect(jsonPath("$.disciplinaId").value(disciplina.getId()));
        mvc.perform(como(get("/api/turmas"), aluno)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(turma.getId()));
    }
    @Test void externoNaoConsultaTurmaNemParticipacoes() throws Exception {
        mvc.perform(como(get("/api/turmas/{id}", turma.getId()), externo)).andExpect(status().isForbidden());
        mvc.perform(como(get("/api/turmas/{id}/participacoes", turma.getId()), externo)).andExpect(status().isForbidden());
        mvc.perform(como(get("/api/turmas"), externo)).andExpect(status().isOk()).andExpect(content().json("[]"));
    }
    @Test void apenasProfessorAtivaPreparacao() throws Exception {
        var preparacao = turmas.saveAndFlush(new Turma("P", "2026.2", "UTC", StatusTurma.EM_PREPARACAO, disciplina, professor));
        participacoes.saveAndFlush(new Participacao(PapelTurma.PROFESSOR, StatusParticipacao.ATIVA, professor, preparacao));
        participacoes.saveAndFlush(new Participacao(PapelTurma.MONITOR, StatusParticipacao.ATIVA, monitor, preparacao));
        mvc.perform(como(put("/api/turmas/{id}/ativacao", preparacao.getId()), monitor)).andExpect(status().isForbidden());
        mvc.perform(como(get("/api/turmas/{id}", preparacao.getId()), monitor)).andExpect(status().isForbidden());
        mvc.perform(como(put("/api/turmas/{id}/ativacao", preparacao.getId()), professor)).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ATIVA"));
        mvc.perform(como(put("/api/turmas/{id}/ativacao", preparacao.getId()), professor)).andExpect(status().isConflict());
    }
    @Test void vinculaAlunoEDetectaDuplicidade() throws Exception {
        String corpo = "{\"usuarioId\":" + externo.getId() + "}";
        mvc.perform(como(post("/api/turmas/{id}/participacoes/alunos", turma.getId()), professor)
            .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isCreated())
            .andExpect(jsonPath("$.papel").value("ALUNO"));
        mvc.perform(como(post("/api/turmas/{id}/participacoes/alunos", turma.getId()), professor)
            .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isConflict());
    }
    @Test void vinculaMonitorEListaParticipacoesSemDadosSensiveis() throws Exception {
        mvc.perform(como(post("/api/turmas/{id}/participacoes/monitores", turma.getId()), professor)
            .contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":" + externo.getId() + "}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.papel").value("MONITOR"));
        mvc.perform(como(get("/api/turmas/{id}/participacoes", turma.getId()), aluno))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4)).andExpect(jsonPath("$[0].email").doesNotExist());
    }
    @Test void monitorNaoVinculaEMembroInexistenteRetorna404() throws Exception {
        mvc.perform(como(post("/api/turmas/{id}/participacoes/monitores", turma.getId()), monitor)
            .contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":" + externo.getId() + "}"))
            .andExpect(status().isForbidden());
        mvc.perform(como(post("/api/turmas/{id}/participacoes/alunos", turma.getId()), professor)
            .contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":9999999}"))
            .andExpect(status().isNotFound());
        mvc.perform(como(post("/api/turmas/{id}/participacoes/alunos", turma.getId()), professor)
            .contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":0}"))
            .andExpect(status().isBadRequest());
    }
    @Test void monitorAgendaComCriadorDaSessao() throws Exception {
        mvc.perform(como(post("/api/turmas/{id}/encontros", turma.getId()), monitor)
            .contentType(MediaType.APPLICATION_JSON).content(encontroJson())).andExpect(status().isCreated())
            .andExpect(header().exists("Location")).andExpect(jsonPath("$.criadorId").value(monitor.getId()))
            .andExpect(jsonPath("$.status").value("AGENDADO"));
    }
    @Test void alunoEExternoNaoAgendam() throws Exception {
        for (var u : new Usuario[]{aluno, externo}) {
            mvc.perform(como(post("/api/turmas/{id}/encontros", turma.getId()), u)
                .contentType(MediaType.APPLICATION_JSON).content(encontroJson())).andExpect(status().isForbidden());
        }
    }
    @Test void encontroHorarioInvalidoEModalidadeInvalida() throws Exception {
        mvc.perform(como(post("/api/turmas/{id}/encontros", turma.getId()), monitor)
            .contentType(MediaType.APPLICATION_JSON).content(encontroJson().replace("11:00:00", "09:00:00")))
            .andExpect(status().isBadRequest());
        mvc.perform(como(post("/api/turmas/{id}/encontros", turma.getId()), monitor)
            .contentType(MediaType.APPLICATION_JSON).content(encontroJson().replace("PRESENCIAL", "INVALIDA")))
            .andExpect(status().isBadRequest());
        mvc.perform(como(post("/api/turmas/{id}/encontros", turma.getId()), monitor)
            .contentType(MediaType.APPLICATION_JSON).content(encontroJson().replace("Sala 1", " ")))
            .andExpect(status().isBadRequest());
    }
    @Test void consultaEncontroEAgendaDaTurma() throws Exception {
        var e = encontro();
        mvc.perform(como(get("/api/encontros/{id}", e.getId()), aluno)).andExpect(status().isOk())
            .andExpect(jsonPath("$.turmaId").value(turma.getId()));
        mvc.perform(como(get("/api/turmas/{id}/encontros", turma.getId()), aluno)).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }
    @Test void encontroNaoVazaParaOutraTurmaMesmoComIdConhecido() throws Exception {
        var e = encontro();
        mvc.perform(como(get("/api/encontros/{id}", e.getId()), externo)).andExpect(status().isForbidden());
        mvc.perform(como(get("/api/turmas/{id}/encontros", turma.getId()), externo)).andExpect(status().isForbidden());
    }
    @Test void ausentesEIdsInvalidosTemRespostaControlada() throws Exception {
        mvc.perform(como(get("/api/encontros/9999999"), aluno)).andExpect(status().isNotFound());
        mvc.perform(como(get("/api/disciplinas/9999999"), aluno)).andExpect(status().isNotFound());
        mvc.perform(como(get("/api/turmas/9999999"), aluno)).andExpect(status().isNotFound());
        mvc.perform(como(get("/api/turmas/abc"), aluno)).andExpect(status().isBadRequest());
        mvc.perform(como(get("/api/disciplinas/0"), aluno)).andExpect(status().isBadRequest());
    }
    @Test void jsonMalformadoNaoExibeDetalhesInternos() throws Exception {
        mvc.perform(como(post("/api/turmas"), professor).contentType(MediaType.APPLICATION_JSON).content("{invalido"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").value("Requisição inválida"))
            .andExpect(jsonPath("$.trace").doesNotExist());
    }
    @Test void vinculaPorEmailEProtegeEmailDeParticipantesParaNaoResponsaveis() throws Exception {
        mvc.perform(como(post("/api/turmas/{id}/participacoes/alunos/por-email", turma.getId()), professor)
            .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + externo.getEmail().toUpperCase() + "\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.papel").value("ALUNO"))
            .andExpect(jsonPath("$.usuarioNome").value("Externo"))
            .andExpect(jsonPath("$.usuarioEmail").value(externo.getEmail()));
        mvc.perform(como(get("/api/turmas/{id}/participacoes", turma.getId()), professor))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].usuarioEmail").exists());
        mvc.perform(como(get("/api/turmas/{id}/participacoes", turma.getId()), aluno))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].usuarioNome").exists())
            .andExpect(jsonPath("$[0].usuarioEmail").doesNotExist());
        mvc.perform(como(get("/api/auth/me"), admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.administrador").value(true));
    }
}
