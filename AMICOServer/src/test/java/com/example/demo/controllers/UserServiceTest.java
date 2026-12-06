package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyZeroInteractions;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import com.example.demo.course.Course;
import com.example.demo.practices.Practices;
import com.example.demo.practices.PracticesRepository;
import com.example.demo.practices.PracticesService;
import com.example.demo.studyItem.StudyItem;
import com.example.demo.subject.Subject;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import com.example.demo.user.UserService;

@DisplayName("UserService - Testes Unitários com Isolamento de Dependências (Mockito)")
public class UserServiceTest {

	private static final String USERNAME = "joao_silva";
	private static final String PASSWORD = "senha123";
	private static final String EMAIL = "joao.silva@exemplo.com.br";
	private static final String EXISTING_PASSWORD = "senhaantiga";

	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	@Mock
	private UserRepository userRepository;

	@Mock
	private PracticesRepository practicesRepository;

	@Mock
	private PracticesService practicesService;

	@InjectMocks
	private UserService userService;

	private User existingUser;
	private String originalUserDir;

	@BeforeEach
	public void setUp() {
		MockitoAnnotations.initMocks(this);
		userService.configureDependencies(userRepository, practicesRepository, practicesService);
		originalUserDir = System.getProperty("user.dir");

		existingUser = new User("usuario_antigo", EXISTING_PASSWORD, "antigo@exemplo.com.br", true);
		existingUser.setUserID(42L);
		existingUser.setUserFirstName("Ana");
		existingUser.setUserLastName("Oliveira");
		existingUser.setUserAddress("Rua das Palmeiras, 45");
		existingUser.setCity("Curitiba");
		existingUser.setCountry("Brasil");
		existingUser.setPhoneNumber("123456789");
		existingUser.setInterests("Leitura");
		existingUser.setUrlProfileImage("foto-perfil-antiga.jpg");
	}

	@AfterEach
	public void tearDown() {
		System.setProperty("user.dir", originalUserDir);
	}

	// --- passwordMatch (Particionamento de Equivalência + Análise de Valor Limite) ---

	@Test
	@DisplayName("passwordMatch aceita senhas iguais nos limites inferior (8) e superior (14)")
	public void passwordMatch_acceptsMatchingPasswordsAtLengthBoundaries() {
		assertTrue(userService.passwordMatch("12345678", "12345678"));
		assertTrue(userService.passwordMatch("12345678901234", "12345678901234"));
	}

	@Test
	@DisplayName("passwordMatch rejeita senhas divergentes, nulas ou fora dos limites (7 e 15)")
	public void passwordMatch_rejectsMismatchedOrOutOfRangePasswords() {
		assertFalse(userService.passwordMatch("12345678", "87654321"));
		assertFalse(userService.passwordMatch("1234567", "1234567"));
		assertFalse(userService.passwordMatch("123456789012345", "123456789012345"));
		assertFalse(userService.passwordMatch(null, "12345678"));
		assertFalse(userService.passwordMatch("12345678", null));
		assertFalse(userService.passwordMatch(null, null));
	}

	// --- correctName (Particionamento de Equivalência + Análise de Valor Limite) ---

	@Test
	@DisplayName("correctName aceita caracteres permitidos nos limites de tamanho (5 e 15)")
	public void correctName_acceptsAllowedCharactersAndLength() {
		assertTrue(userService.correctName("joao_silva"));
		assertTrue(userService.correctName("abcde"));
		assertTrue(userService.correctName("ABCde-123_45678"));
	}

	@Test
	@DisplayName("correctName rejeita tamanhos fora dos limites (4 e 16) e caracteres inválidos")
	public void correctName_rejectsInvalidLengthOrCharacters() {
		assertFalse(userService.correctName("abcd"));
		assertFalse(userService.correctName("abcdefghijklmnop"));
		assertFalse(userService.correctName("valid.user"));
		assertFalse(userService.correctName("nome invalido"));
	}

	// --- isValidEmailAddress ---

	@Test
	@DisplayName("isValidEmailAddress aceita endereço bem-formado")
	public void isValidEmailAddress_acceptsAWellFormedAddress() {
		assertTrue(userService.isValidEmailAddress("joao.silva+estudos@exemplo.com.br"));
	}

