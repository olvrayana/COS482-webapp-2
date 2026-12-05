package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.fileUpload;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import com.example.demo.course.Course;
import com.example.demo.course.CourseRepository;
import com.example.demo.practices.Practices;
import com.example.demo.practices.PracticesRepository;
import com.example.demo.studyItem.StudyItem;
import com.example.demo.studyItem.StudyItemRepository;
import com.example.demo.subject.Subject;
import com.example.demo.subject.SubjectRepository;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;

@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
class MoodleControllerIntegrationTest {

	private static final String SENHA_TESTE = "SenhaMoodleTeste1";
	private static final String NOME_ENTREGA = "Minha solução";
	private static final String ARQUIVO_ENTREGA = "resposta.txt";
	private static final byte[] CONTEUDO_ENTREGA = "Solução da atividade".getBytes(StandardCharsets.UTF_8);

	@Autowired
	private MockMvc mvc;
	@Autowired
	private CourseRepository cursos;
	@Autowired
	private SubjectRepository disciplinas;
	@Autowired
	private StudyItemRepository itens;
	@Autowired
	private PracticesRepository entregas;
	@Autowired
	private UserRepository usuarios;

	private final List<User> usuariosCriados = new ArrayList<>();
	private final List<Long> entregasCriadas = new ArrayList<>();
	private String sufixo;
	private Course curso;
	private Subject disciplina;
	private Path pastaCurso;

	@BeforeEach
	void preparaCursoEDisciplina() {
		sufixo = UUID.randomUUID().toString().substring(0, 8);
		Course novoCurso = new Course("Curso de integração Moodle", "Dados do teste");
		novoCurso.setInternalName("moodle-it-" + sufixo);
		curso = cursos.save(novoCurso);

		Subject novaDisciplina = new Subject("Práticas Moodle");
		novaDisciplina.setInternalName("praticas-moodle");
		novaDisciplina.setCourse(curso);
		novaDisciplina.setNumberModules(1);
		disciplina = disciplinas.save(novaDisciplina);
	}

	@AfterEach
	void removeDadosEArquivosDoTeste() throws IOException {
		try {
			for (Long id : entregasCriadas) {
				if (entregas.exists(id)) {
					entregas.delete(id);
				}
			}
			if (disciplina != null) {
				itens.delete(itens.findBySubjectAndIsPractice(disciplina, true, new PageRequest(0, 10)).getContent());
				itens.delete(itens.findBySubjectAndIsPractice(disciplina, false, new PageRequest(0, 10)).getContent());
				disciplinas.delete(disciplina.getSubjectID());
			}
			for (User usuario : usuariosCriados) {
				usuarios.delete(usuario.getUserID());
			}
			if (curso != null) {
				cursos.delete(curso.getCourseID());
			}
		} finally {
			if (pastaCurso != null) {
				List<Path> caminhos;
				try (Stream<Path> arquivos = Files.walk(pastaCurso)) {
					caminhos = arquivos.sorted(Collections.reverseOrder()).collect(Collectors.toList());
				}
				for (Path caminho : caminhos) {
					Files.delete(caminho);
				}
			}
		}
	}

	@Test
	void alunoEnviaEBaixaPropriaEntrega() throws Exception {
		User aluno = criaUsuarioMatriculado("aluno", true);
		StudyItem atividade = criaAtividade("Atividade de integração");
		Practices entrega = criaEntrega(aluno, atividade, false);
		MockHttpSession sessao = loginComo(aluno);

		enviaEntrega(sessao, atividade, entrega);

		Practices persistida = entregas.findOne(entrega.getPracticeID());
		assertNotNull(persistida);
		assertEquals(NOME_ENTREGA, persistida.getPracticeName());
		assertEquals(ARQUIVO_ENTREGA, persistida.getOriginalName());
		assertTrue(persistida.isPresented());
		assertVinculos(persistida, aluno, atividade);

		mvc.perform(get(urlDownload(atividade) + "/" + entrega.getPracticeID()).session(sessao))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Disposition", "attachment; filename = " + ARQUIVO_ENTREGA))
				.andExpect(content().bytes(CONTEUDO_ENTREGA));
	}

