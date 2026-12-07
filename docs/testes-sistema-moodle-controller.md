# Testes de sistema das práticas do Moodle

O AMICOurses é exercitado no navegador por dois testes E2E funcionais
e um teste de sistema não funcional de segurança, voltado à
confidencialidade das entregas.
O [spec Playwright](../playwright/tests/moodle-praticas.spec.ts) usa a
configuração e o Page Object de login do grupo.

## Teste 1 — Reenvio e download da Practice 2

- **Objetivo.** Confirmar que o reenvio atualiza o nome e o arquivo da entrega.
- **Estado inicial.** O aluno `student-5` já tem uma entrega editável em History of AI, no curso Introduction to AI.
- **Ações.** O aluno entra na disciplina, abre a aba Evaluation, baixa a entrega original, muda seu nome, seleciona um novo TXT com conteúdo diferente, salva e recarrega a página.
- **Verificações.** O novo nome deve continuar visível após a recarga. O arquivo baixado deve ter exatamente os mesmos bytes do novo TXT enviado.
- **Resultado.** O novo nome permaneceu visível e os bytes coincidiram.

## Teste 2 — Alteração e consulta da nota da Practice 1

- **Objetivo.** Confirmar que a nota alterada pelo professor fica disponível para o aluno.
- **Estado inicial.** O professor `amicoTeacher` leciona na disciplina e a entrega de `student-5` tem nota 5,25.
- **Ações.** O professor localiza a entrega, muda a nota para 8,5, salva e recarrega a página. Depois, o aluno entra em uma sessão independente e abre a mesma atividade.
- **Verificações.** A nota deve permanecer em 8,5 na sessão do professor após a recarga e aparecer na Practice 1 para o aluno.
- **Resultado.** As duas sessões mostraram 8,5.

## Confidencialidade das entregas

- **Objetivo.** Verificar que um aluno matriculado só consegue baixar a própria entrega.
- **Estado inicial.** A Practice 1 de History of AI já tem entregas de `student-5` e `amico`, com arquivos distintos.
- **Ações.** `student-5` baixa sua entrega pela interface. Em outro contexto de navegador, `amico` abre a atividade e, em seguida, o navegador acessa diretamente o endereço da primeira entrega.
- **Verificações.** O download do dono deve conter o texto esperado. Na Practice 1, a interface de `amico` deve mostrar o link da própria entrega e omitir o link protegido. Na navegação direta, as asserções exigem corpo vazio e ausência do cabeçalho de anexo, sem exigir um status HTTP específico.
- **Resultado.** O proprietário recebeu o conteúdo esperado. Na Practice 1, `amico` viu o link da própria entrega, e o link protegido estava ausente. A resposta direta ficou sem corpo e sem cabeçalho de anexo.

## Preparação, limpeza e escopo

O H2 em memória oferece um banco descartável para a execução, e o servidor
usa uma cópia de `AMICOServer/files`. Após os testes funcionais, a própria
interface restaura o nome e o arquivo da Practice 2 e a nota 5,25 da
Practice 1. Isso preserva as condições conhecidas para novas execuções.
Após as execuções isoladas e em conjunto dos testes funcionais, os 56
arquivos da cópia tinham os mesmos hashes SHA-256 dos originais. A
restauração da nota foi conferida separadamente pela interface.

O teste de confidencialidade usa duas entregas já presentes na carga e
não altera arquivos nem notas. A visita de `amico` à disciplina inicializa o
registro ausente da Practice 2.
A execução usa uma carga intacta, pois a criação automática pode falhar
depois de exclusões, conforme a issue #16.

Os cenários funcionais cobrem reenvio com arquivo válido e revisão de nota
existente. A primeira entrega e a primeira correção ficam fora desse
recorte. A [integração](testes-integracao-moodle-controller.md) verifica
as rotas por MockMvc e os efeitos no banco e no disco.

## Execução

A validação local anterior ao teste de confidencialidade usou Node.js
20.19.5, Playwright 1.65.1 e Chromium pelo
canal `chrome`, com o Chrome instalado. As configurações temporárias
herdaram `testDir` e `video: 'on'` do grupo e ajustaram apenas o canal e a
`baseURL`, para `http://127.0.0.1:8001` nos testes do Moodle e
`http://127.0.0.1:8002` na suíte completa.
Para a suíte completa, foi usada outra instância com a carga inicial
intacta, pois o cenário de inscrição do grupo altera o estado do aluno.