	@Test
	@DisplayName("isValidEmailAddress rejeita endereços malformados ou vazios")
	public void isValidEmailAddress_rejectsMalformedAddress() {
		assertFalse(userService.isValidEmailAddress("not-an-email"));
		assertFalse(userService.isValidEmailAddress(""));
		assertFalse(userService.isValidEmailAddress("sem dominio@exemplo.com"));
	}

	// --- checkUser ---

	@Test
	@DisplayName("checkUser cria aluno com senha criptografada em BCrypt quando todas as regras passam")
	public void checkUser_createsStudentWhenAllRegistrationRulesPass() {
		when(userRepository.findByUsername(USERNAME)).thenReturn(null);
		when(userRepository.findByUserMail(EMAIL)).thenReturn(null);

		User created = userService.checkUser(USERNAME, PASSWORD, PASSWORD, EMAIL, false);

		assertNotNull(created);
		assertEquals(USERNAME, created.getUsername());
		assertEquals(USERNAME, created.getInternalName());
		assertEquals(EMAIL, created.getUserMail());
		assertTrue(created.isStudent());
		assertFalse(PASSWORD.equals(created.getPassword()));
		assertTrue(passwordEncoder.matches(PASSWORD, created.getPassword()));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		assertEquals(created, userCaptor.getValue());
	}

	@Test
	@DisplayName("checkUser cria usuário não-aluno quando o cadastro é administrativo/professor")
	public void checkUser_createsNonStudentWhenRegistrationIsForAdmin() {
		when(userRepository.findByUsername(USERNAME)).thenReturn(null);
		when(userRepository.findByUserMail(EMAIL)).thenReturn(null);

		User created = userService.checkUser(USERNAME, PASSWORD, PASSWORD, EMAIL, true);

		assertNotNull(created);
		assertFalse(created.isStudent());
		assertTrue(passwordEncoder.matches(PASSWORD, created.getPassword()));
		verify(userRepository).save(created);
	}

	@Test
	@DisplayName("checkUser aceita username e senha exatamente nos limites válidos (5/15 e 8/14)")
	public void checkUser_acceptsUsernameAndPasswordLengthBoundaries() {
		String[] nomes = { "helen", "professorbrasil" };
		String[] senhas = { "senha123", "senha123456789" };
		String[] emails = { "helen@exemplo.com.br", "professor@exemplo.com.br" };

		for (int i = 0; i < nomes.length; i++) {
			when(userRepository.findByUsername(nomes[i])).thenReturn(null);
			when(userRepository.findByUserMail(emails[i])).thenReturn(null);

			User criado = userService.checkUser(nomes[i], senhas[i], senhas[i], emails[i], false);

			assertNotNull(criado);
			assertEquals(nomes[i], criado.getUsername());
			assertTrue(passwordEncoder.matches(senhas[i], criado.getPassword()));
		}

		verify(userRepository, times(2)).save(any(User.class));
	}

	@Test
	@DisplayName("checkUser rejeita credenciais inválidas sem acessar o repositório")
	public void checkUser_rejectsInvalidCredentialsWithoutRepositoryAccess() {
		assertNull(userService.checkUser("bad.name", PASSWORD, PASSWORD, EMAIL, false));
		assertNull(userService.checkUser(USERNAME, "short", "short", EMAIL, false));
		assertNull(userService.checkUser(USERNAME, PASSWORD, "different1", EMAIL, false));
		assertNull(userService.checkUser(USERNAME, PASSWORD, PASSWORD, "invalid-email", false));

		verifyZeroInteractions(userRepository);
	}

	@Test
	@DisplayName("checkUser rejeita username ou e-mail já cadastrados preservando curto-circuito")
	public void checkUser_rejectsExistingUsernameAndEmail() {
		when(userRepository.findByUsername(USERNAME)).thenReturn(existingUser);

		assertNull(userService.checkUser(USERNAME, PASSWORD, PASSWORD, EMAIL, false));
		verify(userRepository, never()).findByUserMail(EMAIL);
		verify(userRepository, never()).save(any(User.class));

		when(userRepository.findByUsername(USERNAME)).thenReturn(null);
		when(userRepository.findByUserMail(EMAIL)).thenReturn(existingUser);

		assertNull(userService.checkUser(USERNAME, PASSWORD, PASSWORD, EMAIL, false));
		verify(userRepository, never()).save(any(User.class));
	}

