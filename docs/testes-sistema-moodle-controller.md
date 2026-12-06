# Testes de sistema das práticas do Moodle

O AMICOurses é exercitado no navegador por dois testes E2E funcionais
e um teste de sistema não funcional de segurança, voltado à
confidencialidade das entregas.
O [spec Playwright](../playwright/tests/moodle-praticas.spec.ts) usa a
configuração e o Page Object de login do grupo.

## Cenários funcionais

| Cenário | Pré-condições da carga inicial | Passos e resultado esperado |
| --- | --- | --- |
| Reenvio e download da Practice 2 | `student-5` está inscrito em Introduction to AI e já tem uma entrega editável em History of AI. | Entrar como aluno, abrir o curso, a disciplina e a aba Evaluation. Baixar o arquivo original, mudar o nome, selecionar um TXT não vazio de conteúdo diferente e salvar. Recarregar a página, confirmar o novo nome e baixar o arquivo pela interface. Os bytes baixados devem ser iguais aos enviados. |
| Revisão da nota da Practice 1 | `amicoTeacher` leciona na disciplina e a entrega de `student-5` já tem nota 5,25. | Entrar como professor, abrir Evaluation, localizar a Practice 1 e a linha de `student-5`, mudar a nota para 8,5 e salvar. Recarregar e conferir o valor do professor. Fazer login como aluno em um contexto independente e conferir 8,5 na Practice 1. |

Cada teste usa um registro diferente. A limpeza pela interface restaura o
nome e o arquivo da Practice 2 e a nota 5,25 da Practice 1. A execução local
usa H2 em memória e uma cópia descartável de `AMICOServer/files`. Após a
execução isolada e conjunta, os 56 arquivos da cópia tinham os mesmos hashes
SHA-256 dos respectivos arquivos originais.

## Escopo

Os seis [testes de integração](testes-integracao-moodle-controller.md)
verificam as rotas com MockMvc e conferem efeitos no banco e no disco.
Os dois E2E funcionais verificam o reenvio seguido do download e a alteração
de uma nota existente seguida da consulta pelo aluno. O teste não funcional
verifica a confidencialidade da entrega, comparando o download pelo
proprietário com o acesso pela interface e a navegação direta em outra
sessão de aluno.

Primeira entrega, primeira correção, nota fora da faixa (issue #13) e
envio vazio (issue #14) ficam fora dos cenários funcionais. A seção de
confidencialidade descreve a limitação de dados relacionada à issue #16.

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

A execução no GitHub Actions do commit `6800240`, após as correções do
SonarQube e antes da inclusão do teste de confidencialidade, aprovou
os **10 testes da suíte**, incluindo os dois E2E funcionais do Moodle,
com o Chromium padrão e zero falhas.
[Execução histórica do workflow E2E](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47552873417)

Resultados locais anteriores à inclusão do teste de confidencialidade:

| Execução | Aprovados | Falhos |
| --- | ---: | ---: |
| Reenvio e download, isolado | 1 | 0 |
| Alteração e consulta da nota, isolado | 1 | 0 |
| Dois testes do Moodle em conjunto | 2 | 0 |
| Suíte Playwright completa | 10 | 0 |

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

## Confidencialidade das entregas

O teste não funcional usa duas contas de demonstração matriculadas em
History of AI. `student-5` baixa sua entrega da Practice 1 pela interface,
e o teste compara o texto baixado com o da carga inicial. Em outro
contexto de navegador, `amico` vê o link da própria entrega e não vê o
endereço da entrega de `student-5`. A navegação direta ao endereço
protegido na sessão de `amico` deve retornar corpo vazio e nenhum
cabeçalho de anexo. A verificação usa a resposta do navegador e segue o
critério do teste de integração, que deixa o status HTTP livre.

As duas entregas da Practice 1 já existem na carga inicial e o teste
não altera arquivos nem notas. A carga não fornece uma segunda conta
matriculada com registros nas duas práticas. Na instância descartável,
a abertura da disciplina por `amico` usa a inicialização já existente
para a Practice 2. Por isso, esta execução parte de um banco recém-carregado
sem exclusões. A entrega protegida e a entrega própria usadas no cenário
já existem e não são geradas pelo teste. A issue #16 continua relevante
para bases em que foram excluídos registros.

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
| Suíte Playwright completa, execução local | 11 | 0 |

No commit `ec72ac6` da `master`, os **11 testes Playwright passaram
no GitHub Actions**, incluindo os dois E2E funcionais do Moodle e o
teste de confidencialidade, com zero falhas.
[Execução Playwright na master](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368212)

O proprietário recebeu o conteúdo esperado. A outra sessão não exibiu
o link protegido e recebeu resposta sem corpo e sem cabeçalho de anexo
ao navegar diretamente para o recurso. Os arquivos originais conservaram
os mesmos hashes após a execução.

- Sessão do proprietário — [captura](evidencias/moodle/e2e/confidencialidade-proprietario.png) e [vídeo](evidencias/moodle/e2e/confidencialidade-proprietario.webm).
- Sessão do outro aluno — [captura](evidencias/moodle/e2e/confidencialidade-outro-aluno.png) e [vídeo](evidencias/moodle/e2e/confidencialidade-outro-aluno.webm).
