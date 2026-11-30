package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.fileUpload;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.demo.course.Course;
import com.example.demo.course.CourseRepository;
import com.example.demo.practices.Practices;
import com.example.demo.practices.PracticesRepository;
import com.example.demo.practices.PracticesService;
import com.example.demo.studyItem.StudyItem;
import com.example.demo.studyItem.StudyItemRepository;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import com.example.demo.user.UserService;

@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("UserService - Testes de Integração (Spring Boot + H2 + Security + MockMvc)")
public class UserServiceIntegrationTest {

	private static final String TEST_USERNAME = "usr_integ_01";
	private static final String TEST_RENAMED = "usr_integ_02";
	private static final String TEST_EMAIL = "usr.integ01@exemplo.com.br";
	private static final String TEST_PASSWORD = "senha123";
	private static final String TEST_NEW_PASSWORD = "novasenha12";
	private static final String COURSE_INTERNAL_NAME = "cocina-moderna";

	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserService userService;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CourseRepository courseRepository;

	@Autowired
	private StudyItemRepository studyItemRepository;

	@Autowired
	private PracticesRepository practicesRepository;

	@Autowired
	private PracticesService practicesService;

	private Long createdImageUserId;

	@AfterEach
	public void limpaEstadoDeTeste() throws IOException {
		removeTestUserIfExists(TEST_USERNAME);
		removeTestUserIfExists(TEST_RENAMED);

		if (createdImageUserId != null) {
			Path userImgDir = Paths.get(System.getProperty("user.dir"), "files/image/users/" + createdImageUserId);
			if (Files.exists(userImgDir)) {
				try (Stream<Path> walk = Files.walk(userImgDir)) {
					walk.sorted(Comparator.reverseOrder()).forEach(path -> {
						try {
							Files.deleteIfExists(path);
						} catch (IOException ignored) {
						}
					});
				}
			}
			createdImageUserId = null;
		}
	}

	private void removeTestUserIfExists(String username) {
		User user = userRepository.findByUsername(username);
		if (user == null) {
			user = userRepository.findByInternalName(username.toLowerCase());
		}
		if (user != null) {
			List<Practices> practices = practicesRepository.findByOwner(user);
			for (Practices p : practices) {
				practicesService.deletePracticeSubmission(p.getStudyItem(), p);
			}
			for (Course c : user.getInscribedCourses()) {
				c.getInscribedUsers().remove(user);
				courseRepository.save(c);
			}
			user.getInscribedCourses().clear();
			userRepository.save(user);
			userRepository.delete(user);
		}
	}

	private MockHttpSession loginComo(String username, String password) throws Exception {
		MockHttpSession session = new MockHttpSession();
		mvc.perform(get("/api/logIn").with(httpBasic(username, password)).session(session))
				.andExpect(status().isOk());
		return session;
	}

	@Test
	@DisplayName("checkUser persiste novo aluno no H2 com hash BCrypt e bloqueia duplicidade de username e e-mail")
	public void checkUser_persisteUsuarioEImpedeDuplicidadeNoBanco() {
		User created = userService.checkUser(TEST_USERNAME, TEST_PASSWORD, TEST_PASSWORD, TEST_EMAIL, false);

		assertNotNull(created);
		assertTrue(created.getUserID() > 0);
		User persisted = userRepository.findByUsername(TEST_USERNAME);
		assertNotNull(persisted);
		assertEquals(TEST_EMAIL, persisted.getUserMail());
		assertTrue(persisted.isStudent());
		assertTrue(passwordEncoder.matches(TEST_PASSWORD, persisted.getPassword()));

		// Tentativas de duplicidade contra o banco real devem retornar null
		assertNull(userService.checkUser(TEST_USERNAME, TEST_PASSWORD, TEST_PASSWORD, "outro@exemplo.com.br", false));
		assertNull(userService.checkUser("outro_usuario", TEST_PASSWORD, TEST_PASSWORD, TEST_EMAIL, false));
	}

