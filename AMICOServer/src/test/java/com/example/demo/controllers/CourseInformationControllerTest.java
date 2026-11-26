package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.web.servlet.view.RedirectView;

import com.example.demo.course.Course;
import com.example.demo.course.CourseRepository;
import com.example.demo.course.CourseService;
import com.example.demo.skill.Skill;
import com.example.demo.subject.Subject;
import com.example.demo.user.SessionUserComponent;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;

/**
 * Testes unitários de CourseInformationController.addCourseToUser
 * (inscrição de um usuário em um curso).
 *
 * CourseRepository, UserRepository, SessionUserComponent, Course e User são
 * mocks: nenhum teste usa banco de dados, sessão web ou contexto do Spring.
 *
 * O método guarda a mensagem de erro em campos do controller (message e error)
 * e quem a mostra é course(). Por isso os testes de mensagem chamam course()
 * logo depois, do mesmo jeito que o navegador faz após o redirecionamento.
 */
class CourseInformationControllerTest {

    private static final String NOME_INTERNO = "java-basico";
    private static final String URL_DO_CURSO = "/course/{internalName}";
    private static final String URL_DO_CURSO_COM_ERRO = "/course/{internalName}.html";

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SessionUserComponent sessionUserComponent;

    @Mock
    private CourseService courseService;

    @InjectMocks
    private CourseInformationController controller;

    private Model model;

    /** Curso em que o usuário tenta se inscrever (id 1, com 5 inscritos). */
    private Course curso;
    private User usuario;

    // Listas que os mocks devolvem; os testes as preenchem conforme o cenário
    private List<User> inscritosNoCurso;
    private List<Course> cursosDoUsuario;
    private List<Course> cursosConcluidos;

    @BeforeEach
    void preparar() {
        MockitoAnnotations.initMocks(this);
        model = new ExtendedModelMap();

        curso = cursoComId(1L);
        when(curso.getNumberOfUsers()).thenReturn(5);
        inscritosNoCurso = new ArrayList<User>();
        when(curso.getInscribedUsers()).thenReturn(inscritosNoCurso);
        when(courseRepository.findByInternalName(NOME_INTERNO)).thenReturn(curso);

        usuario = mock(User.class);
        when(usuario.getInternalName()).thenReturn("ana");
        cursosDoUsuario = new ArrayList<Course>();
        cursosConcluidos = new ArrayList<Course>();
        when(usuario.getInscribedCourses()).thenReturn(cursosDoUsuario);
        when(usuario.getCompletedCourses()).thenReturn(cursosConcluidos);
    }

    // ---------- helpers ----------

    private Course cursoComId(long id) {
        Course c = mock(Course.class);
        when(c.getCourseID()).thenReturn(id);
        return c;
    }

    private void usuarioLogado() {
        when(sessionUserComponent.isLoggedUser()).thenReturn(true);
        when(sessionUserComponent.getLoggedUser()).thenReturn(usuario);
    }

    private RedirectView inscrever() {
        return controller.addCourseToUser(model, NOME_INTERNO);
    }

    /** Abre a página do curso, que é onde a mensagem e o erro aparecem. */
    private Model paginaDoCurso() {
        when(curso.getStartDate()).thenReturn(new java.sql.Date(0L));
        when(curso.getEndDate()).thenReturn(new java.sql.Date(0L));
        Model pagina = new ExtendedModelMap();
        controller.course(pagina, NOME_INTERNO);
        return pagina;
    }

    private void assertNadaFoiSalvo() {
        verify(userRepository, never()).save(usuario);
        verify(courseRepository, never()).save(curso);
        verify(curso, never()).setNumberOfUsers(6);
    }

    // ---------- visitante sem login ----------

    @Test
    void visitanteSemLogin_voltaParaAPaginaDoCurso() {
        when(sessionUserComponent.isLoggedUser()).thenReturn(false);

        RedirectView resposta = inscrever();

        assertEquals(URL_DO_CURSO, resposta.getUrl());
    }

    @Test
    void visitanteSemLogin_naoConsultaNemSalvaNada() {
        when(sessionUserComponent.isLoggedUser()).thenReturn(false);

        inscrever();

        verify(courseRepository, never()).findByInternalName(NOME_INTERNO);
        assertNadaFoiSalvo();
    }

