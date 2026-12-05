package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.servlet.ModelAndView;

import com.example.demo.course.Course;
import com.example.demo.course.CourseRepository;
import com.example.demo.practices.Practices;
import com.example.demo.practices.PracticesRepository;
import com.example.demo.practices.PracticesService;
import com.example.demo.studyItem.StudyItem;
import com.example.demo.studyItem.StudyItemRepository;
import com.example.demo.studyItem.StudyItemService;
import com.example.demo.subject.Subject;
import com.example.demo.subject.SubjectService;
import com.example.demo.user.SessionUserComponent;
import com.example.demo.user.User;

/**
 * Testes unitários do MoodleController (página da disciplina dentro do curso:
 * itens de estudo, módulos, práticas, notas e downloads).
 * Repositórios e services mockados; a lógica testada é a do controller real.
 *
 * Defeitos registrados na Entrega 1:
 *  - allCourses com curso inexistente -> NullPointerException (reproduzido:
 *    HTTP 500 em /moodle/{curso}/{disciplina}). A issue #10 trata da página
 *    /course/{internalName}, atendida por CourseInformationController.
 *  - allCourses com disciplina inexistente -> NullPointerException (reproduzido:
 *    HTTP 500 em execução)
 *  - uploadStudyItem sem verificação de usuário nulo -> fragilidade latente
 *    (a segurança do Spring intercepta anônimos em execução; o NPE só ocorre
 *    se a configuração mudar)
 *  - nota sem validação de faixa no servidor - issue #13
 *  - prática marcada como entregue com arquivo vazio - issue #14
 *  - count() usado como ID ao criar submissão Not Presented (reproduzido:
 *    HTTP 500 com EntityNotFoundException) - issue #16
 */
public class MoodleControllerTest {

	private static final String COURSE_NAME = "qualidade-software";
	private static final String SUBJECT_NAME = "teste-de-unidade";
	private static final String SUBJECT_PAGE = "HTML/Moodle/student-subject";
	private static final String ERROR_VIEW = "/error/";

	@Mock
	private CourseRepository courseRepository;
	@Mock
	private StudyItemRepository studyItemRepository;
	@Mock
	private PracticesRepository practicesRepository;
	@Mock
	private SubjectService subjectService;
	@Mock
	private StudyItemService studyItemService;
	@Mock
	private PracticesService practicesService;
	@Mock
	private SessionUserComponent sessionUserComponent;

	@InjectMocks
	private MoodleController controller;

	@TempDir
	Path pastaTemporaria;

	private Model model;
	private User student;
	private User teacher;
	private Course course;
	private Subject subject;
	private StudyItem itemDeEstudo;
	private StudyItem pratica;
	private Practices entrega;

	@BeforeEach
	public void setUp() {
		MockitoAnnotations.initMocks(this);

		model = new ExtendedModelMap();

		student = new User("maria", "senha1234", "maria@mail.com", true);
		student.setUserID(2);

		teacher = new User("carlos", "senha1234", "carlos@mail.com", false);
		teacher.setUserID(3);

		course = new Course("Qualidade de Software", "Curso de qualidade");
		course.setInternalName(COURSE_NAME);
		course.setCourseID(100L);

		subject = new Subject("Teste de Unidade");
		subject.setCourse(course);
		subject.setSubjectID(200L);
		subject.setNumberModules(2);
		course.getSubjects().add(subject);

		itemDeEstudo = new StudyItem("pdf", "Aula 1", 1, "aula1.pdf", "aula1.pdf");
		itemDeEstudo.setStudyItemID(10);

		pratica = new StudyItem("pdf", "Exercício 1", 1, "ex1.pdf", "ex1.pdf");
		pratica.setStudyItemID(11);
		pratica.setPractice(true);

		entrega = new Practices("Entrega 1");
		entrega.setPracticeID(20);
		entrega.setOriginalName("entrega.pdf");
		entrega.setStudyItem(pratica);
		entrega.setOwner(student);
		pratica.getPractices().add(entrega);

		subject.getStudyItemsList().addAll(Arrays.asList(itemDeEstudo, pratica));

		when(courseRepository.findByInternalName(COURSE_NAME)).thenReturn(course);
		when(subjectService.checkForSubject(teacher, COURSE_NAME, SUBJECT_NAME)).thenReturn(subject);
	}

	// ---- allCourses: página da disciplina ----

