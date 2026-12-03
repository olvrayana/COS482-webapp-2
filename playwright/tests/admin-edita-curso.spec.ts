import { test, expect, Page } from '@playwright/test';

const ADMIN = 'admin';
const ADMIN_PASSWORD = 'pass';
const STUDENT = 'student-0';
const STUDENT_PASSWORD = 'pass-0';

const COURSE_NAME = 'Cocina Moderna';
const EDITED_NAME = 'Cocina Moderna Editado';
const EDITED_DESCRIPTION = 'Descricao editada pelo teste E2E';

async function login(page: Page, user: string, password: string) {
  await page.goto('/login');
  await page.locator('input[name="username"]').fill(user);
  await page.locator('input[name="password"]').fill(password);
  await page.locator('button[type="submit"]').click();
  await expect(page.getByRole('heading', { level: 1, name: 'The best way to learn' })).toBeVisible();
}

// Linha da tabela de cursos cujo campo "Name" tem o valor informado
function courseRow(page: Page, name: string) {
  return page.locator('tr', { has: page.locator(`input[name="newName"][value="${name}"]`) });
}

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

test('Admin edita nome e descrição de um curso e a mudança persiste', async ({ page }) => {
  await login(page, ADMIN, ADMIN_PASSWORD);

  await page.goto('/admin');
  const original = courseRow(page, COURSE_NAME);
  await expect(original).toBeVisible();
  const originalDescription = await original.locator('input[name="newDescription"]').inputValue();

  try {
    // Edição
    await original.locator('input[name="newName"]').fill(EDITED_NAME);
    await original.locator('input[name="newDescription"]').fill(EDITED_DESCRIPTION);
    await original.getByRole('button', { name: 'Save' }).click();

    // O controller redireciona de volta ao painel
    await expect(page).toHaveURL(/\/admin\/?$/);

    // Recarrega a página para provar que veio do banco e não do formulário
    await page.goto('/admin');
    const edited = courseRow(page, EDITED_NAME);
    await expect(edited).toBeVisible();
    await expect(edited.locator('input[name="newDescription"]')).toHaveValue(EDITED_DESCRIPTION);
    await expect(courseRow(page, COURSE_NAME)).toHaveCount(0);
  } finally {
    // Restaura o estado original (o nome interno é recalculado a partir do nome)
    await page.goto('/admin');
    const edited = courseRow(page, EDITED_NAME);
    if (await edited.count() > 0) {
      await edited.locator('input[name="newName"]').fill(COURSE_NAME);
      await edited.locator('input[name="newDescription"]').fill(originalDescription);
      await edited.getByRole('button', { name: 'Save' }).click();
      await expect(page).toHaveURL(/\/admin\/?$/);
    }
  }

  await page.goto('/admin');
  await expect(courseRow(page, COURSE_NAME)).toBeVisible();
});

test('Aluno não vê os cursos do painel administrativo', async ({ page }) => {
  await login(page, STUDENT, STUDENT_PASSWORD);

  await page.goto('/admin');

  await expect(page.locator('input[name="newName"]')).toHaveCount(0);
});

test.afterEach(async ({ page }) => {
  await page.goto('/');
  await page.getByText('Log Out').click();
  await expect(page.getByText('Log In')).toBeVisible();
});