O [workflow E2E](../.github/workflows/e2e.yml) roda em Ubuntu com JDK 8 e
Node 20. Ele instala o Chromium distribuído pelo Playwright e roda
`npx playwright test` com a [configuração padrão](../playwright/playwright.config.ts),
que aponta para `http://localhost:8000` e publica os vídeos em `e2e-videos`.
O spec usa essa mesma descoberta de testes e não exige as configurações
locais. Os aliases usados no login pertencem à carga de demonstração.

A partir da pasta `playwright`, os comandos de teste foram executados
sequencialmente, com um worker.

```powershell
node node_modules/playwright/cli.js test -c playwright.limpo.config.ts moodle-praticas.spec.ts -g 'professor altera' --workers=1 --output=registro-nota --reporter=line
node node_modules/playwright/cli.js test -c playwright.limpo.config.ts moodle-praticas.spec.ts -g 'reenvia' --workers=1 --output=registro-reenvio --reporter=line
node node_modules/playwright/cli.js test -c playwright.limpo.config.ts moodle-praticas.spec.ts --workers=1 --output=registro-moodle --reporter=line
node node_modules/playwright/cli.js test -c playwright.suite.config.ts --workers=1 --output=registro-suite --reporter=line
```

Com a configuração padrão e o servidor do grupo na porta 8000,
`npm test -- moodle-praticas.spec.ts` executa os três testes do Moodle.

## Resultados e evidências

Os dois E2E funcionais passaram no GitHub Actions em `6800240`, antes da
inclusão do teste de confidencialidade.
[Execução histórica do workflow E2E](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47552873417)

Resultados locais anteriores à inclusão do teste de confidencialidade:

| Execução | Aprovados | Falhos |
| --- | ---: | ---: |
| Reenvio e download, isolado | 1 | 0 |
| Alteração e consulta da nota, isolado | 1 | 0 |
| Dois testes do Moodle em conjunto | 2 | 0 |

- Practice 2 manteve o novo nome após a recarga, e o download devolveu os
  mesmos bytes enviados. Após a limpeza, a interface mostrou o nome original
  e o download voltou a devolver os bytes originais.
  [Captura](evidencias/moodle/e2e/practice-2-reenvio.png) ·
  [Vídeo](evidencias/moodle/e2e/practice-2-reenvio.webm)
- Practice 1 exibiu 8,5 após a recarga na sessão do professor e na sessão
  independente do aluno. O professor restaurou 5,25 pela interface.
  [Captura do professor](evidencias/moodle/e2e/practice-1-professor.png) ·
  [Vídeo do professor](evidencias/moodle/e2e/practice-1-professor.webm) ·
  [Captura do aluno](evidencias/moodle/e2e/practice-1-aluno.png) ·
  [Vídeo do aluno](evidencias/moodle/e2e/practice-1-aluno.webm)

## Execução após incluir a confidencialidade

Na validação local, uma configuração temporária herdou a configuração do
grupo e selecionou o canal Chrome instalado. O servidor rodou com H2
em memória, na porta 8000, sobre uma cópia dos arquivos de demonstração.
Os comandos, executados a partir de `playwright`, foram:

```powershell
node node_modules/playwright/cli.js test -c playwright.confidencialidade.config.ts moodle-praticas.spec.ts -g confidencialidade --output=conf-isolado --reporter=line
node node_modules/playwright/cli.js test -c playwright.confidencialidade.config.ts moodle-praticas.spec.ts --workers=2 --output=conf-moodle --reporter=line
node node_modules/playwright/cli.js test -c playwright.confidencialidade.config.ts --workers=2 --output=conf-suite --reporter=line
```

| Execução local após incluir o teste de segurança | Aprovados | Falhos |
| --- | ---: | ---: |
| Confidencialidade, isolado | 1 | 0 |
| Dois E2E funcionais e um teste de confidencialidade | 3 | 0 |

Os três testes do Moodle também passaram nas execuções coletivas aprovadas
de [`ec72ac6` na master](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368212)
e de [`fee5ee7`](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47730959775).

A captura de `amico` foi tirada antes da navegação direta. As capturas e os vídeos registram a interface. As asserções do spec e o resultado aprovado documentam a verificação da resposta HTTP.

- Sessão do proprietário — [captura](evidencias/moodle/e2e/confidencialidade-proprietario.png) e [vídeo](evidencias/moodle/e2e/confidencialidade-proprietario.webm).
- Sessão do outro aluno — [captura](evidencias/moodle/e2e/confidencialidade-outro-aluno.png) e [vídeo](evidencias/moodle/e2e/confidencialidade-outro-aluno.webm).