	@Test
	void professorCorrigeEntregaEPreservaVinculos() throws Exception {
		User professor = criaProfessorDaDisciplina();
		User aluno = criaUsuarioMatriculado("aluno", true);
		StudyItem atividade = criaAtividade("Atividade para corrigir");
		Practices entrega = criaEntrega(aluno, atividade, true);

		mvc.perform(post("/moodle/practice/update-calification" + contexto() + "/{item}/{entrega}",
				atividade.getStudyItemID(), entrega.getPracticeID())
				.session(loginComo(professor)).param("newCalification", "8.5"))
				.andExpect(redirectedUrl("/moodle" + contexto()));

		Practices persistida = entregas.findOne(entrega.getPracticeID());
		assertNotNull(persistida);
		assertEquals(8.5, persistida.getCalification(), 0.001);
		assertTrue(persistida.isCorrected());
		assertTrue(persistida.isPresented());
		assertVinculos(persistida, aluno, atividade);
	}

	@Test
	void outroAlunoMatriculadoNaoRecebeArquivoDaEntrega() throws Exception {
		User dono = criaUsuarioMatriculado("aluno", true);
		User outroAluno = criaUsuarioMatriculado("outro", true);
		StudyItem atividade = criaAtividade("Atividade com entrega privada");
		Practices entrega = criaEntrega(dono, atividade, false);
		MockHttpSession sessaoDono = loginComo(dono);
		MockHttpSession sessaoOutro = loginComo(outroAluno);
		enviaEntrega(sessaoDono, atividade, entrega);
		String url = urlDownload(atividade) + "/" + entrega.getPracticeID();

		// O controle positivo garante que o arquivo existe e está acessível ao dono.
		mvc.perform(get(url).session(sessaoDono)).andExpect(content().bytes(CONTEUDO_ENTREGA));

		mvc.perform(get(url).session(sessaoOutro))
				.andExpect(header().doesNotExist("Content-Disposition"))
				.andExpect(content().bytes(new byte[0]));
	}

	@Test
	void professorEnviaMaterialEAlunoBaixaConteudo() throws Exception {
		User professor = criaProfessorDaDisciplina();
		User aluno = criaUsuarioMatriculado("aluno", true);
		preparaPastaDeArquivos();
		byte[] conteudo = "Material do primeiro módulo".getBytes(StandardCharsets.UTF_8);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "material.txt", "text/plain", conteudo);

		mvc.perform(fileUpload("/moodle/upload/studyItem" + contexto() + "/1")
				.file(arquivo).param("itemName", "Material de integração").param("itemType", "txt")
				.session(loginComo(professor)))
				.andExpect(redirectedUrl("/moodle" + contexto()));

		List<StudyItem> materiais = itens.findBySubjectAndModuleAndIsPractice(
				disciplina, 1, false, new PageRequest(0, 10)).getContent();
		assertEquals(1, materiais.size());
		StudyItem material = materiais.get(0);
		assertEquals("Material de integração", material.getName());
		assertEquals("material.txt", material.getOriginalName());
		assertEquals(disciplina.getSubjectID(), material.getSubject().getSubjectID());
		assertEquals(1, material.getModule());