	// --- updateUser ---

	@Test
	@DisplayName("updateUser aplica alterações válidas, normaliza internalName e atualiza hash BCrypt da senha")
	public void updateUser_appliesValidProfileChangesAndNormalizesUsername() {
		User changes = new User();
		changes.setUsername("heleno_prof");
		changes.setPassword("novasenha");
		changes.setUserMail("Heleno.professor@exemplo.com.br");
		changes.setUserFirstName("Heleno");
		changes.setUserLastName("Professor");
		changes.setUserAddress("Avenida Brasil, 123");
		changes.setCity("Montes Claros");
		changes.setCountry("Brasil");
		changes.setPhoneNumber("999876543");
		changes.setInterests("Futebol e Tigrinho");
		changes.setUrlProfileImage("foto-perfil-nova.jpg");

		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.findByUsername("heleno_prof")).thenReturn(null);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User updated = userService.updateUser("usuario_antigo", changes);

		assertEquals(existingUser, updated);
		assertEquals("heleno_prof", updated.getUsername());
		assertEquals("heleno_prof", updated.getInternalName());
		assertEquals("Heleno.professor@exemplo.com.br", updated.getUserMail());
		assertEquals("Heleno", updated.getUserFirstName());
		assertEquals("Professor", updated.getUserLastName());
		assertEquals("Avenida Brasil, 123", updated.getUserAddress());
		assertEquals("Montes Claros", updated.getCity());
		assertEquals("Brasil", updated.getCountry());
		assertEquals("999876543", updated.getPhoneNumber());
		assertEquals("Futebol e Tigrinho", updated.getInterests());
		assertEquals("foto-perfil-nova.jpg", updated.getUrlProfileImage());
		assertFalse("novasenha".equals(updated.getPassword()));
		assertTrue(passwordEncoder.matches("novasenha", updated.getPassword()));
		assertFalse(passwordEncoder.matches(EXISTING_PASSWORD, updated.getPassword()));
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("updateUser ignora campos inválidos e preserva os valores anteriores do perfil e da senha")
	public void updateUser_ignoresInvalidFieldsAndPreservesExistingProfileValues() {
		String originalHash = existingUser.getPassword();
		User changes = new User();
		changes.setUsername("ab");
		changes.setPassword("");
		changes.setUserMail("invalid-email");
		changes.setUserFirstName("Al");
		changes.setUserLastName(stringOfLength(20));
		changes.setUserAddress(stringOfLength(35));
		changes.setCity(stringOfLength(20));
		changes.setCountry(stringOfLength(20));
		changes.setPhoneNumber("12345678");
		changes.setInterests(stringOfLength(50));
		changes.setUrlProfileImage(stringOfLength(80));

		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User updated = userService.updateUser("usuario_antigo", changes);

		assertEquals("usuario_antigo", updated.getUsername());
		assertEquals(originalHash, updated.getPassword());
		assertTrue(passwordEncoder.matches(EXISTING_PASSWORD, updated.getPassword()));
		assertEquals("antigo@exemplo.com.br", updated.getUserMail());
		assertEquals("Ana", updated.getUserFirstName());
		assertEquals("Oliveira", updated.getUserLastName());
		assertEquals("Rua das Palmeiras, 45", updated.getUserAddress());
		assertEquals("Curitiba", updated.getCity());
		assertEquals("Brasil", updated.getCountry());
		assertEquals("123456789", updated.getPhoneNumber());
		assertEquals("Leitura", updated.getInterests());
		assertEquals("foto-perfil-antiga.jpg", updated.getUrlProfileImage());
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("updateUser ignora username vazio sem consultar findByUsername")
	public void updateUser_ignoresEmptyUsernameWithoutRepositoryLookup() {
		User changes = new User();
		changes.setUsername("");

		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User updated = userService.updateUser("usuario_antigo", changes);

		assertEquals("usuario_antigo", updated.getUsername());
		verify(userRepository, never()).findByUsername("");
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("updateUser retorna null e não persiste quando usuário não existe")
	public void updateUser_returnsNullWhenUserDoesNotExist() {
		when(userRepository.findByInternalName("usuario_inexistente")).thenReturn(null);

		assertNull(userService.updateUser("usuario_inexistente", new User()));

		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	@DisplayName("updateUser mantém username original quando novo username já está em uso")
	public void updateUser_keepsUsernameWhenItIsAlreadyInUse() {
		User outroUsuario = new User("heleno_prof", "senha123", "heleno@exemplo.com.br", true);
		User alteracoes = new User();
		alteracoes.setUsername("heleno_prof");
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.findByUsername("heleno_prof")).thenReturn(outroUsuario);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizado = userService.updateUser("usuario_antigo", alteracoes);

		assertEquals("usuario_antigo", atualizado.getUsername());
		assertEquals("usuario_antigo", atualizado.getInternalName());
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("updateUser preserva todos os dados e senha quando todos os campos de entrada são nulos")
	public void updateUser_preservesProfileWhenAllChangesAreNull() {
		String originalHash = existingUser.getPassword();
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizado = userService.updateUser("usuario_antigo", new User());

		assertEquals("usuario_antigo", atualizado.getUsername());
		assertEquals(originalHash, atualizado.getPassword());
		assertTrue(passwordEncoder.matches(EXISTING_PASSWORD, atualizado.getPassword()));
		assertEquals("antigo@exemplo.com.br", atualizado.getUserMail());
		assertEquals("Ana", atualizado.getUserFirstName());
		assertEquals("Oliveira", atualizado.getUserLastName());
		assertEquals("Rua das Palmeiras, 45", atualizado.getUserAddress());
		assertEquals("Curitiba", atualizado.getCity());
		assertEquals("Brasil", atualizado.getCountry());
		assertEquals("Leitura", atualizado.getInterests());
		assertEquals("foto-perfil-antiga.jpg", atualizado.getUrlProfileImage());
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("updateUser aceita nome e sobrenome nos limites válidos (3 e 19 caracteres)")
	public void updateUser_acceptsFirstAndLastNamesAtMinimumAndMaximumValidLengths() {
		User alteracoesMin = new User();
		alteracoesMin.setUserFirstName("Ana");
		alteracoesMin.setUserLastName("Rey");
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizadoMin = userService.updateUser("usuario_antigo", alteracoesMin);

		assertEquals("Ana", atualizadoMin.getUserFirstName());
		assertEquals("Rey", atualizadoMin.getUserLastName());

		String nomeMax = stringOfLength(19);
		String sobrenomeMax = stringOfLength(19);
		User alteracoesMax = new User();
		alteracoesMax.setUserFirstName(nomeMax);
		alteracoesMax.setUserLastName(sobrenomeMax);

		User atualizadoMax = userService.updateUser("usuario_antigo", alteracoesMax);

		assertEquals(nomeMax, atualizadoMax.getUserFirstName());
		assertEquals(sobrenomeMax, atualizadoMax.getUserLastName());
	}

	@Test
	@DisplayName("updateUser rejeita nome no limite superior (20) e sobrenome no limite inferior (2)")
	public void updateUser_rejectsFirstNameAtMaximumLengthAndLastNameAtMinimumBoundary() {
		User alteracoes = new User();
		alteracoes.setUserFirstName(stringOfLength(20));
		alteracoes.setUserLastName("Lu");
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizado = userService.updateUser("usuario_antigo", alteracoes);

		assertEquals("Ana", atualizado.getUserFirstName());
		assertEquals("Oliveira", atualizado.getUserLastName());
	}

	@Test
	@DisplayName("updateUser aceita endereço exatamente no tamanho máximo válido (34)")
	public void updateUser_acceptsAddressAtMaximumLength() {
		String endereco = stringOfLength(34);
		User alteracoes = new User();
		alteracoes.setUserAddress(endereco);
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizado = userService.updateUser("usuario_antigo", alteracoes);

		assertEquals(endereco, atualizado.getUserAddress());
	}

	@Test
	@DisplayName("updateUser aceita cidade e país exatamente no tamanho máximo válido (19)")
	public void updateUser_acceptsCityAndCountryAtMaximumLength() {
		String cidade = stringOfLength(19);
		String pais = stringOfLength(19);
		User alteracoes = new User();
		alteracoes.setCity(cidade);
		alteracoes.setCountry(pais);
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizado = userService.updateUser("usuario_antigo", alteracoes);

		assertEquals(cidade, atualizado.getCity());
		assertEquals(pais, atualizado.getCountry());
	}

	@Test
	@DisplayName("updateUser aceita interesses (49) e URL de imagem (79) exatamente abaixo dos limites")
	public void updateUser_acceptsInterestsAndImageUrlJustBelowTheirLimits() {
		String interesses = stringOfLength(49);
		String urlImagem = stringOfLength(79);
		User alteracoes = new User();
		alteracoes.setInterests(interesses);
		alteracoes.setUrlProfileImage(urlImagem);
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User atualizado = userService.updateUser("usuario_antigo", alteracoes);

		assertEquals(interesses, atualizado.getInterests());
		assertEquals(urlImagem, atualizado.getUrlProfileImage());
	}

	// --- getImgPath (Isolamento de Sistema de Arquivos com @TempDir) ---

	@Test
	@DisplayName("getImgPath retorna o caminho da foto personalizada quando o arquivo existe")
	public void getImgPath_returnsUserImagePathWhenFileExists(@TempDir Path tempDir) throws IOException {
		System.setProperty("user.dir", tempDir.toString());
		Path userFolder = tempDir.resolve("files/image/users/" + existingUser.getUserID());
		Files.createDirectories(userFolder);
		Path customImage = userFolder.resolve(existingUser.getUrlProfileImage());
		Files.write(customImage, new byte[] { 1, 2, 3 });

		Path result = userService.getImgPath(existingUser);

		assertNotNull(result);
		assertEquals(customImage.normalize(), result.normalize());
	}

	@Test
	@DisplayName("getImgPath retorna o caminho da imagem padrão quando a foto do usuário não existe")
	public void getImgPath_returnsDefaultImagePathWhenUserFileDoesNotExist(@TempDir Path tempDir) {
		System.setProperty("user.dir", tempDir.toString());
		Path expectedDefault = tempDir.resolve("files/image/users/default/default.jpg");

		Path result = userService.getImgPath(existingUser);

		assertNotNull(result);
		assertEquals(expectedDefault.normalize(), result.normalize());
	}

	// --- saveImg (Isolamento de Sistema de Arquivos com @TempDir + Mockito) ---

	@Test
	@DisplayName("saveImg retorna null sem interagir com repositório quando arquivo é nulo")
	public void saveImg_returnsNullWhenFileIsNull() {
		assertNull(userService.saveImg(null, existingUser));

		verifyZeroInteractions(userRepository);
	}

	@Test
	@DisplayName("saveImg retorna null sem interagir com repositório quando arquivo está vazio")
	public void saveImg_returnsNullWhenFileIsEmpty() {
		MultipartFile arquivo = mock(MultipartFile.class);
		when(arquivo.isEmpty()).thenReturn(true);

		assertNull(userService.saveImg(arquivo, existingUser));

		verifyZeroInteractions(userRepository);
	}

	@Test
	@DisplayName("saveImg cria diretório ausente, grava imagem no disco, atualiza urlProfileImage e persiste usuário")
	public void saveImg_createsDirectoryTransfersFileAndPersistsUser(@TempDir Path tempDir) throws IOException {
		System.setProperty("user.dir", tempDir.toString());
		byte[] imageContent = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x01 };
		MockMultipartFile multipartFile = new MockMultipartFile("profileImage", "avatar.jpg", "image/jpeg",
				imageContent);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User saved = userService.saveImg(multipartFile, existingUser);

		String expectedFileName = "profile-" + existingUser.getUserID() + ".jpg";
		Path expectedFile = tempDir.resolve("files/image/users/" + existingUser.getUserID()).resolve(expectedFileName);

		assertNotNull(saved);
		assertEquals(existingUser, saved);
		assertEquals(expectedFileName, saved.getUrlProfileImage());
		assertTrue(Files.exists(expectedFile));
		assertArrayEquals(imageContent, Files.readAllBytes(expectedFile));
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("saveImg sobrescreve imagem quando diretório do usuário já existe")
	public void saveImg_overwritesImageWhenDirectoryAlreadyExists(@TempDir Path tempDir) throws IOException {
		System.setProperty("user.dir", tempDir.toString());
		Path userDir = tempDir.resolve("files/image/users/" + existingUser.getUserID());
		Files.createDirectories(userDir);
		byte[] updatedContent = new byte[] { 9, 8, 7, 6 };
		MockMultipartFile multipartFile = new MockMultipartFile("profileImage", "nova.jpg", "image/jpeg",
				updatedContent);
		when(userRepository.save(existingUser)).thenReturn(existingUser);

		User saved = userService.saveImg(multipartFile, existingUser);

		Path expectedFile = userDir.resolve("profile-" + existingUser.getUserID() + ".jpg");
		assertNotNull(saved);
		assertEquals("profile-" + existingUser.getUserID() + ".jpg", saved.getUrlProfileImage());
		assertArrayEquals(updatedContent, Files.readAllBytes(expectedFile));
		verify(userRepository).save(existingUser);
	}

	@Test
	@DisplayName("saveImg retorna null e não salva usuário quando ocorre IOException na transferência")
	public void saveImg_returnsNullWhenTransferThrowsIOException(@TempDir Path tempDir) throws IOException {
		System.setProperty("user.dir", tempDir.toString());
		MultipartFile failingFile = mock(MultipartFile.class);
		when(failingFile.isEmpty()).thenReturn(false);
		doThrow(new IOException("Erro simulado de escrita em disco")).when(failingFile).transferTo(any(File.class));

		User result = userService.saveImg(failingFile, existingUser);

		assertNull(result);
		assertEquals("foto-perfil-antiga.jpg", existingUser.getUrlProfileImage());
		verify(userRepository, never()).save(any(User.class));
	}

	// --- deleteUser ---

	@Test
	@DisplayName("deleteUser exclui usuário sem cursos ou práticas associadas")
	public void deleteUser_deletesUserWithoutCoursesOrPractices() {
		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(practicesRepository.findByOwner(existingUser)).thenReturn(new ArrayList<Practices>());

		User removido = userService.deleteUser("usuario_antigo");

		assertEquals(existingUser, removido);
		verify(practicesRepository).findByOwner(existingUser);
		verify(userRepository).delete(existingUser);
		verifyZeroInteractions(practicesService);
	}

	@Test
	@DisplayName("deleteUser desvincula cursos, disciplinas e exclui práticas em ordem antes de remover o usuário")
	public void deleteUser_removesCourseLinksAndDeletesOwnedPracticesBeforeUser() {
		Course cursoConcluido = new Course("Java", "Curso de Java");
		cursoConcluido.setCompleted(true);
		Course cursoEmAndamento = new Course("Spring", "Curso de Spring");
		Subject disciplina = new Subject("Programação");
		disciplina.setCourse(cursoConcluido);
		disciplina.getTeachers().add(existingUser);
		cursoConcluido.getSubjects().add(disciplina);

		existingUser.getInscribedCourses().addAll(Arrays.asList(cursoConcluido, cursoEmAndamento));
		cursoConcluido.getInscribedUsers().add(existingUser);
		cursoEmAndamento.getInscribedUsers().add(existingUser);

		StudyItem atividade = new StudyItem("pratica", "Exercício de Java");
		Practices entregaUm = new Practices("Entrega 1");
		entregaUm.setPracticeID(1);
		entregaUm.setStudyItem(atividade);
		Practices entregaDois = new Practices("Entrega 2");
		entregaDois.setPracticeID(2);
		entregaDois.setStudyItem(atividade);
		List<Practices> entregas = new ArrayList<>(Arrays.asList(entregaUm, entregaDois));

		when(userRepository.findByInternalName("usuario_antigo")).thenReturn(existingUser);
		when(practicesRepository.findByOwner(existingUser)).thenReturn(entregas);

		User removido = userService.deleteUser("usuario_antigo");

		assertEquals(existingUser, removido);
		assertTrue(existingUser.getInscribedCourses().isEmpty());
		assertTrue(cursoConcluido.getInscribedUsers().isEmpty());
		assertTrue(cursoEmAndamento.getInscribedUsers().isEmpty());
		assertTrue(disciplina.getTeachers().isEmpty());

		InOrder ordem = inOrder(practicesService, userRepository);
		ordem.verify(practicesService).deletePracticeSubmission(atividade, entregaUm);
		ordem.verify(practicesService).deletePracticeSubmission(atividade, entregaDois);
		ordem.verify(userRepository).delete(existingUser);
		verify(practicesRepository).findByOwner(existingUser);
	}

	private String stringOfLength(int length) {
		return new String(new char[length]).replace('\0', 'x');
	}
}