	@Test
	public void allCourses_studentSeesModulesPracticesAndTeachers() {
		course.getInscribedUsers().add(student);
		subject.getTeachers().add(teacher);
		User outroAluno = new User("joao", "senha1234", "joao@mail.com", true);
		outroAluno.setUserID(9);
		Practices entregaAlheia = new Practices("Entrega alheia");
		entregaAlheia.setPracticeID(21);
		entregaAlheia.setOwner(outroAluno);
		pratica.getPractices().add(0, entregaAlheia);

		StudyItem segundaPratica = new StudyItem("pdf", "Exercício 2", 2, "ex2.pdf", "ex2.pdf");
		segundaPratica.setStudyItemID(12);
		segundaPratica.setPractice(true);
		Practices segundaEntrega = new Practices("Entrega 2");
		segundaEntrega.setPracticeID(22);
		segundaEntrega.setOwner(student);
		segundaEntrega.setStudyItem(segundaPratica);
		segundaPratica.getPractices().add(segundaEntrega);
		List<StudyItem> modulo1 = Arrays.asList(itemDeEstudo);
		List<StudyItem> modulo2 = new ArrayList<>();
		List<StudyItem> praticas = Arrays.asList(pratica, segundaPratica);

		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		PageRequest pagina = new PageRequest(1, 10);
		when(subjectService.getStudyItems(subject, 1, pagina)).thenReturn(new PageImpl<>(modulo1));
		when(subjectService.getStudyItems(subject, 2, pagina)).thenReturn(new PageImpl<>(modulo2));
		when(subjectService.getPractices(subject)).thenReturn(praticas);

		assertEquals(SUBJECT_PAGE, controller.allCourses(model, null, COURSE_NAME, SUBJECT_NAME, 1));
		assertEquals(false, model.asMap().get("isTeacher"));
		assertEquals(Arrays.asList(modulo1, modulo2), model.asMap().get("allStudyItems"));
		assertEquals(praticas, model.asMap().get("studyItemPractices"));
		assertEquals(Arrays.asList(Arrays.asList(pratica, entrega), Arrays.asList(segundaPratica, segundaEntrega)),
				model.asMap().get("studentPractices"));
		assertEquals(Arrays.asList(teacher), model.asMap().get("usersToShowList"));
		verifyZeroInteractions(practicesRepository, studyItemRepository);
	}

	@Test
	public void allCourses_studentWithoutSubmissionGetsANotPresentedPractice() {
		course.getInscribedUsers().add(student);
		pratica.getPractices().clear(); // aluno ainda não entregou nada
		Practices nova = new Practices("Not Presented", "Not Presented");
		nova.setPracticeID(30);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		when(subjectService.getStudyItems(eq(subject), org.mockito.Matchers.anyInt(),
				any(PageRequest.class)))
					.thenReturn(new PageImpl<>(new ArrayList<StudyItem>()));
		when(subjectService.getPractices(subject)).thenReturn(new ArrayList<>(Arrays.asList(pratica)));
		// O stub viabiliza a montagem do modelo. A identidade no JPA é o foco da issue #16.
		when(practicesRepository.count()).thenReturn(1L);
		when(practicesRepository.getOne(1L)).thenReturn(nova);

		controller.allCourses(model, null, COURSE_NAME, SUBJECT_NAME, 0);

		// o sistema cria e persiste uma prática "Not Presented" ao visitar a página
		ArgumentCaptor<Practices> criada = ArgumentCaptor.forClass(Practices.class);
		verify(practicesRepository).save(criada.capture());
		assertSame(student, criada.getValue().getOwner());
		assertSame(pratica, criada.getValue().getStudyItem());
		assertEquals("Not Presented", criada.getValue().getPracticeName());
		assertFalse(criada.getValue().isPresented());
		verify(studyItemRepository).save(pratica);
		assertTrue(pratica.getPractices().contains(nova));

		List<?> studentPractices = (List<?>) model.asMap().get("studentPractices");
		assertEquals(Arrays.asList(pratica, (Object) nova), studentPractices.get(0));
	}