    @Test
    void visitanteSemLogin_paginaDoCursoMostraAvisoDeLogin() {
        when(sessionUserComponent.isLoggedUser()).thenReturn(false);
        inscrever();

        Model pagina = paginaDoCurso();

        assertEquals(Boolean.TRUE, pagina.asMap().get("error"));
        String mensagem = (String) pagina.asMap().get("message");
        assertTrue(mensagem.startsWith("To register for a course it is necessary to be logged into the system."));
    }

    // ---------- inscrição com sucesso ----------

    @Test
    void usuarioSemHistorico_inscreveEVaiParaOPerfil() {
        usuarioLogado();

        RedirectView resposta = inscrever();

        assertEquals("/profile/ana", resposta.getUrl());
    }

    @Test
    void usuarioSemHistorico_salvaUsuarioECurso() {
        usuarioLogado();

        inscrever();

        verify(userRepository).save(usuario);
        verify(courseRepository).save(curso);
    }

    @Test
    void usuarioSemHistorico_somaUmAoNumeroDeUsuariosDoCurso() {
        usuarioLogado();

        inscrever();

        verify(curso).setNumberOfUsers(6);
    }

    @Test
    @SuppressWarnings({ "rawtypes", "unchecked" })
    void usuarioSemHistorico_cursoEntraNaListaDeCursosDoUsuario() {
        usuarioLogado();

        inscrever();

        ArgumentCaptor<List> capturado = ArgumentCaptor.forClass(List.class);
        verify(usuario).setInscribedCourses(capturado.capture());
        assertEquals(Arrays.asList(curso), capturado.getValue());
    }

    @Test
    @SuppressWarnings({ "rawtypes", "unchecked" })
    void usuarioSemHistorico_usuarioEntraNaListaDeInscritosDoCurso() {
        usuarioLogado();

        inscrever();

        ArgumentCaptor<List> capturado = ArgumentCaptor.forClass(List.class);
        verify(curso).setInscribedUsers(capturado.capture());
        assertEquals(Arrays.asList(usuario), capturado.getValue());
    }

    @Test
    @SuppressWarnings({ "rawtypes", "unchecked" })
    void listasVaziasImutaveis_inscreveSemAlterarAsListasOriginais() {
        // Curso e usuário sem histórico podem devolver listas vazias imutáveis.
        // O método deve criar listas novas em vez de adicionar nas originais.
        usuarioLogado();
        when(curso.getInscribedUsers()).thenReturn(Collections.<User>emptyList());
        when(usuario.getInscribedCourses()).thenReturn(Collections.<Course>emptyList());
        when(usuario.getCompletedCourses()).thenReturn(Collections.<Course>emptyList());

        RedirectView resposta = inscrever();

        assertEquals("/profile/ana", resposta.getUrl());
        ArgumentCaptor<List> cursos = ArgumentCaptor.forClass(List.class);
        verify(usuario).setInscribedCourses(cursos.capture());
        assertEquals(Arrays.asList(curso), cursos.getValue());
        ArgumentCaptor<List> inscritos = ArgumentCaptor.forClass(List.class);
        verify(curso).setInscribedUsers(inscritos.capture());
        assertEquals(Arrays.asList(usuario), inscritos.getValue());
    }

    @Test
    void usuarioComOutrasInscricoes_mantemAsAnterioresEAdicionaOCursoNoFim() {
        usuarioLogado();
        Course outro = cursoComId(2L);
        cursosDoUsuario.add(outro);
        User outroUsuario = mock(User.class);
        inscritosNoCurso.add(outroUsuario);

        RedirectView resposta = inscrever();

        assertEquals("/profile/ana", resposta.getUrl());
        assertEquals(Arrays.asList(outro, curso), cursosDoUsuario);
        assertEquals(Arrays.asList(outroUsuario, usuario), inscritosNoCurso);
        verify(usuario).setInscribedCourses(cursosDoUsuario);
        verify(curso).setInscribedUsers(inscritosNoCurso);
    }

    @Test
    void usuarioQueConcluiuOutroCurso_aindaPodeSeInscreverNesteCurso() {
        usuarioLogado();
        Course concluido = cursoComId(3L);
        cursosDoUsuario.add(concluido);
        cursosConcluidos.add(concluido);

        RedirectView resposta = inscrever();

        assertEquals("/profile/ana", resposta.getUrl());
        assertEquals(Arrays.asList(concluido, curso), cursosDoUsuario);
        verify(userRepository).save(usuario);
    }

