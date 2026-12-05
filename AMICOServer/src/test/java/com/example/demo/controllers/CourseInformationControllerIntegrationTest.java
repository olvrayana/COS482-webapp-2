package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.function.Supplier;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.demo.course.Course;
import com.example.demo.course.CourseRepository;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;

/**
 * Testes de integração de CourseInformationController.
 *
 * Sobe o contexto Spring completo (@SpringBootTest + MockMvc), sem mocks:
 * controller, SessionUserComponent, repositórios JPA, Spring Security e o banco
 * H2 carregado pelo DataLoaderExample trabalham juntos. O login é real
 * (/api/logIn com HTTP Basic) e as verificações consultam o banco.
 *
 * Dados iniciais usados: student-1 / pass-1 está inscrito em "Introduction to
 * AI", "AI Advanced Tips" (concluído) e "Cortar con tijeras" (concluído), e não
 * está em "Introduction to AI2".
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
public class CourseInformationControllerIntegrationTest {

	private static final String ALUNO = "student-1";
	private static final String SENHA = "pass-1";

	private static final String CURSO_NOVO = "introduction-to-ai2";
	private static final String CURSO_INSCRITO = "introduction-to-ai";
	private static final String CURSO_CONCLUIDO = "ai-advanced-tips";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private CourseRepository courseRepository;
	@Autowired
	private PlatformTransactionManager transactionManager;

	private int usuariosNoCursoNovoAntes;

	@BeforeEach
	public void guardaEstadoOriginal() {
		usuariosNoCursoNovoAntes = courseRepository.findByInternalName(CURSO_NOVO).getNumberOfUsers();
	}

	@AfterEach
	public void restauraEstadoOriginal() {
		emTransacao(() -> {
			User aluno = userRepository.findByUsername(ALUNO);
			Course curso = courseRepository.findByInternalName(CURSO_NOVO);
			if (aluno.getInscribedCourses().removeIf(c -> c.getCourseID() == curso.getCourseID())) {
				userRepository.save(aluno);
			}
			curso.getInscribedUsers().removeIf(u -> ALUNO.equals(u.getUsername()));
			curso.setNumberOfUsers(usuariosNoCursoNovoAntes);
			courseRepository.save(curso);
			return null;
		});
	}

	// ---------- auxiliares ----------

	private <T> T emTransacao(Supplier<T> acao) {
		return new TransactionTemplate(transactionManager).execute(status -> acao.get());
	}

	/** Faz login real e devolve a sessão que carrega o SessionUserComponent. */
	private MockHttpSession loginComo(String username, String password) throws Exception {
		MockHttpSession session = new MockHttpSession();
		mvc.perform(get("/api/logIn").with(httpBasic(username, password)).session(session))
				.andExpect(status().isOk());
		return session;
	}

	private boolean alunoEstaInscritoEm(String internalName) {
		return emTransacao(() -> userRepository.findByUsername(ALUNO).getInscribedCourses().stream()
				.anyMatch(c -> internalName.equals(c.getInternalName())));
	}

	private boolean cursoTemOAlunoNaListaDeInscritos(String internalName) {
		return emTransacao(() -> courseRepository.findByInternalName(internalName).getInscribedUsers().stream()
				.anyMatch(u -> ALUNO.equals(u.getUsername())));
	}

	private long quantasVezesOAlunoTem(String internalName) {
		return emTransacao(() -> userRepository.findByUsername(ALUNO).getInscribedCourses().stream()
				.filter(c -> internalName.equals(c.getInternalName())).count());
	}

	// ---------- inscrição ----------

	@Test
	public void visitanteSemLogin_voltaAoCursoComAvisoENadaEhGravado() throws Exception {
		mvc.perform(get("/course/" + CURSO_NOVO + "/add"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/course/" + CURSO_NOVO));

		mvc.perform(get("/course/" + CURSO_NOVO))
				.andExpect(status().isOk())
				.andExpect(model().attribute("error", true))
				.andExpect(model().attribute("message",
						Matchers.startsWith("To register for a course it is necessary to be logged into the system.")));

		assertFalse(alunoEstaInscritoEm(CURSO_NOVO));
		assertEquals(usuariosNoCursoNovoAntes, courseRepository.findByInternalName(CURSO_NOVO).getNumberOfUsers());
	}

	@Test
	public void alunoLogado_seInscreveEAInscricaoFicaGravadaNoBanco() throws Exception {
		MockHttpSession aluno = loginComo(ALUNO, SENHA);

		mvc.perform(get("/course/" + CURSO_NOVO + "/add").session(aluno))
				.andExpect(redirectedUrl("/profile/" + ALUNO));

		assertTrue(alunoEstaInscritoEm(CURSO_NOVO));
		assertTrue(cursoTemOAlunoNaListaDeInscritos(CURSO_NOVO));
		assertEquals(usuariosNoCursoNovoAntes + 1,
				courseRepository.findByInternalName(CURSO_NOVO).getNumberOfUsers());
	}

	@Test
	public void alunoLogado_inscritoDuasVezesSeguidas_naoDuplicaAInscricao() throws Exception {
		MockHttpSession aluno = loginComo(ALUNO, SENHA);
		mvc.perform(get("/course/" + CURSO_NOVO + "/add").session(aluno))
				.andExpect(redirectedUrl("/profile/" + ALUNO));

		mvc.perform(get("/course/" + CURSO_NOVO + "/add").session(aluno))
				.andExpect(redirectedUrl("/course/" + CURSO_NOVO + ".html"));

		mvc.perform(get("/course/" + CURSO_NOVO).session(aluno))
				.andExpect(model().attribute("error", true))
				.andExpect(model().attribute("message", "You are already registered in this course."));
		assertEquals(1, quantasVezesOAlunoTem(CURSO_NOVO));
		assertEquals(usuariosNoCursoNovoAntes + 1,
				courseRepository.findByInternalName(CURSO_NOVO).getNumberOfUsers());
	}

	@Test
	public void alunoJaInscrito_recebeAvisoDeJaInscrito() throws Exception {
		MockHttpSession aluno = loginComo(ALUNO, SENHA);
		int usuariosAntes = courseRepository.findByInternalName(CURSO_INSCRITO).getNumberOfUsers();

		mvc.perform(get("/course/" + CURSO_INSCRITO + "/add").session(aluno))
				.andExpect(redirectedUrl("/course/" + CURSO_INSCRITO + ".html"));

		mvc.perform(get("/course/" + CURSO_INSCRITO).session(aluno))
				.andExpect(model().attribute("error", true))
				.andExpect(model().attribute("message", "You are already registered in this course."));
		assertEquals(1, quantasVezesOAlunoTem(CURSO_INSCRITO));
		assertEquals(usuariosAntes, courseRepository.findByInternalName(CURSO_INSCRITO).getNumberOfUsers());
	}

	@Test
	public void alunoQueConcluiuOCurso_recebeAvisoDeConcluido() throws Exception {
		MockHttpSession aluno = loginComo(ALUNO, SENHA);

		mvc.perform(get("/course/" + CURSO_CONCLUIDO + "/add").session(aluno))
				.andExpect(redirectedUrl("/course/" + CURSO_CONCLUIDO + ".html"));

		mvc.perform(get("/course/" + CURSO_CONCLUIDO).session(aluno))
				.andExpect(model().attribute("error", true))
				.andExpect(model().attribute("message", "You have already completed this course."));
		assertEquals(1, quantasVezesOAlunoTem(CURSO_CONCLUIDO));
	}

	@Test
	public void avisoDeErroSomeNaVisitaSeguinte() throws Exception {
		mvc.perform(get("/course/" + CURSO_NOVO + "/add"));
		mvc.perform(get("/course/" + CURSO_NOVO)).andExpect(model().attribute("error", true));

		mvc.perform(get("/course/" + CURSO_NOVO)).andExpect(model().attribute("error", false));
	}

	// ---------- páginas de informação do curso ----------

	@Test
	public void paginaDoCurso_mostraDadosEDatasNoFormatoDiaMesAno() throws Exception {
		// Datas dos dados iniciais: 31/01/2019 a 30/07/2019 (CT-INSC-09, issue #9)
		mvc.perform(get("/course/" + CURSO_INSCRITO))
				.andExpect(status().isOk())
				.andExpect(view().name("HTML/CourseInformation/course"))
				.andExpect(model().attribute("courseName", "Introduction to AI"))
				.andExpect(model().attribute("startDateString", "31-01-2019"))
				.andExpect(model().attribute("endDateString", "30-07-2019"));
	}

	@Test
	public void paginaDeDisciplinas_listaAsDisciplinasDoCurso() throws Exception {
		int disciplinas = emTransacao(() -> courseRepository.findByInternalName(CURSO_INSCRITO).getSubjects().size());

		mvc.perform(get("/course/" + CURSO_INSCRITO + "/subjects"))
				.andExpect(status().isOk())
				.andExpect(view().name("HTML/CourseInformation/subjects"))
				.andExpect(model().attribute("subjects", Matchers.hasSize(disciplinas)))
				.andExpect(model().attribute("nameInternal", CURSO_INSCRITO));
	}

	@Test
	public void paginaDeHabilidades_listaAsHabilidadesDoCurso() throws Exception {
		int habilidades = emTransacao(() -> courseRepository.findByInternalName(CURSO_INSCRITO).getSkills().size());

		mvc.perform(get("/course/" + CURSO_INSCRITO + "/skills"))
				.andExpect(status().isOk())
				.andExpect(view().name("HTML/CourseInformation/skills"))
				.andExpect(model().attribute("skills", Matchers.hasSize(habilidades)))
				.andExpect(model().attribute("nameInternal", CURSO_INSCRITO));
	}

	// ---------- imagem do curso ----------

	@Test
	public void imagemDeCursoExistente_eEnviadaComoJpeg() throws Exception {
		long id = courseRepository.findByInternalName(CURSO_INSCRITO).getCourseID();

		byte[] imagem = mvc.perform(get("/courses/img/" + id))
				.andExpect(status().isOk())
				.andExpect(content().contentType("image/jpeg"))
				.andReturn().getResponse().getContentAsByteArray();

		assertTrue(imagem.length > 0);
	}

	@Test
	public void imagemDeCursoInexistente_responde404() throws Exception {
		mvc.perform(get("/courses/img/999999")).andExpect(status().isNotFound());
	}
}