	@Test
	public void allCourses_teacherSeesTheStudentList() {
		course.getInscribedUsers().addAll(Arrays.asList(teacher, student));
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		when(subjectService.getStudyItems(eq(subject), org.mockito.Matchers.anyInt(),
				any(PageRequest.class)))
						.thenReturn(new PageImpl<>(new ArrayList<StudyItem>()));
		when(subjectService.getPractices(subject)).thenReturn(new ArrayList<>(Arrays.asList(pratica)));

		String view = controller.allCourses(model, null, COURSE_NAME, SUBJECT_NAME, 0);

		assertEquals(SUBJECT_PAGE, view);
		assertEquals(true, model.asMap().get("isTeacher"));

		// professor vê os alunos inscritos (ele próprio é removido da lista)
		List<?> usersToShow = (List<?>) model.asMap().get("usersToShowList");
		assertEquals(Arrays.asList(student), usersToShow);

		// professor não recebe a lista de práticas próprias
		assertNull(model.asMap().get("studentPractices"));
	}

	@Test
	public void allCourses_nonInscribedUserGetsTheErrorPage() {
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		String view = controller.allCourses(model, null, COURSE_NAME, SUBJECT_NAME, 0);

		assertEquals(ERROR_VIEW, view);
	}

	// Caracterização: curso inexistente -> NPE em course.getInscribedUsers().
	// Caracterização do HTTP 500 registrado na Entrega 1 para a rota do Moodle.
	@Test
	public void allCourses_unknownCourseThrowsNullPointerException() {
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		when(courseRepository.findByInternalName("inexistente")).thenReturn(null);

		assertThrows(NullPointerException.class,
				() -> controller.allCourses(model, null, "inexistente", SUBJECT_NAME, 0));
	}

	// Caracterização: disciplina inexistente -> NPE em subject.getInternalName()
	// depois do bloco if (subject != null). Reproduzido em execução (HTTP 500).
	// Sem issue própria no GitHub; documentado no relatório de execução
	// (docs/casos-de-teste-manuais-praticas-moodle.md).
	@Test
	public void allCourses_unknownSubjectThrowsNullPointerException() {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		assertThrows(NullPointerException.class,
				() -> controller.allCourses(model, null, COURSE_NAME, "disciplina-inexistente", 0));
	}

	// ---- moduleAction: adicionar/remover módulo ----

	@Test
	public void moduleAction_teacherOfTheSubjectAddsAModule() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		ModelAndView mav = chamarPrivado("moduleAction", "add", COURSE_NAME, SUBJECT_NAME, null);