	@Test
	@DisplayName("POST /registered integra SignUpController -> UserService -> H2 e permite login real via Spring Security")
	public void cadastroViaSignUpControllerPersisteEPermiteLoginReal() throws Exception {
		mvc.perform(post("/registered")
				.param("username", TEST_USERNAME)
				.param("userMail", TEST_EMAIL)
				.param("password", TEST_PASSWORD)
				.param("repeatPassword", TEST_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name("HTML/LogIn/login"));

		User persisted = userRepository.findByUsername(TEST_USERNAME);
		assertNotNull(persisted);
		assertEquals(TEST_EMAIL, persisted.getUserMail());
		assertTrue(persisted.isStudent());

		// Login real valida o hash BCrypt gerado pelo fluxo de cadastro
		MockHttpSession session = loginComo(TEST_USERNAME, TEST_PASSWORD);

		// Consulta ao perfil autenticado pela API REST
		mvc.perform(get("/api/users/myProfile").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value(TEST_USERNAME))
				.andExpect(jsonPath("$.userMail").value(TEST_EMAIL));
	}

	@Test
	@DisplayName("POST /registered com senhas divergentes retorna erro de validação sem gravar no banco")
	public void cadastroInvalidoViaSignUpControllerNaoPersisteUsuario() throws Exception {
		mvc.perform(post("/registered")
				.param("username", TEST_USERNAME)
				.param("userMail", TEST_EMAIL)
				.param("password", TEST_PASSWORD)
				.param("repeatPassword", "outrasenha"))
				.andExpect(status().isOk())
				.andExpect(view().name("HTML/LogIn/signup"))
				.andExpect(model().attribute("wrongData", true))
				.andExpect(model().attribute("errorMessage", "The passwords are different."));

		assertNull(userRepository.findByUsername(TEST_USERNAME));
	}

	@Test
	@DisplayName("PUT /api/users/{internalName} atualiza campos válidos via UserService, ignora inválidos e persiste no H2")
	public void atualizacaoDePerfilViaRestPersisteValidosEIgnoraInvalidos() throws Exception {
		User created = userService.checkUser(TEST_USERNAME, TEST_PASSWORD, TEST_PASSWORD, TEST_EMAIL, false);
		assertNotNull(created);
		MockHttpSession session = loginComo(TEST_USERNAME, TEST_PASSWORD);

		String validPayload = "{"
				+ "\"userID\":" + created.getUserID() + ","
				+ "\"password\":\"" + TEST_NEW_PASSWORD + "\","
				+ "\"userFirstName\":\"Heleno\","
				+ "\"userLastName\":\"Professor\","
				+ "\"userMail\":\"heleno.integ@exemplo.com.br\","
				+ "\"userAddress\":\"Rua das Flores, 45\","
				+ "\"city\":\"Montes Claros\","
				+ "\"country\":\"Brasil\","
				+ "\"phoneNumber\":\"389999988\","
				+ "\"interests\":\"Qualidade de Software\""
				+ "}";

		mvc.perform(put("/api/users/" + TEST_USERNAME)
				.session(session)
				.contentType(MediaType.APPLICATION_JSON)
				.content(validPayload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userFirstName").value("Heleno"))
				.andExpect(jsonPath("$.userLastName").value("Professor"))
				.andExpect(jsonPath("$.userMail").value("heleno.integ@exemplo.com.br"))
				.andExpect(jsonPath("$.phoneNumber").value("389999988"));

		// Nova senha persistida deve autenticar em nova sessão real
		MockHttpSession newSession = loginComo(TEST_USERNAME, TEST_NEW_PASSWORD);

		// Campos fora dos limites devem ser ignorados preservando os dados válidos persistidos
		String invalidPayload = "{"
				+ "\"userID\":" + created.getUserID() + ","
				+ "\"userFirstName\":\"Al\","
				+ "\"userLastName\":\"Lu\","
				+ "\"userMail\":\"email-invalido\","
				+ "\"phoneNumber\":\"12345678\""
				+ "}";

		mvc.perform(put("/api/users/" + TEST_USERNAME)
				.session(newSession)
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidPayload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.userFirstName").value("Heleno"))
				.andExpect(jsonPath("$.userLastName").value("Professor"))
				.andExpect(jsonPath("$.userMail").value("heleno.integ@exemplo.com.br"))
				.andExpect(jsonPath("$.phoneNumber").value("389999988"));

		User reloaded = userRepository.findByUsername(TEST_USERNAME);
		assertEquals("Heleno", reloaded.getUserFirstName());
		assertEquals("Professor", reloaded.getUserLastName());
		assertEquals("heleno.integ@exemplo.com.br", reloaded.getUserMail());
		assertEquals("389999988", reloaded.getPhoneNumber());
	}

	@Test
	@DisplayName("PUT /api/users/{internalName} bloqueia edição por usuário não autenticado ou por outro usuário")
	public void atualizacaoDePerfilBloqueiaAcessoNaoAutorizado() throws Exception {
		User target = userService.checkUser(TEST_USERNAME, TEST_PASSWORD, TEST_PASSWORD, TEST_EMAIL, false);
		assertNotNull(target);

		String payload = "{\"userID\":" + target.getUserID() + ",\"userFirstName\":\"Invasor\"}";

		// Sem autenticação: Spring Security retorna 401
		mvc.perform(put("/api/users/" + TEST_USERNAME)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
				.andExpect(status().isUnauthorized());

		// Outro usuário autenticado (student-0): UsersRestController retorna 401
		MockHttpSession otherUserSession = loginComo("student-0", "pass-0");
		mvc.perform(put("/api/users/" + TEST_USERNAME)
				.session(otherUserSession)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
				.andExpect(status().isUnauthorized());

		User unchanged = userRepository.findByUsername(TEST_USERNAME);
		assertEquals("", unchanged.getUserFirstName());
	}

	@Test
	@DisplayName("Upload e consulta de imagem de perfil integram UsersRestController -> UserService -> disco e H2")
	public void uploadEConsultaDeImagemDePerfilIntegramRestServiceEDisco() throws Exception {
		User created = userService.checkUser(TEST_USERNAME, TEST_PASSWORD, TEST_PASSWORD, TEST_EMAIL, false);
		assertNotNull(created);
		createdImageUserId = created.getUserID();
		MockHttpSession session = loginComo(TEST_USERNAME, TEST_PASSWORD);

		// Antes do upload, retorna imagem padrão JPEG
		mvc.perform(get("/api/users/img/" + TEST_USERNAME).session(session))
				.andExpect(status().isOk())
				.andExpect(content().contentType("image/jpeg"));

		byte[] jpegBytes = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10 };
		MockMultipartFile upload = new MockMultipartFile("profileImage", "avatar.jpg", "image/jpeg", jpegBytes);

		mvc.perform(fileUpload("/api/users/img/" + TEST_USERNAME)
				.file(upload)
				.session(session)
				.with(request -> {
					request.setMethod("PUT");
					return request;
				}))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value(TEST_USERNAME));

		User reloaded = userRepository.findByUsername(TEST_USERNAME);
		assertEquals("profile-" + created.getUserID() + ".jpg", reloaded.getUrlProfileImage());

		MvcResult imgResult = mvc.perform(get("/api/users/img/" + TEST_USERNAME).session(session))
				.andExpect(status().isOk())
				.andExpect(content().contentType("image/jpeg"))
				.andReturn();

		assertArrayEquals(jpegBytes, imgResult.getResponse().getContentAsByteArray());
	}

	@Test
	@DisplayName("DELETE /api/users/{internalName} nega aluno (403) e permite admin excluir usuário com curso e prática")
	public void exclusaoDeUsuarioAplicaRbacERemoveRelacionamentosNoBanco() throws Exception {
		User created = userService.checkUser(TEST_USERNAME, TEST_PASSWORD, TEST_PASSWORD, TEST_EMAIL, false);
		assertNotNull(created);

		// Associa curso e prática reais ao usuário no banco H2
		Course course = courseRepository.findByInternalName(COURSE_INTERNAL_NAME);
		assertNotNull(course);
		created.getInscribedCourses().add(course);
		course.getInscribedUsers().add(created);
		courseRepository.save(course);
		userRepository.save(created);

		StudyItem studyItem = studyItemRepository.findOne(12L);
		assertNotNull(studyItem);
		Practices submission = practicesService.createSubmission(created, studyItem, new Practices("Entrega Integracao"));
		long submissionId = submission.getPracticeID();

		// Aluno comum não tem papel ROLE_ADMIN -> 403 Forbidden
		MockHttpSession studentSession = loginComo("amico", "pass");
		mvc.perform(delete("/api/users/" + TEST_USERNAME).session(studentSession))
				.andExpect(status().isForbidden());
		assertNotNull(userRepository.findByUsername(TEST_USERNAME));

		// Administrador exclui o usuário via REST -> UserService.deleteUser remove vínculos, prática e conta
		MockHttpSession adminSession = loginComo("admin", "pass");
		mvc.perform(delete("/api/users/" + TEST_USERNAME).session(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value(TEST_USERNAME));

		assertNull(userRepository.findByUsername(TEST_USERNAME));
		assertNull(practicesRepository.findOne(submissionId));

		// Credenciais da conta removida não autenticam mais
		mvc.perform(get("/api/logIn").with(httpBasic(TEST_USERNAME, TEST_PASSWORD)))
				.andExpect(status().isUnauthorized());
	}
}