    // ---------- já inscrito ----------

    @Test
    void usuarioJaInscritoNoCurso_voltaParaAPaginaComMensagem() {
        usuarioLogado();
        cursosDoUsuario.add(curso);

        RedirectView resposta = inscrever();

        assertEquals(URL_DO_CURSO_COM_ERRO, resposta.getUrl());
        Model pagina = paginaDoCurso();
        assertEquals(Boolean.TRUE, pagina.asMap().get("error"));
        assertEquals("You are already registered in this course.", pagina.asMap().get("message"));
    }

    @Test
    void usuarioJaInscrito_cursoNaSegundaPosicaoDaLista_tambemEhEncontrado() {
        usuarioLogado();
        cursosDoUsuario.add(cursoComId(2L));
        cursosDoUsuario.add(curso);

        RedirectView resposta = inscrever();

        assertEquals(URL_DO_CURSO_COM_ERRO, resposta.getUrl());
        assertEquals("You are already registered in this course.", paginaDoCurso().asMap().get("message"));
    }

    @Test
    void usuarioJaInscrito_naoSalvaNadaENaoMudaAsListas() {
        usuarioLogado();
        cursosDoUsuario.add(curso);

        inscrever();

        assertNadaFoiSalvo();
        assertEquals(Arrays.asList(curso), cursosDoUsuario);
        assertTrue(inscritosNoCurso.isEmpty());
    }

    @Test
    void usuarioQueConcluiuOutroCursoMasJaEstaInscritoNeste_mostraMensagemDeInscrito() {
        usuarioLogado();
        cursosDoUsuario.add(curso);
        cursosConcluidos.add(cursoComId(3L));

        inscrever();

        assertEquals("You are already registered in this course.", paginaDoCurso().asMap().get("message"));
    }

    // ---------- já concluiu ----------

    @Test
    void usuarioQueJaConcluiuOCurso_voltaParaAPaginaComMensagemDeConcluido() {
        usuarioLogado();
        // na aplicação real, um curso concluído também está na lista de inscritos
        cursosDoUsuario.add(curso);
        cursosConcluidos.add(curso);

        RedirectView resposta = inscrever();

        assertEquals(URL_DO_CURSO_COM_ERRO, resposta.getUrl());
        Model pagina = paginaDoCurso();
        assertEquals(Boolean.TRUE, pagina.asMap().get("error"));
        assertEquals("You have already completed this course.", pagina.asMap().get("message"));
    }

    @Test
    void usuarioQueJaConcluiuOCurso_naoSalvaNada() {
        usuarioLogado();
        cursosDoUsuario.add(curso);
        cursosConcluidos.add(curso);

        inscrever();

        assertNadaFoiSalvo();
    }

    // ---------- estado guardado no controller ----------

    @Test
    void mensagemDeErroSoApareceUmaVez_depoisOErroEhLimpo() {
        when(sessionUserComponent.isLoggedUser()).thenReturn(false);
        inscrever();

        Model primeiraVisita = paginaDoCurso();
        Model segundaVisita = paginaDoCurso();

        assertEquals(Boolean.TRUE, primeiraVisita.asMap().get("error"));
        assertEquals(Boolean.FALSE, segundaVisita.asMap().get("error"));
    }

    // ---------- página do curso: course() ----------

    @Test
    void paginaDoCurso_mostraOsDadosDoCurso() {
        when(curso.getName()).thenReturn("Java Básico");
        when(curso.getCourseDescription()).thenReturn("Curso de Java");
        when(curso.getOriginalName()).thenReturn("java.jpg");

        Model pagina = paginaDoCurso();

        assertEquals("Java Básico", pagina.asMap().get("courseName"));
        assertEquals("Curso de Java", pagina.asMap().get("courseDescription"));
        assertEquals("java.jpg", pagina.asMap().get("urlImage"));
        assertEquals(1L, pagina.asMap().get("courseID"));
    }

    @Test
    void paginaDoCurso_semInscricaoAntes_naoMostraErro() {
        Model pagina = paginaDoCurso();

        assertEquals(Boolean.FALSE, pagina.asMap().get("error"));
    }