		verify(subjectService).addModule(subject);
		assertEquals("redirect:/moodle/" + COURSE_NAME + "/" + SUBJECT_NAME, mav.getViewName());
	}

	@Test
	public void moduleAction_teacherDeletesAModule() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		assertRedirect(chamarPrivado("moduleAction", "delete", COURSE_NAME, SUBJECT_NAME, 1));

		verify(subjectService).deleteModule(subject, 1);
	}

	@Test
	public void moduleAction_deleteWithoutModuleNumberDoesNothing() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		chamarPrivado("moduleAction", "delete", COURSE_NAME, SUBJECT_NAME, null);

		verify(subjectService, never()).deleteModule(eq(subject), org.mockito.Matchers.anyInt());
	}

	@Test
	public void moduleAction_studentCannotAddOrDeleteModules() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		chamarPrivado("moduleAction", "add", COURSE_NAME, SUBJECT_NAME, null);
		chamarPrivado("moduleAction", "delete", COURSE_NAME, SUBJECT_NAME, 1);

		verify(subjectService, never()).addModule(subject);
		verify(subjectService, never()).deleteModule(eq(subject), org.mockito.Matchers.anyInt());
	}

	@Test
	public void moduleAction_invalidOptionDoesNothing() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		chamarPrivado("moduleAction", "rename", COURSE_NAME, SUBJECT_NAME, null);

		verify(subjectService, never()).addModule(subject);
		verify(subjectService, never()).deleteModule(eq(subject), org.mockito.Matchers.anyInt());
	}

	@Test
	public void moduleAction_anonymousUserDoesNothing() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(null);

		chamarPrivado("moduleAction", "add", COURSE_NAME, SUBJECT_NAME, null);

		verify(subjectService, never()).addModule(subject);
	}

	@Test
	public void moduleAction_teacherOutsideSubjectCannotAddModule() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		assertRedirect(chamarPrivado("moduleAction", "add", COURSE_NAME, SUBJECT_NAME, null));

		verify(subjectService, never()).addModule(any(Subject.class));
		verify(subjectService, never()).deleteModule(any(Subject.class), org.mockito.Matchers.anyInt());
	}

	// ---- uploadStudyItem: upload de item de estudo ----

	@Test
	public void uploadStudyItem_teacherOfTheSubjectUploadsAFile() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "aula2.pdf", "application/pdf",
				"conteudo".getBytes());

		assertRedirect(chamarPrivado("uploadStudyItem", COURSE_NAME, SUBJECT_NAME, 2, "Aula 2", "pdf", arquivo));

		verify(studyItemService).createStudyItem(arquivo, subject, 2, "pdf", "Aula 2");
	}

	@Test
	public void uploadStudyItem_emptyNameDoesNothing() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "aula2.pdf", "application/pdf",
				"conteudo".getBytes());

		chamarPrivado("uploadStudyItem", COURSE_NAME, SUBJECT_NAME, 2, "", "pdf", arquivo);

		verifyZeroInteractions(studyItemService);
	}

	@Test
	public void uploadStudyItem_studentCannotUpload() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "aula2.pdf", "application/pdf",
				"conteudo".getBytes());

		chamarPrivado("uploadStudyItem", COURSE_NAME, SUBJECT_NAME, 2, "Aula 2", "pdf", arquivo);

		verifyZeroInteractions(studyItemService);
	}

	// Caracterização da fragilidade latente: usuário anônimo -> NPE em user.isStudent() (os outros
	// métodos verificam user != null, este não). Em execução a segurança do Spring
	// intercepta anônimos (302 -> /login); o NPE só ocorre se a configuração mudar.
	// Sem issue própria no GitHub; documentado no relatório de execução
	// (docs/casos-de-teste-manuais-praticas-moodle.md).
	@Test
	public void uploadStudyItem_anonymousUserThrowsNullPointerException() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(null);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "aula2.pdf", "application/pdf",
				"conteudo".getBytes());

		assertThrows(NullPointerException.class,
				() -> chamarPrivado("uploadStudyItem", COURSE_NAME, SUBJECT_NAME, 2, "Aula 2", "pdf", arquivo));
	}

	@Test
	public void uploadStudyItem_emptyFileDoesNotCreateItem() throws Exception {
		subject.getTeachers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		MockMultipartFile vazio = new MockMultipartFile("itemFile", new byte[0]);

		assertRedirect(chamarPrivado("uploadStudyItem", COURSE_NAME, SUBJECT_NAME, 2, "Aula 2", "pdf", vazio));

		verifyZeroInteractions(studyItemService);
	}

	@Test
	public void uploadStudyItem_teacherOutsideSubjectCannotCreateItem() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		assertRedirect(chamarPrivado("uploadStudyItem", COURSE_NAME, SUBJECT_NAME, 2, "Aula 2", "pdf", arquivoPdf()));

		verifyZeroInteractions(studyItemService);
	}

	// ---- getStudyItemFile: download de item ou prática ----

	@Test
	public void downloadStudyItem_userInscribedDownloadsTheFile() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		byte[] conteudo = "conteudo-do-item".getBytes();
		Path arquivo = criarArquivoTemporario(conteudo);
		when(studyItemService.getStudyItemFile(100L, 200L, 10L)).thenReturn(arquivo);

		MockHttpServletResponse res = new MockHttpServletResponse();
		chamarPrivado("getStudyItemFile", COURSE_NAME, SUBJECT_NAME, 10L, Optional.empty(), res);

		assertDownload(res, "aula1.pdf", conteudo);
	}

	@Test
	public void downloadPractice_studentDownloadsOwnPractice() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		byte[] conteudo = "conteudo-da-pratica".getBytes();
		Path arquivo = criarArquivoTemporario(conteudo);
		when(practicesService.getPracticeFile(pratica, entrega)).thenReturn(arquivo);

		MockHttpServletResponse res = new MockHttpServletResponse();
		chamarPrivado("getStudyItemFile", COURSE_NAME, SUBJECT_NAME, 11L, Optional.of(20L), res);

		assertDownload(res, "entrega.pdf", conteudo);
	}

	@Test
	public void downloadPractice_studentCannotDownloadAnotherStudentsPractice() throws Exception {
		course.getInscribedUsers().add(student);
		User outroAluno = new User("joao", "senha1234", "joao@mail.com", true);
		outroAluno.setUserID(9);
		entrega.setOwner(outroAluno);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		MockHttpServletResponse res = new MockHttpServletResponse();
		chamarPrivado("getStudyItemFile", COURSE_NAME, SUBJECT_NAME, 11L, Optional.of(20L), res);

		// nada é escrito na resposta e o arquivo do serviço não é consultado
		assertEquals(0, res.getContentAsByteArray().length);
		verifyZeroInteractions(practicesService, studyItemService);
	}

	@Test
	public void downloadStudyItem_unknownCourseDoesNothing() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		when(courseRepository.findByInternalName("inexistente")).thenReturn(null);

		MockHttpServletResponse res = new MockHttpServletResponse();
		chamarPrivado("getStudyItemFile", "inexistente", SUBJECT_NAME, 10L, Optional.empty(), res);

		assertEquals(0, res.getContentAsByteArray().length);
		assertNull(res.getHeader("Content-Disposition"));
		verifyZeroInteractions(practicesService, studyItemService);
	}

	@Test
	public void downloadPractice_teacherDownloadsStudentsSubmission() throws Exception {
		course.getInscribedUsers().add(teacher);
		subject.getTeachers().add(teacher);
		course.getSubjects().add(0, new Subject("Outra Disciplina"));
		Practices outraEntrega = new Practices("Outra entrega");
		outraEntrega.setPracticeID(21);
		pratica.getPractices().add(0, outraEntrega);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		byte[] conteudo = {1, 2, 3};
		when(practicesService.getPracticeFile(pratica, entrega)).thenReturn(criarArquivoTemporario(conteudo));

		MockHttpServletResponse res = new MockHttpServletResponse();
		chamarPrivado("getStudyItemFile", COURSE_NAME, SUBJECT_NAME, 11L, Optional.of(20L), res);

		assertDownload(res, "entrega.pdf", conteudo);
		verify(practicesService).getPracticeFile(pratica, entrega);
	}

	@Test
	public void downloadStudyItem_userWithoutEnrollmentCannotAccessFile() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		assertNoDownload(10L, Optional.empty());
	}

	@Test
	public void downloadStudyItem_unknownItemCannotAccessFile() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		assertNoDownload(99L, Optional.empty());
	}

	@Test
	public void downloadPractice_unknownSubmissionCannotAccessFile() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		assertNoDownload(11L, Optional.of(99L));
	}

	// ---- modifyStudyItem: salvar/excluir item ----

	@Test
	public void modifyStudyItem_saveButtonUpdatesTheItem() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		when(subjectService.getStudyItem(subject, 10L)).thenReturn(itemDeEstudo);

		assertRedirect(chamarPrivado("modifyStudyItem", COURSE_NAME, SUBJECT_NAME, 10L, "Aula 1 renomeada", "video", "save", null));

		ArgumentCaptor<StudyItem> salvo = ArgumentCaptor.forClass(StudyItem.class);
		verify(studyItemService).modifyStudyItem(eq(itemDeEstudo), salvo.capture());
		assertEquals("Aula 1 renomeada", salvo.getValue().getName());
		assertEquals("file-video", salvo.getValue().getType());
	}

	@Test
	public void modifyStudyItem_deleteButtonRemovesANonPracticeItem() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		when(subjectService.getStudyItem(subject, 10L)).thenReturn(itemDeEstudo);

		assertRedirect(chamarPrivado("modifyStudyItem", COURSE_NAME, SUBJECT_NAME, 10L, "x", "x", null, "delete"));

		verify(studyItemService).deleteStudyItem(itemDeEstudo);
	}

	@Test
	public void modifyStudyItem_deletePracticeDetachesSubmissionsAndDeletesEverything() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		when(subjectService.getStudyItem(subject, 11L)).thenReturn(pratica);
		Practices segundaEntrega = new Practices("Entrega 2");
		segundaEntrega.setPracticeID(21);
		segundaEntrega.setOwner(teacher);
		segundaEntrega.setStudyItem(pratica);
		pratica.getPractices().add(segundaEntrega);

		assertRedirect(chamarPrivado("modifyStudyItem", COURSE_NAME, SUBJECT_NAME, 11L, "x", "x", null, "delete"));

		// as entregas são desvinculadas antes da remoção
		assertNull(entrega.getStudyItem());
		assertNull(entrega.getOwner());
		assertNull(segundaEntrega.getStudyItem());
		assertNull(segundaEntrega.getOwner());
		assertTrue(pratica.getPractices().isEmpty());
		verify(studyItemRepository).delete(pratica);

		verify(practicesRepository).delete(Arrays.asList(entrega, segundaEntrega));
	}

	@Test
	public void modifyStudyItem_noButtonDoesNothing() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);
		when(subjectService.getStudyItem(subject, 10L)).thenReturn(itemDeEstudo);

		chamarPrivado("modifyStudyItem", COURSE_NAME, SUBJECT_NAME, 10L, "novo", "video", null, null);

		verifyZeroInteractions(studyItemService, studyItemRepository, practicesRepository);
	}

	@Test
	public void modifyStudyItem_unknownItemDoesNotDeleteItems() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		assertRedirect(chamarPrivado("modifyStudyItem", COURSE_NAME, SUBJECT_NAME, 99L, "x", "x", null, "delete"));

		verifyZeroInteractions(studyItemService, studyItemRepository, practicesRepository);
	}

	// ---- updateCalificationPractice: professor dá nota ----

	@Test
	public void updateCalification_teacherSetsTheGrade() throws Exception {
		assertTeacherCanSetGrade(8.5);
	}

	@Test
	public void updateCalification_studentCannotSetGrades() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		when(subjectService.checkForSubject(student, COURSE_NAME, SUBJECT_NAME)).thenReturn(subject);

		assertRedirect(chamarPrivado("updateCalificationPractice", COURSE_NAME, SUBJECT_NAME, 11L, 20L, 8.5));

		assertEquals(0.0, entrega.getCalification(), 0.001);
		assertFalse(entrega.isCorrected());
		verifyZeroInteractions(practicesRepository);
	}

	@Test
	public void updateCalification_teacherCanSetMinimumGrade() throws Exception {
		assertTeacherCanSetGrade(0.0);
	}

	@Test
	public void updateCalification_teacherCanSetMaximumGrade() throws Exception {
		assertTeacherCanSetGrade(10.0);
	}

	@Test
	public void updateCalification_unknownSubmissionDoesNotChangeGrades() throws Exception {
		course.getInscribedUsers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		assertRedirect(chamarPrivado("updateCalificationPractice", COURSE_NAME, SUBJECT_NAME, 11L, 99L, 8.5));

		assertGradeUnchanged();
	}

	// ---- modifyPractice: aluno renomeia/reenvia a prática ----

	@Test
	public void modifyPractice_studentRenamesAndUploadsTheFile() throws Exception {
		course.getInscribedUsers().add(student);
		course.getSubjects().add(0, new Subject("Outra Disciplina"));
		Practices outraEntrega = new Practices("Outra entrega");
		outraEntrega.setPracticeID(21);
		pratica.getPractices().add(0, outraEntrega);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "entrega-final.pdf", "application/pdf",
				"minha entrega".getBytes());

		assertRedirect(chamarPrivado("modifyPractice", COURSE_NAME, SUBJECT_NAME, 11L, 20L, "Entrega final", arquivo));

		assertEquals("Entrega final", entrega.getPracticeName());
		assertTrue(entrega.isPresented());
		assertEquals("Outra entrega", outraEntrega.getPracticeName());
		assertFalse(outraEntrega.isPresented());
		verify(practicesRepository).save(entrega);
		verify(practicesService).createSubmissionFile(student, pratica, entrega, arquivo);
	}

	@Test
	public void modifyPractice_emptyNameDoesNothing() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		MockMultipartFile arquivo = new MockMultipartFile("itemFile", "entrega-final.pdf", "application/pdf",
				"minha entrega".getBytes());

		chamarPrivado("modifyPractice", COURSE_NAME, SUBJECT_NAME, 11L, 20L, "", arquivo);

		assertEquals("Entrega 1", entrega.getPracticeName());
		assertFalse(entrega.isPresented());
		verifyZeroInteractions(practicesRepository, practicesService);
	}

	@Test
	public void modifyPractice_teacherCannotModifyAPractice() throws Exception {
		course.getInscribedUsers().add(teacher);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		chamarPrivado("modifyPractice", COURSE_NAME, SUBJECT_NAME, 11L, 20L, "Tentativa", arquivoPdf());

		assertEquals("Entrega 1", entrega.getPracticeName());
		assertFalse(entrega.isPresented());
		verifyZeroInteractions(practicesRepository, practicesService);
	}

	@Test
	public void modifyPractice_studentWithoutEnrollmentCannotSubmit() throws Exception {
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		assertNoSubmissionChange(20L);
	}

	@Test
	public void modifyPractice_unknownSubmissionDoesNotChangeExistingSubmission() throws Exception {
		course.getInscribedUsers().add(student);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);

		assertNoSubmissionChange(99L);
	}

	@Test
	public void modifyPractice_renameOfExistingSubmissionDoesNotReplaceFile() throws Exception {
		course.getInscribedUsers().add(student);
		entrega.setPresented(true);
		when(sessionUserComponent.getLoggedUser()).thenReturn(student);
		MockMultipartFile vazio = new MockMultipartFile("itemFile", new byte[0]);

		assertRedirect(chamarPrivado("modifyPractice", COURSE_NAME, SUBJECT_NAME, 11L, 20L, "Novo nome", vazio));

		assertEquals("Novo nome", entrega.getPracticeName());
		assertEquals("entrega.pdf", entrega.getOriginalName());
		verify(practicesRepository).save(entrega);
		verifyZeroInteractions(practicesService);
	}

	// ---- auxiliares ----

	private void assertRedirect(ModelAndView mav) {
		assertEquals("redirect:/moodle/" + COURSE_NAME + "/" + SUBJECT_NAME, mav.getViewName());
	}

	private void assertDownload(MockHttpServletResponse res, String nome, byte[] conteudo) {
		assertArrayEquals(conteudo, res.getContentAsByteArray());
		String disposition = res.getHeader("Content-Disposition");
		assertNotNull(disposition);
		assertTrue(disposition.startsWith("attachment"));
		assertTrue(disposition.endsWith(nome));
		assertEquals("application/octet-stream", res.getContentType());
		assertEquals(Integer.toString(conteudo.length), res.getHeader("Content-Length"));
	}

	private void assertNoDownload(long itemId, Optional<Long> entregaId) throws Exception {
		MockHttpServletResponse res = new MockHttpServletResponse();

		chamarPrivado("getStudyItemFile", COURSE_NAME, SUBJECT_NAME, itemId, entregaId, res);

		assertEquals(0, res.getContentAsByteArray().length);
		assertNull(res.getHeader("Content-Disposition"));
		verifyZeroInteractions(practicesService, studyItemService);
	}

	private void assertTeacherCanSetGrade(double nota) throws Exception {
		course.getInscribedUsers().addAll(Arrays.asList(teacher, student));
		subject.getTeachers().add(teacher);
		entrega.setCalification(7.0);
		when(sessionUserComponent.getLoggedUser()).thenReturn(teacher);

		assertRedirect(chamarPrivado("updateCalificationPractice", COURSE_NAME, SUBJECT_NAME, 11L, 20L, nota));

		assertEquals(nota, entrega.getCalification(), 0.001);
		assertTrue(entrega.isCorrected());
		verify(practicesRepository).save(entrega);
	}

	private void assertGradeUnchanged() {
		assertEquals(0.0, entrega.getCalification(), 0.001);
		assertFalse(entrega.isCorrected());
		verifyZeroInteractions(practicesRepository);
	}

	private void assertNoSubmissionChange(long entregaId) throws Exception {
		assertRedirect(chamarPrivado("modifyPractice", COURSE_NAME, SUBJECT_NAME, 11L, entregaId, "Novo nome", arquivoPdf()));

		assertEquals("Entrega 1", entrega.getPracticeName());
		assertFalse(entrega.isPresented());
		verifyZeroInteractions(practicesRepository, practicesService);
	}

	private MockMultipartFile arquivoPdf() {
		return new MockMultipartFile("itemFile", "arquivo.pdf", "application/pdf", new byte[] {1, 2, 3});
	}

	private Path criarArquivoTemporario(byte[] conteudo) throws IOException {
		Path arquivo = pastaTemporaria.resolve("teste-download.bin");
		Files.write(arquivo, conteudo);
		return arquivo;
	}

	// Os métodos de mutação do controller são private, então vão por reflexão.
	// O método é escolhido pelo nome e pelo número de argumentos.
	@SuppressWarnings("unchecked")
	private <T> T chamarPrivado(String nome, Object... args) throws Exception {
		for (Method m : MoodleController.class.getDeclaredMethods()) {
			if (m.getName().equals(nome) && m.getParameterTypes().length == args.length) {
				m.setAccessible(true);
				try {
					return (T) m.invoke(controller, args);
				} catch (InvocationTargetException e) {
					if (e.getCause() instanceof Exception) {
						throw (Exception) e.getCause();
					}
					throw e;
				}
			}
		}
		throw new IllegalArgumentException("Método não encontrado: " + nome);
	}
}
