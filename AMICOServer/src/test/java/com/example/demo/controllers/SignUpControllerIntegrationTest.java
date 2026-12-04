package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import com.example.demo.user.User;
import com.example.demo.user.UserRepository;

@ExtendWith(SpringExtension.class)
@SpringBootTest
@AutoConfigureMockMvc
public class SignUpControllerIntegrationTest {

	private static final String SIGNUP_VIEW = "HTML/LogIn/signup";
	private static final String LOGIN_VIEW = "HTML/LogIn/login";

	private static final String NEW_USERNAME = "signupuser1";
	private static final String OTHER_USERNAME = "signupuser2";
	private static final String NEW_EMAIL = "signupuser1@mail.com";
	private static final String OTHER_EMAIL = "signupuser2@mail.com";
	private static final String VALID_PASSWORD = "password123";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private UserRepository userRepository;

	@AfterEach
	public void limpaUsuariosDeTeste() {
		removerSeExistir(NEW_USERNAME);
		removerSeExistir(OTHER_USERNAME);
	}

	private void removerSeExistir(String username) {
		User user = userRepository.findByUsername(username);
		if (user != null) {
			userRepository.delete(user);
		}
	}

	@Test
	public void acessarPaginaDeCadastroRetornaViewSignup() throws Exception {
		mvc.perform(get("/signup"))
				.andExpect(status().isOk())
				.andExpect(view().name(SIGNUP_VIEW))
				.andExpect(model().attribute("wrongData", false));
	}

	@Test
	public void cadastroValidoPersisteUsuarioERetornaViewLogin() throws Exception {
		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", NEW_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(LOGIN_VIEW));

		User created = userRepository.findByUsername(NEW_USERNAME);
		assertNotNull(created);
		assertEquals(NEW_EMAIL, created.getUserMail());
	}

	@Test
	public void usuarioCadastradoConsegueFazerLogin() throws Exception {
		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", NEW_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(LOGIN_VIEW));

		// Valida a integração real com criptografia de senha e Spring Security
		mvc.perform(get("/api/logIn").with(httpBasic(NEW_USERNAME, VALID_PASSWORD)))
				.andExpect(status().isOk());
	}

	@Test
	public void cadastroComSenhasDiferentesNaoPersisteERetornaErro() throws Exception {
		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", NEW_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", "outrasenha1"))
				.andExpect(status().isOk())
				.andExpect(view().name(SIGNUP_VIEW))
				.andExpect(model().attribute("wrongData", true))
				.andExpect(model().attribute("errorMessage", "The passwords are different."));

		assertNull(userRepository.findByUsername(NEW_USERNAME));
	}

	@Test
	public void cadastroComEmailInvalidoNaoPersisteERetornaErro() throws Exception {
		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", "email-invalido")
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(SIGNUP_VIEW))
				.andExpect(model().attribute("wrongData", true))
				.andExpect(model().attribute("errorMessage", "The email address is not correct."));

		assertNull(userRepository.findByUsername(NEW_USERNAME));
	}

	@Test
	public void cadastroComUsernameDuplicadoNaoPersisteERetornaErro() throws Exception {
		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", NEW_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(LOGIN_VIEW));

		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", OTHER_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(SIGNUP_VIEW))
				.andExpect(model().attribute("wrongData", true))
				.andExpect(model().attribute("errorMessage", "There is another user with that username."));

		assertNull(userRepository.findByUserMail(OTHER_EMAIL));
	}

	@Test
	public void cadastroComEmailDuplicadoNaoPersisteERetornaErro() throws Exception {
		mvc.perform(post("/registered")
				.param("username", NEW_USERNAME)
				.param("userMail", NEW_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(LOGIN_VIEW));

		mvc.perform(post("/registered")
				.param("username", OTHER_USERNAME)
				.param("userMail", NEW_EMAIL)
				.param("password", VALID_PASSWORD)
				.param("repeatPassword", VALID_PASSWORD))
				.andExpect(status().isOk())
				.andExpect(view().name(SIGNUP_VIEW))
				.andExpect(model().attribute("wrongData", true))
				.andExpect(model().attribute("errorMessage", "There is another user with that email address."));

		assertNull(userRepository.findByUsername(OTHER_USERNAME));
	}
}