		mvc.perform(get(urlDownload(material)).session(loginComo(aluno)))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Disposition", "attachment; filename = material.txt"))
				.andExpect(content().bytes(conteudo));
	}

	@Test
	void professorAdicionaModuloEPersisteNovoTotal() throws Exception {
		User professor = criaProfessorDaDisciplina();
		int antes = disciplinas.findOne(disciplina.getSubjectID()).getNumberModules();

		mvc.perform(get("/moodle/module-add" + contexto()).session(loginComo(professor)))
				.andExpect(redirectedUrl("/moodle" + contexto()));

		assertEquals(antes + 1, disciplinas.findOne(disciplina.getSubjectID()).getNumberModules());
	}

	@Test
	void professorExcluiAtividadeComEntregasEPreservaOutraAtividade() throws Exception {
		User professor = criaProfessorDaDisciplina();
		User aluno = criaUsuarioMatriculado("aluno", true);
		User outroAluno = criaUsuarioMatriculado("outro", true);
		StudyItem atividade = criaAtividade("Atividade para excluir");
		Practices primeira = criaEntrega(aluno, atividade, true);
		Practices segunda = criaEntrega(outroAluno, atividade, true);
		StudyItem outraAtividade = criaAtividade("Atividade preservada");
		Practices outraEntrega = criaEntrega(aluno, outraAtividade, true);

		mvc.perform(post("/moodle/studyItem/modify" + contexto() + "/{id}", atividade.getStudyItemID())
				.session(loginComo(professor)).param("newName", atividade.getName())
				.param("newType", "txt").param("btnDelete", "delete"))
				.andExpect(redirectedUrl("/moodle" + contexto()));

		assertFalse(itens.exists(atividade.getStudyItemID()));
		assertFalse(entregas.exists(primeira.getPracticeID()));
		assertFalse(entregas.exists(segunda.getPracticeID()));
		List<StudyItem> restantes = itens.findBySubjectAndIsPractice(disciplina, true, new PageRequest(0, 10)).getContent();
		assertEquals(1, restantes.size());
		assertEquals(outraAtividade.getStudyItemID(), restantes.get(0).getStudyItemID());
		Practices preservada = entregas.findOne(outraEntrega.getPracticeID());
		assertNotNull(preservada);
		assertVinculos(preservada, aluno, outraAtividade);
		assertTrue(usuarios.exists(outroAluno.getUserID()));
	}

	private User criaUsuarioMatriculado(String prefixo, boolean aluno) {
		String nome = prefixo + "-" + sufixo;
		User usuario = new User(nome, SENHA_TESTE, nome + "@example.test", aluno);
		usuario.getInscribedCourses().add(curso);
		User persistido = usuarios.save(usuario);
		usuariosCriados.add(persistido);
		return persistido;
	}

	private User criaProfessorDaDisciplina() {
		User professor = criaUsuarioMatriculado("prof", false);
		disciplina.getTeachers().add(professor);
		disciplinas.save(disciplina);
		return professor;
	}

	private StudyItem criaAtividade(String nome) {
		StudyItem atividade = new StudyItem("txt", nome, 1, "enunciado.txt");
		atividade.setPractice(true);
		atividade.setSubject(disciplina);
		return itens.save(atividade);
	}

	private Practices criaEntrega(User aluno, StudyItem atividade, boolean apresentada) {
		Practices entrega = apresentada ? new Practices("Entrega existente", ARQUIVO_ENTREGA)
				: new Practices("Not Presented", "Not Presented");
		entrega.setOwner(aluno);
		entrega.setStudyItem(atividade);
		entrega.setPresented(apresentada);
		Practices persistida = entregas.save(entrega);
		entregasCriadas.add(persistida.getPracticeID());
		return persistida;
	}

	private MockHttpSession loginComo(User usuario) throws Exception {
		MockHttpSession sessao = new MockHttpSession();
		mvc.perform(get("/api/logIn").with(httpBasic(usuario.getUsername(), SENHA_TESTE)).session(sessao))
				.andExpect(status().isOk());
		return sessao;
	}

	private void enviaEntrega(MockHttpSession sessao, StudyItem atividade, Practices entrega) throws Exception {
		preparaPastaDeArquivos();
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", ARQUIVO_ENTREGA, "text/plain", CONTEUDO_ENTREGA);
		mvc.perform(fileUpload("/moodle/practice/modify" + contexto() + "/{item}/{entrega}",
				atividade.getStudyItemID(), entrega.getPracticeID())
				.file(arquivo).param("newName", NOME_ENTREGA).session(sessao))
				.andExpect(redirectedUrl("/moodle" + contexto()));
	}

	private void preparaPastaDeArquivos() throws IOException {
		Path pasta = Paths.get(System.getProperty("user.dir"), "files", "documents");
		Files.createDirectories(pasta);
		// createDirectory falha se o ID corresponder a uma pasta preexistente.
		pastaCurso = Files.createDirectory(pasta.resolve(Long.toString(curso.getCourseID())));
	}

	private void assertVinculos(Practices entrega, User aluno, StudyItem atividade) {
		assertEquals(aluno.getUserID(), entrega.getOwner().getUserID());
		assertEquals(atividade.getStudyItemID(), entrega.getStudyItem().getStudyItemID());
	}

	private String contexto() {
		return "/" + curso.getInternalName() + "/" + disciplina.getInternalName();
	}

	private String urlDownload(StudyItem item) {
		return "/moodle/download/studyItem" + contexto() + "/" + item.getStudyItemID();
	}
}
