import { test, expect, Page } from '@playwright/test';

// Testes E2E dos casos em que a inscrição em curso é recusada
// (CT-INSC-01, CT-INSC-04 e CT-INSC-05 da Entrega 1).
// Usa o aluno student-1, que nos dados iniciais está inscrito em
// "Introduction to AI" e concluiu "AI Advanced Tips".
const USER = 'student-1';
const PASSWORD = 'pass-1';

const AVISO_LOGIN = 'To register for a course it is necessary to be logged into the system';
const AVISO_INSCRITO = 'You are already registered in this course.';
const AVISO_CONCLUIDO = 'You have already completed this course.';

test.beforeEach(async ({ page }) => {
  await page.goto('/');

  // Espera o cabeçalho renderizar (visitante vê "Log In", usuário logado vê "Log Out")
  const logIn = page.getByText('Log In');
  const logOut = page.getByText('Log Out');
  await expect(logIn.or(logOut)).toBeVisible();

  // Estado inicial: visitante
  if (await logOut.isVisible()) {
    await logOut.click();
  }
  await expect(logIn).toBeVisible();
});

async function login(page: Page) {
  await page.goto('/login');
  await page.locator('input[name="username"]').fill(USER);
  await page.locator('input[name="password"]').fill(PASSWORD);
  await page.locator('button[type="submit"]').click();
  await expect(page.getByRole('heading', { level: 1, name: 'The best way to learn' })).toBeVisible();
}

async function clicaEmAddCourse(page: Page, internalName: string, nomeDoCurso: string) {
  await page.goto(`/course/${internalName}`);
  await expect(page.getByRole('heading', { level: 1, name: nomeDoCurso, exact: true })).toBeVisible();
  await page.getByRole('link', { name: 'Add Course' }).click();
}

test('Visitante sem login tenta se inscrever e recebe o aviso de login', async ({ page }) => {
  await clicaEmAddCourse(page, 'introduction-to-ai2', 'Introduction to AI2');

  // Volta para a página do curso com o aviso, sem ir para nenhum perfil
  await expect(page).toHaveURL(/\/course\/introduction-to-ai2$/);
  await expect(page.getByRole('alert')).toContainText(AVISO_LOGIN);
});

test('Aluno tenta se inscrever em curso em que já está inscrito', async ({ page }) => {
  await login(page);

  await clicaEmAddCourse(page, 'introduction-to-ai', 'Introduction to AI');

  await expect(page).toHaveURL(/\/course\/introduction-to-ai(\.html)?$/);
  await expect(page.getByRole('alert')).toContainText(AVISO_INSCRITO);
});

test('Aluno tenta se inscrever em curso que já concluiu', async ({ page }) => {
  await login(page);

  await clicaEmAddCourse(page, 'ai-advanced-tips', 'AI Advanced Tips');

  await expect(page).toHaveURL(/\/course\/ai-advanced-tips(\.html)?$/);
  await expect(page.getByRole('alert')).toContainText(AVISO_CONCLUIDO);
  // A mensagem de curso concluído tem prioridade sobre a de já inscrito
  await expect(page.getByRole('alert')).not.toContainText(AVISO_INSCRITO);
});

test.afterEach(async ({ page }) => {
  const logOut = page.getByText('Log Out');
  if (await logOut.isVisible()) {
    await logOut.click();
    await expect(page.getByText('Log In')).toBeVisible();
  }
});
