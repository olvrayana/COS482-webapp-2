package com.example.demo.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import com.example.demo.user.UserService;

public class SignUpControllerTest {

	private static final String SIGNUP_VIEW = "HTML/LogIn/signup";
	private static final String LOGIN_VIEW = "HTML/LogIn/login";

	@Mock
	private UserRepository userRepository;

	@Mock
	private UserService userService;

	@InjectMocks
	private SignUpController controller;

	private Model model;
	private User validUser;
	private User existingUser;

	@BeforeEach
	public void setUp() {
		MockitoAnnotations.initMocks(this);

		model = new ExtendedModelMap();
		validUser = new User("validUser", "password123", "test@mail.com", false);
		existingUser = new User("user1", "pass1234", "mail@mail.com", false);
	}

	// signup

	@Test
	public void signup_initializesModelAndReturnsSignupView() {
		String view = controller.signup(model);

		assertEquals(SIGNUP_VIEW, view);
		assertEquals(false, model.asMap().get("wrongData"));
	}

	// registered: fluxo de sucesso

	@Test
	public void registered_successRedirectsToLogin() {
		when(userService.checkUser("validUser", "password123", "password123", "test@mail.com", false))
				.thenReturn(validUser);

		String view = controller.registered(model, "validUser", "test@mail.com", "password123", "password123");

		assertEquals(LOGIN_VIEW, view);
		assertTrue(model.asMap().isEmpty());
	}

	// registered: campos vazios

	@Test
	public void registered_rejectsEmptyUsername() {
		when(userService.checkUser("", "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);

		String view = controller.registered(model, "", "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The username can't be empty", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsEmptyPassword() {
		when(userService.checkUser("user1", "", "", "mail@mail.com", false)).thenReturn(null);

		String view = controller.registered(model, "user1", "mail@mail.com", "", "");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The password can't be empty", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsEmptyEmail() {
		when(userService.checkUser("user1", "pass1234", "pass1234", "", false)).thenReturn(null);

		String view = controller.registered(model, "user1", "", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The userMail can't be empty", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	// registered: validação de password (fronteiras e ROR: 6, 7, 8, 15, 16)

	@Test
	public void registered_rejectsDifferentPasswords() {
		when(userService.checkUser("user1", "pass1234", "pass9999", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass9999")).thenReturn(false);

		String view = controller.registered(model, "user1", "mail@mail.com", "pass1234", "pass9999");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The passwords are different.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsShortPasswordBelowBoundary6() {
		String pass6 = "123456";
		when(userService.checkUser("user1", pass6, pass6, "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch(pass6, pass6)).thenReturn(false);

		String view = controller.registered(model, "user1", "mail@mail.com", pass6, pass6);

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The password is too short.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsShortPasswordAtBoundary7() {
		String pass7 = "1234567";
		when(userService.checkUser("user1", pass7, pass7, "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch(pass7, pass7)).thenReturn(false);

		String view = controller.registered(model, "user1", "mail@mail.com", pass7, pass7);

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The password is too short.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsLongPasswordAtBoundary15() {
		String pass15 = "123456789012345";
		when(userService.checkUser("user1", pass15, pass15, "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch(pass15, pass15)).thenReturn(false);

		String view = controller.registered(model, "user1", "mail@mail.com", pass15, pass15);

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The password is too long.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsLongPasswordAboveBoundary16() {
		String pass16 = "1234567890123456";
		when(userService.checkUser("user1", pass16, pass16, "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch(pass16, pass16)).thenReturn(false);

		String view = controller.registered(model, "user1", "mail@mail.com", pass16, pass16);

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The password is too long.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_passwordWithinValidLengthRangeLeavesErrorEmptyWhenPasswordMatchFails() {
		String pass8 = "12345678";
		when(userService.checkUser("user1", pass8, pass8, "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch(pass8, pass8)).thenReturn(false);

		String view = controller.registered(model, "user1", "mail@mail.com", pass8, pass8);

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	// registered: validação de username (fronteiras e ROR: 3, 4, 5, 16, 17)

	@Test
	public void registered_rejectsShortUsernameBelowBoundary3() {
		String user3 = "abc";
		when(userService.checkUser(user3, "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName(user3)).thenReturn(false);

		String view = controller.registered(model, user3, "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The username is too short.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsShortUsernameAtBoundary4() {
		String user4 = "abcd";
		when(userService.checkUser(user4, "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName(user4)).thenReturn(false);

		String view = controller.registered(model, user4, "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The username is too short.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsLongUsernameAtBoundary16() {
		String user16 = "abcdefghijklmnop";
		when(userService.checkUser(user16, "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName(user16)).thenReturn(false);

		String view = controller.registered(model, user16, "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The username is too long.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsLongUsernameAboveBoundary17() {
		String user17 = "abcdefghijklmnopq";
		when(userService.checkUser(user17, "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName(user17)).thenReturn(false);

		String view = controller.registered(model, user17, "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The username is too long.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsInvalidCharactersInUsername() {
		when(userService.checkUser("user@name", "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName("user@name")).thenReturn(false);

		String view = controller.registered(model, "user@name", "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The username only can contains letters, numbers, - or _.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_validUsernameFormatLeavesErrorEmptyWhenCorrectNameFails() {
		String user5 = "abcde";
		when(userService.checkUser(user5, "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName(user5)).thenReturn(false);

		String view = controller.registered(model, user5, "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	// registered: validação de email

	@Test
	public void registered_rejectsInvalidEmailFormat() {
		when(userService.checkUser("user1", "pass1234", "pass1234", "invalid-email", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName("user1")).thenReturn(true);
		when(userService.isValidEmailAddress("invalid-email")).thenReturn(false);

		String view = controller.registered(model, "user1", "invalid-email", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("The email address is not correct.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	// registered: registro duplicado e fallback sem erro específico

	@Test
	public void registered_rejectsUsernameAlreadyInUse() {
		when(userService.checkUser("user1", "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName("user1")).thenReturn(true);
		when(userService.isValidEmailAddress("mail@mail.com")).thenReturn(true);
		when(userRepository.findByUsername("user1")).thenReturn(existingUser);

		String view = controller.registered(model, "user1", "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("There is another user with that username.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_rejectsEmailAlreadyInUse() {
		when(userService.checkUser("user1", "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName("user1")).thenReturn(true);
		when(userService.isValidEmailAddress("mail@mail.com")).thenReturn(true);
		when(userRepository.findByUsername("user1")).thenReturn(null);
		when(userRepository.findByUserMail("mail@mail.com")).thenReturn(existingUser);

		String view = controller.registered(model, "user1", "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("There is another user with that email address.", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}

	@Test
	public void registered_returnsSignupWithEmptyErrorWhenAllChecksPassButCheckUserReturnsNull() {
		when(userService.checkUser("user1", "pass1234", "pass1234", "mail@mail.com", false)).thenReturn(null);
		when(userService.passwordMatch("pass1234", "pass1234")).thenReturn(true);
		when(userService.correctName("user1")).thenReturn(true);
		when(userService.isValidEmailAddress("mail@mail.com")).thenReturn(true);
		when(userRepository.findByUsername("user1")).thenReturn(null);
		when(userRepository.findByUserMail("mail@mail.com")).thenReturn(null);

		String view = controller.registered(model, "user1", "mail@mail.com", "pass1234", "pass1234");

		assertEquals(SIGNUP_VIEW, view);
		assertEquals("", model.asMap().get("errorMessage"));
		assertEquals(true, model.asMap().get("wrongData"));
	}
}