    @Test
    void paginaDoCurso_devolveATemplateDoCurso() {
        when(curso.getStartDate()).thenReturn(new java.sql.Date(0L));
        when(curso.getEndDate()).thenReturn(new java.sql.Date(0L));

        assertEquals("HTML/CourseInformation/course", controller.course(model, NOME_INTERNO));
    }

    @Test
    void paginaDoCurso_mostraAsDatasNoFormatoDiaMesAno() {
        // 31/01/2019 e 30/07/2019, como em CT-INSC-09 (issue #9)
        when(curso.getStartDate()).thenReturn(java.sql.Date.valueOf("2019-01-31"));
        when(curso.getEndDate()).thenReturn(java.sql.Date.valueOf("2019-07-30"));
        Model pagina = new ExtendedModelMap();

        controller.course(pagina, NOME_INTERNO);

        assertEquals("31-01-2019", pagina.asMap().get("startDateString"));
        assertEquals("30-07-2019", pagina.asMap().get("endDateString"));
    }

    // ---------- disciplinas e habilidades: subjects() e skills() ----------

    @Test
    void disciplinasDoCurso_listaAsDisciplinasEDevolveATemplate() {
        List<Subject> disciplinas = Arrays.asList(mock(Subject.class), mock(Subject.class));
        when(curso.getSubjects()).thenReturn(disciplinas);
        when(curso.getName()).thenReturn("Java Básico");
        when(curso.getOriginalName()).thenReturn("java.jpg");

        String template = controller.subjects(model, NOME_INTERNO);

        assertEquals("HTML/CourseInformation/subjects", template);
        assertEquals(disciplinas, model.asMap().get("subjects"));
        assertEquals("Java Básico", model.asMap().get("courseName"));
        assertEquals("java.jpg", model.asMap().get("urlImage"));
        assertEquals(1L, model.asMap().get("courseID"));
        assertEquals(NOME_INTERNO, model.asMap().get("nameInternal"));
    }

    @Test
    void habilidadesDoCurso_listaAsHabilidadesEDevolveATemplate() {
        List<Skill> habilidades = Arrays.asList(mock(Skill.class));
        when(curso.getSkills()).thenReturn(habilidades);
        when(curso.getOriginalName()).thenReturn("java.jpg");

        String template = controller.skills(model, NOME_INTERNO);

        assertEquals("HTML/CourseInformation/skills", template);
        assertEquals(habilidades, model.asMap().get("skills"));
        assertEquals("java.jpg", model.asMap().get("urlImage"));
        assertEquals(1L, model.asMap().get("courseID"));
        assertEquals(NOME_INTERNO, model.asMap().get("nameInternal"));
    }

    // ---------- imagem do curso: getCourseImage() ----------

    @Test
    void imagemDeCursoExistente_eEnviadaComoJpeg(@TempDir Path pasta) throws IOException {
        byte[] conteudo = { 1, 2, 3, 4, 5 };
        Path imagem = Files.write(pasta.resolve("course-1.jpg"), conteudo);
        when(courseRepository.findOne(1L)).thenReturn(curso);
        when(courseService.getImgPath(curso)).thenReturn(imagem);
        MockHttpServletResponse resposta = new MockHttpServletResponse();

        controller.getCourseImage(1L, resposta);

        assertEquals(200, resposta.getStatus());
        assertEquals("image/jpeg", resposta.getContentType());
        assertEquals(conteudo.length, resposta.getContentLength());
        assertArrayEquals(conteudo, resposta.getContentAsByteArray());
    }

    @Test
    void imagemDeCursoInexistente_responde404() throws IOException {
        when(courseRepository.findOne(99L)).thenReturn(null);
        MockHttpServletResponse resposta = new MockHttpServletResponse();

        controller.getCourseImage(99L, resposta);

        assertEquals(404, resposta.getStatus());
        assertEquals(0, resposta.getContentAsByteArray().length);
        verify(courseService, never()).getImgPath(curso);
    }

    // ---------- comportamento atual com curso inexistente ----------

    @Test
    void cursoInexistente_comportamentoAtual_lancaNullPointerException() {
        // Possível bug: o método não trata findByInternalName devolvendo null e
        // quebra com NullPointerException em vez de mostrar uma página de erro.
        // O teste registra o comportamento atual; se o bug for corrigido, troque
        // a asserção pelo redirecionamento esperado.
        usuarioLogado();

        assertThrows(NullPointerException.class, () -> controller.addCourseToUser(model, "curso-que-nao-existe"));
    }
}