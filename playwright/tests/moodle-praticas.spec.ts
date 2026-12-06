import { expect, Locator, Page, test } from '@playwright/test';
import { UserJourneyPage } from '../pages/user-journey.page';

test.setTimeout(60_000);

async function selecionarEvaluation(page: Page) {
  // O link é renderizado antes de o Bootstrap registrar o controle da aba.
  await page.waitForFunction(() => typeof Reflect.get(window, 'jQuery')?.fn?.tab === 'function');
  await page.getByRole('link', { name: 'Evaluation', exact: true }).click();
  await expect(page.locator('#evaluation')).toBeVisible();
}

async function abrirAvaliacao(page: Page, usuario: string, senha: string) {
  const jornada = new UserJourneyPage(page);
  await jornada.login(usuario, senha);
  await jornada.openOwnProfile(usuario);
  const curso = page.locator('#inscribed-courses li').filter({ hasText: 'Introduction to AI' });
  await curso.getByRole('button').click();
  await page.getByRole('button', { name: 'History of AI', exact: true }).click();
  await selecionarEvaluation(page);
}

function enunciado(page: Page, numero: number) {
  return page.locator('#evaluation').getByRole('link', {
    name: new RegExp(`^\\d+\\.-.*Practice ${numero}$`),
  });
}

function pratica(page: Page, numero: number) {
  return enunciado(page, numero).locator('xpath=ancestor::ul[1]');
}

async function baixar(page: Page, link: Locator) {
  const [download] = await Promise.all([page.waitForEvent('download'), link.click()]);
  const stream = await download.createReadStream();
  const partes: Buffer[] = [];
  for await (const parte of stream) {
    partes.push(parte);
  }
  return Buffer.concat(partes);
}

async function reenviar(page: Page, atividade: Locator, entrega: string, arquivo: string, buffer: Buffer) {
  await atividade.locator('[name="newName"]').fill(entrega);
  await atividade.locator('[name="itemFile"]').setInputFiles({ name: arquivo, mimeType: 'text/plain', buffer });
  await atividade.getByRole('button', { name: /^(Modify|Save)$/ }).click();
  await selecionarEvaluation(page);
}

test('Moodle: aluno reenvia Practice 2 e baixa o novo arquivo', async ({ page }, testInfo) => {
  await abrirAvaliacao(page, 'student-5', 'pass-5');
  const atividade = pratica(page, 2);
  const nomeOriginal = await atividade.locator('[name="newName"]').inputValue();
  const arquivoOriginal = (await atividade.getByText(/^Uploaded:/).innerText()).replace(/^Uploaded:\s*/, '');
  const conteudoOriginal = await baixar(page, atividade.getByRole('link', { name: nomeOriginal, exact: true }));
  const novoNome = 'Practice 2 revisada por student-5';
  const novoConteudo = Buffer.from('COS482 | Practice 2 | Reenvio de student-5\n');
  expect(novoConteudo.equals(conteudoOriginal)).toBe(false);

  try {
    await reenviar(page, atividade, novoNome, 'practice-2-reenvio.txt', novoConteudo);
    await page.reload({ waitUntil: 'commit' });
    await selecionarEvaluation(page);
    const novoLink = atividade.getByRole('link', { name: novoNome, exact: true });
    await expect(novoLink).toBeVisible();
    expect(await baixar(page, novoLink)).toEqual(novoConteudo);
    await page.screenshot({ path: testInfo.outputPath('practice-2-reenvio.png') });
  } finally {
    await reenviar(page, atividade, nomeOriginal, arquivoOriginal, conteudoOriginal);
    await expect(atividade.getByText(`Uploaded: ${arquivoOriginal}`, { exact: true })).toBeVisible();
    expect(await baixar(page, atividade.getByRole('link', { name: nomeOriginal, exact: true }))).toEqual(conteudoOriginal);
  }
});

test('Moodle: professor altera a nota da Practice 1 e aluno consulta', async ({ page, browser, baseURL }, testInfo) => {
  await abrirAvaliacao(page, 'amicoTeacher', 'pass');
  // A lista do professor pode conter mais de uma prática no DOM renderizado.
  // O link da entrega começa com o endereço do enunciado da atividade.
  const enderecoPratica = await enunciado(page, 1).getAttribute('href');
  const entrega = page.locator(`#evaluation a[href^="${enderecoPratica}/"]`)
    .locator('xpath=ancestor::li[1]')
    .filter({ hasText: /Username\s*:\s*student-5\b/ });
  const nota = entrega.locator('[name="newCalification"]');
  const salvar = entrega.getByRole('button', { name: 'Save', exact: true });
  await expect(nota).toHaveValue('5.25');

  try {
    await test.step('Salvar a nota e conferir após recarregar', async () => {
      await nota.fill('8.5');
      await salvar.click();
      await page.reload({ waitUntil: 'commit' });
      await selecionarEvaluation(page);
      await expect(nota).toHaveValue('8.5');
    });
    await page.screenshot({ path: testInfo.outputPath('practice-1-professor.png') });

    const aluno = await browser.newContext({ baseURL, recordVideo: { dir: testInfo.outputPath('video-aluno') } });
    try {
      const paginaAluno = await aluno.newPage();
      await abrirAvaliacao(paginaAluno, 'student-5', 'pass-5');
      const notaAluno = pratica(paginaAluno, 1).locator('label').filter({ hasText: 'Calification' });
      await paginaAluno.screenshot({ path: testInfo.outputPath('practice-1-aluno.png') });
      await expect(notaAluno).toBeVisible();
      await expect(notaAluno).toHaveText('Calification : 8.5');
    } finally {
      await aluno.close();
    }
  } finally {
    await selecionarEvaluation(page);
    await nota.fill('5.25');
    await salvar.click();
    await selecionarEvaluation(page);
    await expect(nota).toHaveValue('5.25');
  }
});

test('Moodle: confidencialidade impede acesso de outro aluno à entrega', async ({ page, browser, baseURL }, testInfo) => {
  await abrirAvaliacao(page, 'student-5', 'pass-5');
  const entregaPropria = pratica(page, 1).getByRole('link', { name: 'practice 1', exact: true });
  const enderecoProtegido = await entregaPropria.getAttribute('href');
  const arquivoProprio = await baixar(page, entregaPropria);
  expect(arquivoProprio.toString('utf8')).toMatch(/^this is the practice 1 from student 5\r?\n?$/);
  await page.screenshot({ path: testInfo.outputPath('confidencialidade-proprietario.png') });

  const outroAluno = await browser.newContext({ baseURL, recordVideo: { dir: testInfo.outputPath('video-outro-aluno') } });
  try {
    const paginaOutroAluno = await outroAluno.newPage();
    await abrirAvaliacao(paginaOutroAluno, 'amico', 'pass');
    const entregaVisivel = pratica(paginaOutroAluno, 1).getByRole('link', { name: 'practice 1', exact: true });
    await expect(entregaVisivel).toBeVisible();
    expect(await entregaVisivel.getAttribute('href')).not.toBe(enderecoProtegido);
    await expect(paginaOutroAluno.locator(`a[href="${enderecoProtegido}"]`)).toHaveCount(0);
    await paginaOutroAluno.screenshot({ path: testInfo.outputPath('confidencialidade-outro-aluno.png') });

    const resposta = await paginaOutroAluno.goto(new URL(enderecoProtegido!, page.url()).href);
    expect(resposta).not.toBeNull();
    expect(resposta!.headers()['content-disposition']).toBeUndefined();
    expect(await resposta!.body()).toHaveLength(0);
  } finally {
    await outroAluno.close();
  }
});
