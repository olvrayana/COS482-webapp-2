import { test, expect } from '@playwright/test';
import { UserJourneyPage } from '../pages/user-journey.page';

const PASSWORD = 'Password123';

function generateUniqueUsername(prefix: string): string {
  // Mantém entre 5 e 15 caracteres em ^[a-zA-Z0-9_-]*$
  const suffix = `${Date.now().toString().slice(-5)}${Math.floor(Math.random() * 10)}`;
  return `${prefix}_${suffix}`;
}

test.describe('SignUpController - Testes de Sistema / E2E', () => {
  let journey: UserJourneyPage;
  let createdInternalName: string | null = null;

  test.beforeEach(async ({ page }) => {
    journey = new UserJourneyPage(page);
    createdInternalName = null;
    await journey.ensureLoggedOut();
  });

  test.afterEach(async ({ page, request }) => {
    const logOut = page.getByText('Log Out');
    if (await logOut.isVisible().catch(() => false)) {
      await logOut.click();
      await expect(page.getByText('Log In')).toBeVisible();
    }

    if (createdInternalName) {
      await UserJourneyPage.deleteUserAsAdmin(request, createdInternalName);
      createdInternalName = null;
    }
  });

  test('deve cadastrar novo usuário válido e permitir login', async ({ page }) => {
    const username = generateUniqueUsername('su_ok');
    const internalName = username.toLowerCase();
    const email = `${internalName}@ufrj.br`;

    await journey.goToSignUp();
    await journey.submitSignUp({
      username,
      email,
      password: PASSWORD,
      repeatPassword: PASSWORD,
    });
    createdInternalName = internalName;

    await expect(page.getByRole('heading', { name: 'Login Now' })).toBeVisible();
    await journey.login(username, PASSWORD);
  });

  test('deve recusar cadastro com senhas divergentes', async ({ page, request }) => {
    const username = generateUniqueUsername('su_pw');
    const email = `${username.toLowerCase()}@ufrj.br`;

    await journey.goToSignUp();
    await journey.submitSignUp({
      username,
      email,
      password: PASSWORD,
      repeatPassword: 'OutraSenha1',
    });

    await expect(page.getByText('The passwords are different., try again')).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Sign Up Now' })).toBeVisible();

    const loginCheck = await request.get('/api/logIn', {
      headers: {
        Authorization: UserJourneyPage.basicAuthHeader(username, PASSWORD),
      },
    });
    expect(loginCheck.status()).toBe(401);
  });

  test('deve recusar cadastro com e-mail inválido', async ({ page, request }) => {
    const username = generateUniqueUsername('su_em');

    await journey.goToSignUp();
    await journey.submitSignUp({
      username,
      email: 'email-invalido',
      password: PASSWORD,
      repeatPassword: PASSWORD,
    });

    await expect(page.getByRole('heading', { name: 'Sign Up Now' })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Login Now' })).toHaveCount(0);

    const loginCheck = await request.get('/api/logIn', {
      headers: {
        Authorization: UserJourneyPage.basicAuthHeader(username, PASSWORD),
      },
    });
    expect(loginCheck.status()).toBe(401);
  });

  test('deve recusar cadastro com username já existente', async ({ page }) => {
    const uniqueEmail = `${generateUniqueUsername('su_dup').toLowerCase()}@ufrj.br`;

    await journey.goToSignUp();
    await journey.submitSignUp({
      username: 'student-0',
      email: uniqueEmail,
      password: PASSWORD,
      repeatPassword: PASSWORD,
    });

    await expect(page.getByText('There is another user with that username., try again')).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Sign Up Now' })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Login Now' })).toHaveCount(0);
  });
});
