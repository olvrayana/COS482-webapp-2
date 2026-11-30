import { test, expect } from '@playwright/test';
import { UserJourneyPage } from '../pages/user-journey.page';

const PASSWORD = 'senha123';

function generateUniqueUsername(): string {
  // UserService.correctName exige entre 5 e 15 caracteres em ^[a-zA-Z0-9_-]*$
  const suffix = `${Date.now().toString().slice(-5)}${Math.floor(Math.random() * 10)}`;
  return `e2e_usr_${suffix}`;
}

test.describe('UserService - Testes de Sistema / E2E (Thomas Cardoso)', () => {
  let journey: UserJourneyPage;
  let createdInternalName: string | null = null;

  test.beforeEach(async ({ page }) => {
    journey = new UserJourneyPage(page);
    createdInternalName = null;
    await journey.ensureLoggedOut();
  });

  test.afterEach(async ({ page, request }) => {
    // Garante limpeza de sessão no navegador
    const logOut = page.getByText('Log Out');
    if (await logOut.isVisible().catch(() => false)) {
      await logOut.click();
      await expect(page.getByText('Log In')).toBeVisible();
    }

    // Remove o usuário criado via API administrativa (exercita UserService.deleteUser)
    if (createdInternalName) {
      await UserJourneyPage.deleteUserAsAdmin(request, createdInternalName);
      createdInternalName = null;
    }
  });

  test('Cadastro com validação, login, atualização de perfil e exclusão de conta (Thomas Cardoso)', async ({
    page,
    request,
  }) => {
    const username = generateUniqueUsername();
    const internalName = username.toLowerCase();
    const email = `${internalName}@exemplo.com.br`;

    // 1. Fluxo de erro no cadastro: senhas divergentes (SignUpController + UserService.passwordMatch)
    await journey.goToSignUp();
    await journey.submitSignUp({
      username,
      email,
      password: PASSWORD,
      repeatPassword: 'outrasenha',
    });
    await expect(page.getByText('The passwords are different., try again')).toBeVisible();

    // 2. Fluxo feliz de cadastro (UserService.checkUser)
    await journey.submitSignUp({
      username,
      email,
      password: PASSWORD,
      repeatPassword: PASSWORD,
    });
    createdInternalName = internalName;
    await expect(page.getByRole('heading', { name: 'Login Now' })).toBeVisible();

    // 3. Autenticação real com a conta recém-criada
    await journey.login(username, PASSWORD);

    // 4. Visualização do perfil próprio
    await journey.openOwnProfile(username);
    await expect(page.getByText(email)).toBeVisible();

    // 5. Atualização de perfil via PUT /api/users/{internalName} (exercita UserService.updateUser)
    const updateStatus = await journey.updateProfileViaApi(internalName, {
      userFirstName: 'Heleno',
      userLastName: 'Professor',
      userAddress: 'Rua das Flores, 45',
      phoneNumber: '389999988',
      interests: 'Qualidade de Software',
    });
    expect(updateStatus).toBe(200);

    await page.reload();
    await expect(page.locator('#about')).toContainText('Heleno');
    await expect(page.locator('#about')).toContainText('Professor');
    await expect(page.locator('#about')).toContainText('389999988');
    const interestsSection = page.locator('#interests');
    await interestsSection.scrollIntoViewIfNeeded();
    await expect(interestsSection).toContainText('Qualidade de Software');

    // 6. Logout e exclusão administrativa com verificação de revogação de acesso
    await journey.logout();
    const deleteStatus = await UserJourneyPage.deleteUserAsAdmin(request, internalName);
    expect(deleteStatus).toBe(200);
    createdInternalName = null;

    const loginAfterDelete = await request.get('/api/logIn', {
      headers: {
        Authorization: UserJourneyPage.basicAuthHeader(username, PASSWORD),
      },
    });
    expect(loginAfterDelete.status()).toBe(401);
  });

  test('[Opcional - Não Funcional] Segurança (controle de acesso RBAC) e desempenho (latência <= 2000 ms)', async ({
    page,
    request,
  }) => {
    // 1. Segurança - visitante sem sessão é redirecionado ao login ao tentar acessar perfil protegido
    await page.goto('/profile/amico');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('heading', { name: 'Login Now' })).toBeVisible();

    // 2. Segurança - endpoint autenticado exige credenciais (401) e exclusão por aluno retorna 403
    const unauthProfile = await request.get('/api/users/myProfile');
    expect(unauthProfile.status()).toBe(401);

    const forbiddenDelete = await request.delete('/api/users/student-0', {
      headers: {
        Authorization: UserJourneyPage.basicAuthHeader('amico', 'pass'),
      },
    });
    expect(forbiddenDelete.status()).toBe(403);

    // 3. Desempenho - páginas públicas críticas respondem com HTTP 200 dentro do limite de 2000 ms
    const startHome = Date.now();
    const homeResponse = await request.get('/');
    const homeElapsedMs = Date.now() - startHome;
    expect(homeResponse.status()).toBe(200);
    expect(homeElapsedMs).toBeLessThan(2000);

    const startSignUp = Date.now();
    const signUpResponse = await request.get('/signup');
    const signUpElapsedMs = Date.now() - startSignUp;
    expect(signUpResponse.status()).toBe(200);
    expect(signUpElapsedMs).toBeLessThan(2000);
  });
});
