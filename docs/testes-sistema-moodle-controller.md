# Testes de sistema das práticas do Moodle

Os dois cenários exercitam o AMICOurses no navegador, com os formulários,
as sessões, a persistência e o armazenamento de arquivos da aplicação.
O [spec Playwright](../playwright/tests/moodle-praticas.spec.ts) usa a
configuração e o Page Object de login do grupo.

## Cenários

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
verificam as rotas com MockMvc e conferem efeitos no banco e no disco. Os
dois E2E verificam os fluxos que as pessoas realizam na interface, incluindo
navegação, formulários, download e troca de sessão.

A suíte cobre reenvio com arquivo válido e alteração de nota existente.
Primeira entrega, primeira correção, nota fora da faixa (issue #13),
envio vazio (issue #14) e problemas na criação do registro inicial
(issue #16) ficam fora desses dois cenários.

## Execução

A validação local usou Node.js 20.19.5, Playwright 1.65.1 e Chromium pelo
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

Com a configuração padrão e o servidor do grupo na porta 8000, os dois
casos podem ser reproduzidos com `npm test -- moodle-praticas.spec.ts`.

## Resultados e evidências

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
