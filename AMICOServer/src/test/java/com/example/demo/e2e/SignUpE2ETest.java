package com.example.demo.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.htmlunit.HtmlUnitDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.embedded.LocalServerPort;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import com.example.demo.user.User;
import com.example.demo.user.UserRepository;

@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
public class SignUpE2ETest {

	private static final String NEW_USERNAME = "e2euser1";
	private static final String NEW_EMAIL = "e2euser1@mail.com";
	private static final String OTHER_EMAIL = "e2euser2@mail.com";
	private static final String VALID_PASSWORD = "password123";

	@LocalServerPort
	private int port;

	@Autowired
	private UserRepository userRepository;

	private WebDriver driver;
	private WebDriverWait wait;

	@BeforeEach
	public void openBrowser() {
		// false desativa o motor de JS (o formulário de cadastro é HTML puro), deixando o teste rápido e estável
		driver = new HtmlUnitDriver(false);
		wait = new WebDriverWait(driver, 10);
	}

	@AfterEach
	public void tearDown() {
		if (driver != null) {
			driver.quit();
		}
		User created = userRepository.findByUsername(NEW_USERNAME);
		if (created != null) {
			userRepository.delete(created);
		}
	}

	private String baseUrl() {
		return "http://localhost:" + port;
	}

	private void preencherEEnviarCadastro(String username, String email, String password, String repeatPassword) {
		driver.get(baseUrl() + "/signup");
		wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("username")));

		driver.findElement(By.name("username")).sendKeys(username);
		driver.findElement(By.name("userMail")).sendKeys(email);
		driver.findElement(By.name("password")).sendKeys(password);
		driver.findElement(By.name("repeatPassword")).sendKeys(repeatPassword);

		driver.findElement(By.cssSelector("button[type='submit']")).click();
	}

	@Test
	public void cadastroValidoAvancaParaTelaDeLoginEPersisteUsuario() {
		preencherEEnviarCadastro(NEW_USERNAME, NEW_EMAIL, VALID_PASSWORD, VALID_PASSWORD);

		wait.until(ExpectedConditions.invisibilityOfElementLocated(By.name("repeatPassword")));
		wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("username")));

		assertTrue(driver.findElements(By.cssSelector("p[style*='red']")).isEmpty());

		User created = userRepository.findByUsername(NEW_USERNAME);
		assertNotNull(created);
		assertEquals(NEW_EMAIL, created.getUserMail());
	}

	@Test
	public void cadastroComSenhasDiferentesExibeMensagemDeErroNaTela() {
		preencherEEnviarCadastro(NEW_USERNAME, NEW_EMAIL, VALID_PASSWORD, "outrasenha1");

		WebElement errorMsg = wait.until(
				ExpectedConditions.visibilityOfElementLocated(By.cssSelector("p[style*='red']")));

		assertEquals("The passwords are different., try again", errorMsg.getText().trim());
		assertNull(userRepository.findByUsername(NEW_USERNAME));
	}

	@Test
	public void cadastroComEmailInvalidoExibeMensagemDeErroNaTela() {
		preencherEEnviarCadastro(NEW_USERNAME, "email-invalido", VALID_PASSWORD, VALID_PASSWORD);

		WebElement errorMsg = wait.until(
				ExpectedConditions.visibilityOfElementLocated(By.cssSelector("p[style*='red']")));

		assertEquals("The email address is not correct., try again", errorMsg.getText().trim());
		assertNull(userRepository.findByUsername(NEW_USERNAME));
	}

	@Test
	public void cadastroComUsernameDuplicadoExibeMensagemDeErroNaTela() {
		preencherEEnviarCadastro(NEW_USERNAME, NEW_EMAIL, VALID_PASSWORD, VALID_PASSWORD);
		wait.until(ExpectedConditions.invisibilityOfElementLocated(By.name("repeatPassword")));

		preencherEEnviarCadastro(NEW_USERNAME, OTHER_EMAIL, VALID_PASSWORD, VALID_PASSWORD);

		WebElement errorMsg = wait.until(
				ExpectedConditions.visibilityOfElementLocated(By.cssSelector("p[style*='red']")));

		assertEquals("There is another user with that username., try again", errorMsg.getText().trim());
		assertNull(userRepository.findByUserMail(OTHER_EMAIL));
	}
}