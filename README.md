# COS482 - Qualidade de Software - Entrega 2

[Relatório coletivo da Entrega 2 no Google Docs](https://docs.google.com/document/d/1f98bAOTet-PSBj4_kh6gUGhWyvV7omBF7IBDBPvgNhQ/edit?tab=t.0)

Fork do projeto [AMICOurses](https://github.com/analpa1997/AMICOurses) usado pela disciplina COS482 (2026.2) para a aplicação dos conceitos de qualidade e teste de software. O conteúdo original do projeto está preservado abaixo da seção [Projeto original](#projeto-original).

## Distribuição de tarefas por integrante

| Integrante | Tarefas (Entrega 2) |
| --- | --- |
| Gabriella Lima | Testes unitários do `MoodleController` com Mockito, cobertura JaCoCo, análise de mutação com PIT, testes de integração com MockMvc e H2, dois E2E funcionais e um teste de confidencialidade com Playwright, avaliação ISO/IEC 25010:2023 e inspeção e correções do SonarQube. |
| Beatriz Farias | Teste de integração do `AdminController`; teste E2E de inscrição em curso (Playwright); testes unitários aprimorados do `AdminController`; análise estrutural (97,22% todas-arestas) e de mutação (PIT 93%) no `AdminController`; correções do SonarQube no `StudyItemService` (injeção por construtor e path injection) |
| Rayana Oliveira |Testes unitários do SignUpController (21 testes); testes de integração do SignUpController (7 testes); teste E2E com HtmlUnitDriver (SignUpE2ETest); avaliação ISO/IEC 25010:2023; análise estrutural (100% desvios/linhas) e de mutação (PIT 100%) no SignUpController; correções do SonarQube no SignUpController (injeção por construtor e método HTTP explícito em /signup) |
| Thomas Cardoso | Testes unitários aprimorados com Mockito (`UserServiceTest`); teste de integração (`UserServiceIntegrationTest`); avaliação ISO/IEC 25010; teste E2E + teste não funcional opcional (Playwright); análise estrutural (100% todas-arestas) e de mutação (PIT 96%) no `UserService`; correções do SonarQube no `UserService` (`javabugs:S2259` NPE em `passwordMatch` e 3× `java:S6813` injeção por método compatível com `AdminController`) |
| Giulia Cadorin | Testes unitários aprimorados com Mockito do `CourseInformationController` (27 testes); teste de integração (11 testes); avaliação ISO/IEC 25010; teste E2E das recusas de inscrição em curso (Playwright, 3 testes); correção do formato das datas (issue #9); análise estrutural (100% todas-arestas) e de mutação (PIT 97%) no `CourseInformationController`; correções do SonarQube nessa classe (injeção por construtor, `@GetMapping` e `try-with-resources`) |

## 1. Testes unitários melhorados (Mockito)

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [AdminControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/AdminControllerTest.java) | Suíte unitária do `AdminController` ampliada de 21 para 27 testes: limites de username (4/5/15/16 caracteres), caracteres especiais, edição parcial do curso, exclusão que preserva as outras matrículas, painel com listas vazias e propagação de exceção do `CourseService`.| Beatriz Farias |
| [UserServiceTest.java](AMICOServer/src/test/java/com/example/demo/controllers/UserServiceTest.java) | Suíte unitária JUnit 5 + Mockito expandida para 31 testes com isolamento de repositórios/serviços e sistema de arquivos (`@TempDir`), validação de hash BCrypt, AVL completa e cobertura de `getImgPath` e `saveImg`. | Thomas Cardoso |
| [SignUpControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/SignUpControllerTest.java) | Suíte unitária do 'SignUpController' expandida para 21 testes cobrindo GET /signup, POST /registered, validações de campos, senhas, e-mail, username e duplicidade. | Rayana Oliveira |
| [CourseInformationControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/CourseInformationControllerTest.java) | Suíte unitária do `CourseInformationController` ampliada de 18 para 27 testes (repositórios, `CourseService`, `SessionUserComponent`, `Course` e `User` são mocks). Além dos testes de `addCourseToUser` da Entrega 1, cobre `course`, `subjects`, `skills`, `getCourseImage` (imagem encontrada e 404, com `@TempDir`), o formato das datas (issue #9) e listas vazias imutáveis. | Giulia Cadorin |
| [MoodleControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/MoodleControllerTest.java) | Suíte ampliada de 29 para 43 testes. Cobre permissões, seleção e download de entregas, limites válidos de nota e envio de arquivos. | Gabriella Lima |

O [relatório do MoodleController](docs/tecnicas-teste-cobertura-mutacao-moodle-controller.md) compara a [evidência inicial](artifacts/baseline-moodle-entrega2-323d460.zip) com a [medição ao concluir a etapa unitária](artifacts/moodle-testes-unitarios-entrega2-final.zip), que registrou **92/94 mutantes mortos (97,87%)** antes das correções do SonarQube. A medição atual, após a inspeção, registra **137/154 branches (88,96%)** e **85/87 mutantes mortos (97,70%)**. [Resultados após a inspeção](docs/inspecao-moodle-controller.md#regressão)

## 2. Testes de integração

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [AdminControllerIntegrationTest.java](AMICOServer/src/test/java/com/example/demo/controllers/AdminControllerIntegrationTest.java) | Classe de teste de integração do `AdminController`: contexto Spring completo (`@SpringBootTest` + `MockMvc`), sem mocks, login real e verificação no banco H2. Cobre criação de professor e edição de curso pelo admin e a recusa para aluno. | Beatriz Farias |
| [UserServiceIntegrationTest.java](AMICOServer/src/test/java/com/example/demo/controllers/UserServiceIntegrationTest.java) | Testes de integração do `UserService` (`@SpringBootTest` + `MockMvc`, sem mocks): persistência H2 + BCrypt, `SignUpController` -> `UserService` -> login real, `UsersRestController` (`PUT/GET/DELETE`), upload/leitura real de foto em disco, RBAC (`401`/`403`) e exclusão em cascata com cursos e práticas. | Thomas Cardoso |
| [SignUpControllerIntegrationTest.java](AMICOServer/src/test/java/com/example/demo/controllers/SignUpControllerIntegrationTest.java) | Classe de teste de integração do SignUpController (7 testes): fluxo completo de cadastro, validação de erros/duplicidade no banco e integração com login. | Rayana Oliveira |
| [CourseInformationControllerIntegrationTest.java](AMICOServer/src/test/java/com/example/demo/controllers/CourseInformationControllerIntegrationTest.java) | 11 testes de integração do `CourseInformationController` com o contexto Spring completo (`@SpringBootTest` + `MockMvc`), sem mocks: login real, inscrição gravada no H2 (usuário, lista de inscritos e contador do curso), recusas por falta de login, curso já inscrito e curso concluído, aviso que some na visita seguinte, páginas de disciplinas e habilidades e imagem do curso (200 e 404). | Giulia Cadorin |
| [MoodleControllerIntegrationTest.java](AMICOServer/src/test/java/com/example/demo/controllers/MoodleControllerIntegrationTest.java) | Seis cenários com login real, persistência H2 e arquivos de teste. Cobrem envio e download, correção, proteção de entrega alheia, adição de módulo e exclusão de atividade. [Relatório](docs/testes-integracao-moodle-controller.md) · [Evidências](artifacts/moodle-testes-integracao-entrega2.txt) · [CI Maven na master, 185 aprovados](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368402). | Gabriella Lima |

## 3. Medidas dos atributos de qualidade (ISO/IEC 25010)

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [qualidade-iso-25010-user-service.md](docs/qualidade-iso-25010-user-service.md) | Avaliação dos atributos de qualidade ISO/IEC 25010 (2011 vs. 2023) com escala ordinal explícita, níveis alvo requeridos, justificativas para o AMICOurses/`UserService` e métricas observáveis. | Thomas Cardoso |
| [qualidade-iso-25010-admin-controller.md](docs/qualidade-iso-25010-admin-controller.md) | Avaliação dos atributos de qualidade ISO/IEC 25010 (2011 vs. 2023) para o `AdminController`, com níveis alvo, justificativas, métricas observáveis e lacunas conhecidas entre o requerido e o implementado. | Beatriz Farias |
| [qualidade-iso-25010-signup-controller.md](docs/qualidade-iso-25010-signup-controller.md) | Avaliação dos atributos de qualidade ISO/IEC 25010:2023 (vs. 2011) para o SignUpController e fluxo de cadastro, com escala ordinal, níveis alvo, justificativas no AMICOurses e métricas observáveis. | Rayana Oliveira |
| [qualidade-iso-25010-course-information-controller.md](docs/qualidade-iso-25010-course-information-controller.md) | Avaliação dos atributos de qualidade ISO/IEC 25010 (2011 vs. 2023) para o `CourseInformationController` (páginas do curso e inscrição), com escala ordinal, níveis alvo, justificativas, métricas observáveis e as lacunas conhecidas entre o requerido e o implementado. | Giulia Cadorin |
| [qualidade-iso-25010-moodle-controller.md](docs/qualidade-iso-25010-moodle-controller.md) | Avaliação ISO/IEC 25010:2023 da visualização da disciplina, da gestão de módulos e materiais e do fluxo de práticas, com critérios de aceitação para adequação funcional e segurança. | Gabriella Lima |

## 4. Testes de sistema / E2E (ao menos um por integrante)

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [admin-edita-curso.spec.ts](playwright/tests/admin-edita-curso.spec.ts) | Teste E2E (Playwright) do `AdminController`: admin faz login, edita nome e descrição de um curso em `/admin`, confirma a persistência após recarregar e restaura o estado original; outro teste confirma que o aluno não vê os cursos do painel. | Beatriz Farias |
| [inscricao-curso.spec.ts](playwright/tests/inscricao-curso.spec.ts) | Teste E2E (Playwright): aluno faz login e se inscreve no curso "Cocina Moderna"; confirma o redirecionamento ao perfil e o curso em "Inscribed Courses". | Beatriz Farias |
| [moodle-praticas.spec.ts](playwright/tests/moodle-praticas.spec.ts) | Dois testes Playwright para reenvio e download de uma prática e para revisão e consulta de nota. [Relatório](docs/testes-sistema-moodle-controller.md) · [Reenvio: captura](docs/evidencias/moodle/e2e/practice-2-reenvio.png) e [vídeo](docs/evidencias/moodle/e2e/practice-2-reenvio.webm) · [Professor: captura](docs/evidencias/moodle/e2e/practice-1-professor.png) e [vídeo](docs/evidencias/moodle/e2e/practice-1-professor.webm) · [Aluno: captura](docs/evidencias/moodle/e2e/practice-1-aluno.png) e [vídeo](docs/evidencias/moodle/e2e/practice-1-aluno.webm). | Gabriella Lima |
| [Confidencialidade das entregas](playwright/tests/moodle-praticas.spec.ts) | Teste de sistema não funcional com Playwright. Compara o download do proprietário com a interface e a resposta ao acesso direto em outra sessão de aluno. [Relatório e evidências](docs/testes-sistema-moodle-controller.md#confidencialidade-das-entregas) · [CI Playwright na master, 11 aprovados](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368212). | Gabriella Lima |
| [cadastro-perfil-usuario.spec.ts](playwright/tests/cadastro-perfil-usuario.spec.ts) | Teste E2E funcional (Playwright + Page Object [user-journey.page.ts](playwright/pages/user-journey.page.ts)): validação de erro no cadastro, criação de conta única, login, perfil, atualização via `UserService.updateUser`, logout e exclusão administrativa; inclui teste não funcional opcional de segurança (RBAC) e desempenho (latência <= 2000 ms). | Thomas Cardoso |
| [signup-controller.spec.ts](playwright/tests/signup-controller.spec.ts) e [SignUpE2ETest.java](AMICOServer/src/test/java/com/example/demo/e2e/SignUpE2ETest.java) | Testes E2E (`SignUpController`) em Playwright (Chromium/GitHub Actions com Page Object `UserJourneyPage`) e Java (Selenium + HtmlUnitDriver em porta aleatória): cadastro válido com persistência e login, senhas divergentes, e-mail inválido e `username` duplicado, com limpeza dos dados de teste. | Rayana Oliveira |
| [inscricao-curso-erros.spec.ts](playwright/tests/inscricao-curso-erros.spec.ts) | Testes E2E (Playwright) das recusas de inscrição: visitante sem login vê o aviso de login (CT-INSC-01); `student-1` tenta se inscrever em curso em que já está (CT-INSC-04) e em curso que já concluiu (CT-INSC-05) e vê a mensagem correspondente. | Giulia Cadorin |

## 5. Técnica funcional

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [tecnicas-teste-cobertura-mutacao-user-service.md](docs/tecnicas-teste-cobertura-mutacao-user-service.md) | Particionamento de equivalência, análise de valor limite e tabelas de decisão aplicados ao `UserService` nos níveis unitário, integração e E2E. | Thomas Cardoso |
| [tecnicas-teste-cobertura-mutacao-admin-controller.md](docs/tecnicas-teste-cobertura-mutacao-admin-controller.md) | Particionamento de equivalência, análise de valor limite e tabelas de decisão (controle de acesso e ações) aplicados ao `AdminController` nos níveis unitário, integração e E2E. | Beatriz Farias |
| [tecnicas-teste-cobertura-mutacao-signup-controller.md](docs/tecnicas-teste-cobertura-mutacao-signup-controller.md) | Particionamento de equivalência, análise de valor limite e tabelas de decisão aplicadas ao SignUpController nos níveis unitário, integração e E2E. | Rayana Oliveira |
| [tecnicas-teste-cobertura-mutacao-course-information-controller.md](docs/tecnicas-teste-cobertura-mutacao-course-information-controller.md) | Particionamento de equivalência, análise de valor limite e tabela de decisão da inscrição em curso (visitante, aluno sem o curso, já inscrito, já concluído) aplicados ao `CourseInformationController` nos níveis unitário, integração e E2E. | Giulia Cadorin |
| [Técnica funcional no MoodleController](docs/tecnicas-teste-cobertura-mutacao-moodle-controller.md#técnicas-e-uso-do-mockito) | Análise de valor-limite das notas e particionamento de equivalência por perfil e vínculo. Cenários de aceitação nos [testes de integração](docs/testes-integracao-moodle-controller.md) e [de sistema](docs/testes-sistema-moodle-controller.md), com [registro da integração](artifacts/moodle-testes-integracao-entrega2.txt) e [execução E2E na master](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368212). | Gabriella Lima |

## 6. Técnica estrutural (todas-arestas, mínimo 80% em ao menos uma classe de alta complexidade por integrante)

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [tecnicas-teste-cobertura-mutacao-user-service.md](docs/tecnicas-teste-cobertura-mutacao-user-service.md) | Análise estrutural (JaCoCo) do `UserService` (CC = 55; `updateUser` CC = 28): evolução de 85/92 (92,39%) para **92/92 arestas (100%)** e 111/111 linhas (100%); após as correções do SonarQube (`ecd6c6a`), mantido em **94/94 arestas (100%)** e **115/115 linhas (100%)** confirmados no SonarQube Cloud. | Thomas Cardoso |
| [tecnicas-teste-cobertura-mutacao-admin-controller.md](docs/tecnicas-teste-cobertura-mutacao-admin-controller.md) | Análise estrutural (JaCoCo) do `AdminController` (CC = 24; `modifyCourse` CC = 13): **35/36 arestas (97,22%)** e 52/52 linhas (100%). A única aresta descoberta está na linha 66, em um `if` de corpo vazio. | Beatriz Farias |
| [tecnicas-teste-cobertura-mutacao-signup-controller.md](docs/tecnicas-teste-cobertura-mutacao-signup-controller.md) | Análise estrutural (JaCoCo) do SignUpController (CC = 18): 100% de cobertura de desvios/arestas (0 desvios perdidos) e 35/35 linhas (100%). | Rayana Oliveira |
| [tecnicas-teste-cobertura-mutacao-course-information-controller.md](docs/tecnicas-teste-cobertura-mutacao-course-information-controller.md); prints: [cobertura JaCoCo da classe](docs/entrega2/course-information/jacoco-cobertura-classe.png) e [cobertura por linha](docs/entrega2/course-information/jacoco-cobertura-linhas.png) | Análise estrutural (JaCoCo) do `CourseInformationController` (`addCourseToUser` é o método mais complexo): de 0/22 na linha de base da A5 para **22/22 arestas (100%)** e 88/88 linhas (100%). | Giulia Cadorin |
| [Técnica estrutural no MoodleController](docs/tecnicas-teste-cobertura-mutacao-moodle-controller.md#técnicas-e-uso-do-mockito) | Complexidade ciclomática inicial de 85. Cobertura unitária atual de **137/154 branches (88,96%)**. [Relatório JaCoCo](sonarqube-analysis/moodle-controller-issues/after-fix/jacoco-moodle-unitario.xml). | Gabriella Lima |

## 7. Técnica baseada em defeitos (escore de mutação, mínimo 80% nas mesmas classes)

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [tecnicas-teste-cobertura-mutacao-user-service.md](docs/tecnicas-teste-cobertura-mutacao-user-service.md) | Teste de mutação com PIT (`pitest-maven:1.15.0`, grupo `DEFAULTS`) no `UserService`: evolução de 71/83 (86%) para **80/83 (96%)**, com análise dos 3 mutantes sobreviventes (1 equivalente + 2 `println`). | Thomas Cardoso |
| [tecnicas-teste-cobertura-mutacao-admin-controller.md](docs/tecnicas-teste-cobertura-mutacao-admin-controller.md) | Teste de mutação com PIT (`pitest-maven:1.15.0`, grupo `DEFAULTS`) no `AdminController`: **25/27 (93%)**, com os 2 sobreviventes equivalentes (linha 66, `if` de corpo vazio). | Beatriz Farias |
|  [tecnicas-teste-cobertura-mutacao-signup-controller.md](docs/tecnicas-teste-cobertura-mutacao-signup-controller.md) | Teste de mutação com PIT (1.7.4) no SignUpController: 22/22 mutantes mortos (100% de Mutation Coverage e 100% de Test Strength), sem mutantes sobreviventes. | Rayana Oliveira |
| [tecnicas-teste-cobertura-mutacao-course-information-controller.md](docs/tecnicas-teste-cobertura-mutacao-course-information-controller.md); prints: [resumo do PIT](docs/entrega2/course-information/pit-mutacao-resumo.png) e [mutantes por linha](docs/entrega2/course-information/pit-mutacao-classe.png) | Teste de mutação com PIT (`pitest-maven:1.15.0`, grupo `DEFAULTS`) no `CourseInformationController`: **28/29 (97%)**. O único sobrevivente (`getCompletedCourses().size() > 0` trocado por `>= 0`) é equivalente. | Giulia Cadorin |
| [Técnica baseada em defeitos no MoodleController](docs/tecnicas-teste-cobertura-mutacao-moodle-controller.md#técnicas-e-uso-do-mockito) | Os mutantes orientaram asserções sobre vínculos de entrega e cabeçalhos de download. Resultado unitário atual de **85/87 mutantes mortos (97,70%)**. [Relatório PIT](sonarqube-analysis/moodle-controller-issues/after-fix/pit-moodle-unitario.xml). | Gabriella Lima |

## 8. Relatório de inspeção de código (SonarQube): prints antes e depois das correções, ao menos uma classe por integrante

**MoodleController** (Gabriella Lima) · [MoodleController.java corrigido](AMICOServer/src/main/java/com/example/demo/controllers/MoodleController.java) · [Relatório de inspeção](docs/inspecao-moodle-controller.md) · Referência oficial com 14 ocorrências na `master`: [JSON](sonarqube-analysis/moodle-controller-issues/before-fix/issues-moodle-master.json), [S2095](sonarqube-analysis/moodle-controller-issues/before-fix/s2095-stream-download.png), [S6813](sonarqube-analysis/moodle-controller-issues/before-fix/s6813-injecao-por-campo.png) e [S3752](sonarqube-analysis/moodle-controller-issues/before-fix/s3752-metodo-http.png) · Regressão local após as correções: [JaCoCo](sonarqube-analysis/moodle-controller-issues/after-fix/jacoco-moodle-unitario.xml) e [PIT](sonarqube-analysis/moodle-controller-issues/after-fix/pit-moodle-unitario.xml) · [Análise oficial de código completo na master](sonarqube-analysis/moodle-controller-issues/after-fix/analise-sonar-master-ec72ac6.json) com Quality Gate OK e redução de 14 para 1 ocorrência · [Captura da lista de ocorrências abertas](sonarqube-analysis/moodle-controller-issues/after-fix/master-ec72ac6-overview.png) · [Captura de S3752 em moduleAction](sonarqube-analysis/moodle-controller-issues/after-fix/master-ec72ac6-moduleAction.png) · [Análise histórica da branch](sonarqube-analysis/moodle-controller-issues/after-fix/analise-sonar-6800240.json).

| Arquivo | Descrição | Responsável |
| --- | --- | --- |
| [Análise inicial: visão geral](sonarqube-analysis/initial-analysis/overview-analysis-master-branch.png) e [todas as issues](sonarqube-analysis/initial-analysis/all-issues-master-branch.png) | Análise da branch `master` antes das correções. | Beatriz Farias |
| Injeção por campo (`@Autowired`) no `StudyItemService`: [issues](sonarqube-analysis/field-injection-issues/before-fix/field-injection-issues.png), [antes 1](sonarqube-analysis/field-injection-issues/before-fix/field-injection-1-issue.png), [antes 2](sonarqube-analysis/field-injection-issues/before-fix/field-injection-2-issue.png), [antes 3](sonarqube-analysis/field-injection-issues/before-fix/field-injection-3-issue.png) e [depois](sonarqube-analysis/field-injection-issues/after-fix/constructor-injection-fix.png) | Os três `@Autowired` viraram campos `final` preenchidos por construtor. | Beatriz Farias |
| Injeção por caminho em `createStudyItem`: antes ([1](sonarqube-analysis/create-study-item-security-issue/before-fix/path-injection-vulnerability-1.png), [2](sonarqube-analysis/create-study-item-security-issue/before-fix/path-injection-vulnerability-2.png)) e depois ([1](sonarqube-analysis/create-study-item-security-issue/after-fix/safe-extension-fix.png), [2](sonarqube-analysis/create-study-item-security-issue/after-fix/safe-extension-fix-2.png)) | A extensão enviada pelo cliente passa por `safeExtension` (só letras e dígitos) e o caminho final é normalizado e conferido dentro da pasta de destino. | Beatriz Farias |
| Injeção por caminho em `modifyStudyItemFile`: antes ([1](sonarqube-analysis/modify-study-item-security-issue/before-fix/path-injection-vulnerability-1.png)) e depois ([1](sonarqube-analysis/modify-study-item-security-issue/after-fix/safe-extension-fix.png), [2](sonarqube-analysis/modify-study-item-security-issue/after-fix/safe-extension-fix-2.png)) | Mesmo ajuste do `createStudyItem`; a validação ocorre antes de alterar o `StudyItem`. | Beatriz Farias |
| SignUpController (antes e depois) | Refatoração para injeção por construtor (`UserRepository` e `UserService` `private final`) e restrição explícita a `@GetMapping("/signup")`; prints em [before-fix](sonarqube-analysis/signup-controller-issues/before-fix/) e [after-fix](sonarqube-analysis/signup-controller-issues/after-fix/). | Rayana Oliveira |
| CourseInformationController: 5 issues antes ([lista 1](sonarqube-analysis/course-information-controller-issues/before-fix/01-issues-lista-parte1.jpg), [lista 2](sonarqube-analysis/course-information-controller-issues/before-fix/02-issues-lista-parte2.jpg), [java:S2095](sonarqube-analysis/course-information-controller-issues/before-fix/03-s2095-inputstream-nao-fechado.jpg), [java:S6813](sonarqube-analysis/course-information-controller-issues/before-fix/04-s6813-injecao-por-campo.jpg)) e depois ([injeção por construtor](sonarqube-analysis/course-information-controller-issues/after-fix/01-s6813-injecao-por-construtor.png), [try-with-resources](sonarqube-analysis/course-information-controller-issues/after-fix/02-s2095-try-with-resources.png)) | **java:S2095** (Blocker, L192): o `InputStream` da imagem do curso nunca era fechado; agora é aberto em `try-with-resources` e copiado com `StreamUtils.copy`. **java:S6813** (4×, L37/40/43/46): os quatro `@Autowired` em campo viraram campos `private final` preenchidos pelo construtor. Também troquei `@RequestMapping` por `@GetMapping` nos 5 endpoints. | Giulia Cadorin |
| UserService: 4 issues antes ([lista 1](sonarqube-analysis/user-service-issues/before-fix/01-issues-lista-parte1.png), [lista 2](sonarqube-analysis/user-service-issues/before-fix/02-issues-lista-parte2.png), [javabugs:S2259](sonarqube-analysis/user-service-issues/before-fix/03-s2259-npe-passwordMatch.png), [java:S6813](sonarqube-analysis/user-service-issues/before-fix/04-s6813-injecao-por-campo.png)) e depois ([0 issues abertas](sonarqube-analysis/user-service-issues/after-fix/01-issues-abertas-zero.png), [4 issues corrigidas](sonarqube-analysis/user-service-issues/after-fix/02-issues-corrigidas-lista.png), [cobertura 100%](sonarqube-analysis/user-service-issues/after-fix/03-cobertura-100-userservice.png), [injeção por método](sonarqube-analysis/user-service-issues/after-fix/04-codigo-injecao-metodo.png), [passwordMatch corrigido](sonarqube-analysis/user-service-issues/after-fix/05-codigo-passwordMatch-s2259.png), [CI/E2E aprovados](sonarqube-analysis/user-service-issues/after-fix/06-github-actions-ci-e2e-aprovados.png)) | **javabugs:S2259** (Reliability Blocker, L155): `Objects.equals(s1, s2) && s1.length()...` lançava `NullPointerException` quando ambos os parâmetros eram `null`; corrigido para `s1 != null && s1.equals(s2) && s1.length() > 7 && s1.length() < 15` (com novo caso `passwordMatch(null, null)`). **java:S6813** (3×, L36/38/40): os três `@Autowired` em campo foram substituídos por injeção via método `@Autowired public void configureDependencies(...)`, eliminando as 3 ocorrências preservando a compatibilidade com `AdminController extends UserService`. Resultado no SonarQube Cloud (`ecd6c6a`): **0 issues abertas** e **100% de cobertura** (115/115 linhas, 94/94 desvios), com CI (165 testes) e E2E aprovados. | Thomas Cardoso |

Código corrigido: [StudyItemService.java](AMICOServer/src/main/java/com/example/demo/studyItem/StudyItemService.java).

## Detalhes dos testes E2E (Playwright)

**Por que Playwright:** a escolha foi pela familiaridade com a ferramenta. Já conhecendo sua API (locators, auto-wait, `expect` assíncrono, gravação de vídeo e trace), foi possível escrever e depurar os testes sem a curva de aprendizado de outra ferramenta, e o resultado é igualmente adequado para os testes de sistema pedidos na entrega.

- Pasta: [playwright/](playwright/) (testes em [playwright/tests](playwright/tests))
- Teste implementado: [inscricao-curso.spec.ts](playwright/tests/inscricao-curso.spec.ts) - o aluno `student-0` faz login, abre o curso "Cocina Moderna" e se inscreve, e o teste confirma o redirecionamento ao perfil e o curso em "Inscribed Courses". Antes de cada teste, o estado inicial é sempre o de visitante (se houver sessão ativa, é feito logout).

Para rodar localmente, com o backend no ar em `http://localhost:8000`:

```bash
cd playwright
npm install
npx playwright install chromium
npm test
```

### Workflow de CI dos testes E2E

[.github/workflows/e2e.yml](.github/workflows/e2e.yml) roda a cada push, pull request ou disparo manual:

1. instala o JDK 8 e sobe o backend (`mvnw spring-boot:run`);
2. instala o Node, o Playwright e o Chromium;
3. espera o backend responder em `http://localhost:8000`;
4. executa `npx playwright test`;
5. publica o artefato **`e2e-videos`** com os vídeos de todas as execuções (o `playwright.config.ts` usa `video: 'on'`), disponível para download na página da execução no GitHub Actions; em caso de falha, publica também o `backend-log`.

---

# COS482 - Testes de Software (Entrega 1)

Fork do projeto [AMICOurses](https://github.com/analpa1997/AMICOurses) usado pela disciplina COS482 (2026.2) para a aplicação dos conceitos de qualidade e teste de software. O conteúdo original do projeto está preservado abaixo da seção [Projeto original](#projeto-original).

Link relatório: https://docs.google.com/document/d/1VR0C1pJFIR12_h113qfcqETU2Q5_rqEBhK20jkbrTDM/edit?usp=sharing

## Grupo

| Integrante      | GitHub                                              | Responsabilidade (Entrega 1)                                                                      |
| --------------- | --------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| Gabriella Lima  | [gabilima2004](https://github.com/gabilima2004)     | Testes unitários do `MoodleController`; caso de teste manual da submissão e correção de práticas  |
| Beatriz Farias  | [beatriz-farias](https://github.com/beatriz-farias) | Testes unitários do `AdminController`; caso de teste manual de modificar curso                    |
| Rayana Oliveira | [olvrayana](https://github.com/olvrayana)           | Testes unitários do `SignUpController`; caso de teste manual de cadastro de novo utilizador       |
| Thomas Cardoso  | [thomascard](https://github.com/thomascard)         | Testes unitários do `UserService`; caso de teste manual de cadastro, perfil e exclusão de usuário |
| Giulia Cadorin  | [giuliacadorin](https://github.com/giuliacadorin)   | Testes unitários do `CourseInformationController`; caso de teste manual de inscrição em curso     |

## Artefatos da Entrega 1

### Plano de Teste

- [Plano de Teste (IEEE 829)](docs/plano-de-testes-cos482-webapp2.md) - escopo, abordagem, critérios, cronograma e responsabilidades

### Testes unitários (JUnit 5 + Mockito)

| Classe sob teste              | Arquivo de teste                                                                                                                                | Responsável     |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- | --------------- |
| `MoodleController`            | [MoodleControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/MoodleControllerTest.java) (29 testes)                       | Gabriella Lima  |
| `AdminController`             | [AdminControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/AdminControllerTest.java) (21 testes)                         | Beatriz Farias  |
| `SignUpController`            | [SignUpControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/SignUpControllerTest.java) (14 testes)                       | Rayana Oliveira |
| `UserService`                 | [UserServiceTest.java](AMICOServer/src/test/java/com/example/demo/controllers/UserServiceTest.java) (25 testes)                                 | Thomas Cardoso  |
| `CourseInformationController` | [CourseInformationControllerTest.java](AMICOServer/src/test/java/com/example/demo/controllers/CourseInformationControllerTest.java) (18 testes) | Giulia Cadorin  |

Total: 107 testes unitários documentados.

### Casos de teste manuais

| Funcionalidade                                    | Documento                                                                                   | Responsável     |
| ------------------------------------------------- | ------------------------------------------------------------------------------------------- | --------------- |
| Submissão e correção de práticas (12 casos)       | [casos-de-teste-manuais-praticas-moodle.md](docs/casos-de-teste-manuais-praticas-moodle.md) | Gabriella Lima  |
| Modificar curso                                   | [casos-de-teste-manuais-modify-course.md](docs/casos-de-teste-manuais-modify-course.md)     | Beatriz Farias  |
| Inscrição em curso                                | [casos-de-teste-manuais-inscricao-curso.md](docs/casos-de-teste-manuais-inscricao-curso.md) | Giulia Cadorin  |
| Cadastro, perfil e exclusão de usuário (12 casos) | [casos-de-teste-manuais-user-service.md](docs/casos-de-teste-manuais-user-service.md)       | Thomas Cardoso  |
| Cadastro de novo utilizador                       | [casos-de-teste-manuais-singup.md](docs/casos-de-teste-manuais-signup.md)                   | Rayana Oliveira |

### TestLink

- [Inscrição em curso (export XML)](docs/testlink-inscricao-curso.xml) - Giulia Cadorin
- [Modificar curso (export XML)](docs/testlink-modify-course.xml) - Beatriz Farias
- [Práticas do Moodle (export XML)](docs/testlink-praticas-moodle.xml) - Gabriella Lima
- [Cadastro de usuário (export XML, CT-USR-01)](docs/testlink-user-service.xml) - Thomas Cardoso

### Evidências

- [Saídas dos comandos curl (reproduções)](docs/evidencias/moodle/evidencias-curl.md)
- [Prints dos casos manuais de práticas](docs/evidencias/moodle/) (CT-01 a CT-07)
- [GIFs dos casos manuais de modificar curso](manual-test-results/modify-course/) (CT-MOD-01 a CT-MOD-10)
- [GIFs dos casos manuais de cadastro de novo utilizador](manual-test-results/signup/)(CT-SING-01 a CT-SING-13)

### Issues (bug tracker)

Os defeitos encontrados nos testes estão reportados nas issues do repositório:

- [Lista de issues](https://github.com/olvrayana/COS482-webapp-2/issues)
- [#13](https://github.com/olvrayana/COS482-webapp-2/issues/13) - Nota de prática aceita qualquer valor via endpoint (sem validação de faixa no servidor)
- [#14](https://github.com/olvrayana/COS482-webapp-2/issues/14) - Prática pode ser marcada como entregue com arquivo vazio (modifyPractice)
- [#16](https://github.com/olvrayana/COS482-webapp-2/issues/16) - count() usado como ID ao criar submissão Not Presented (allCourses)
- [#10](https://github.com/olvrayana/COS482-webapp-2/issues/10) - A página pública `/course/{internalName}` retorna erro 500 para curso inexistente em `CourseInformationController`.
- Os NPEs de curso e disciplina inexistentes em `MoodleController.allCourses` (rota `/moodle/{curso}/{disciplina}`), a fragilidade do upload anônimo e o download bloqueado com 200 vazio estão documentados no [relatório de execução dos casos manuais](docs/casos-de-teste-manuais-praticas-moodle.md) e nos comentários dos testes.

### Como executar os testes

```bash
cd AMICOServer
mvn test
```

Requisito: JDK 8 (o projeto é Java 1.8; versões mais novas quebram o Mockito antigo).

---

# Projeto original

# AMICOurses

## VIDEO

[![Video](https://img.youtube.com/vi/n3VcUXmk8y8/0.jpg)](https://www.youtube.com/watch?v=n3VcUXmk8y8&feature=youtu.be)

## Phase I

### Aim

In this repository we will place our web application, which is aimed to provide a study environment to teachers and students. Teachers will be able to control students' progress.

---

### Entities

- User
  - Student
  - Teacher
- Subject
- Message
- Course
- Study item

---

### Graphic Information

The application will be able to show some information in graphics, like:

- Students' califications (with filters individual student or a group of students).
- Time series charts to compare students' progress with the average progress of the full group

---

### Advanced funcionality

- Restrictions in order to enter in a course
- Recommend a course based on previous courses done by the student

---

### Advanced Technology

- Generate PDF with useful information (students' califications, final certificates)...

---

### Collaborators

AMICO Group:

- **A**ntonio Alcojor Patilla
  - Github: https://github.com/analpa1997
  - Mail: a.alcojor@alumnos.urjc.es
- **M**iguel Esteban Illescas
  - Github: https://github.com/mesteban96
  - Mail: m.estebani@alumnos.urjc.es
- **I**ván Motos Montalbán
  - Github: https://github.com/ivanchi88
  - Mail: i.motos@alumnos.urjc.es
- **C**arlos Gil Herranz
  - Github: https://github.com/Carlosghms
  - Mail: c.gilh@alumnos.urjc.es
- **O**leh Hrinchenko
  - Github: https://github.com/oleh97
  - Mail: o.hrinchenko@alumnos.urjc.es

---

### Other tools

**Trello board**: https://trello.com/b/8yzPSK13/amicourse

---

## Phase II

### Aim

In this phase, we started to define web's appearance, using HTML, CSS and Bootstrap 4 templates.

First of all, we defined an activity diagram to explain the main navigation into the page since the moment you enter into our application until you sign out and close your session.

Finally, with that diagram, we created the main pages of the application. Some of then were adaptations of Bootstrap 4 templates found in Internet, and some other are Bootstrap 4 pages created by us.

---

### Activity Diagram

![Activity Diagram](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Activity%20Diagran%20Phase%202.png?raw=true)

The user starts his road into the application in the main page, he/she can show and search courses to get information of them, or he can log in/sign up. When he/she enter into the course information, the user can suscribe into the course, but first he must have been logged into the system. When the user is into the course, he/she can see all the subjects the course have, and enter into anyone to show the resources, exams, califications... He/she also can enter into the mail and the forum of the subject, and in all pages the user can go into his profile, and can sigh out the system.

---

### HTML Main Screenshots

#### Main Page

![Main Page](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Main%20Page.png)

As you can see in that image, into the main page you can search what course do you want to do, filtering by newest courses, best rated courses or another criterial you want. You can see also some entities who collaborate with us making the courses

#### Sign Up and Log In

![Sign Up](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Sign%20Up.png)
![Log In](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Log%20In.png)

When you need to enter into the system, that are the pages you will see.

#### Course Introduction

![Course Introduction](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Course%20Information.png)

When u enter into the information of any course we offer into the page, you will see a short introduction of it, all the skills that the course give to their students, all the subjects the students will study during the course, and a contact tool to ask or suggest anything to the teachers.

#### Student and teacher course profile

![Main profile page](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Teacher%20profile.png)

Student and teacher profile page are similar, a little space where the user shares some personal information about him

#### Course List

![Course List](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Course%20List.png)

In this page, into user's profile, the user can see all the courses he/she is doing or he/she did since he/she registered into our application, and the user can enter into them to revise something, continue learning about it or download again the document that certificate he/she passed the course

#### Course Subject List

![Course Subject List](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Course%20Subject%20List.png)

When the user is into a course, he/she can see all the subjects that belongs to the course, and he/she can enter into them to revise them or continue studying.

#### Main subject overview

##### Teacher

![Teacher subject overview](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Teacher%20subject%20overview.png)

##### Student

![Student subject overview](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Course%20Subject%20List.png)

These are the main environment of learning in our application. Students can see all his teachers and go into their profiles or contact them, or they can open their inbox to see all the mails they received, or they can enter into the subject's forums to ask questions to their classmates or their teachers. And, obviously, they are able to navigate between the tabs and see all the resources they have for learning, like videos, images, pdf, powerpoint presentations, excel sheets, external URLs, tests and califications...

On the other hand, teachers have same funcionalities than students into their subject main page, but they are able to see all the students registered into the course, or they can add, edit and delete resources and exams.

#### Forum

![Forum main page](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Forum.png)
![Forum into topic](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Forum%20topic.png)
![Forum create topic](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Forum%20post.png)

And last, but not least, the user can enter into the forum, where he can interact when all their classmates/other teachers and their teachers/students. He/she can read the latest news related to the subject, and post all his questions and suggestions in order to make easier his learning.

---

## Phase III

### Updated screenshots

#### Error pages

![404](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Error%20404%20page.png)

![500](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Error%20500%20page.png)

#### Admin page

![Admin page 1](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Admin%20page1.png)

![Admin page 2](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Admin%20page2.png)

#### Moodle page

![Moodle page](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Moodle%20page.png)

### Navigation Diagram

The navigation diagram haven't changed since the last phase

### Entity Diagram

![Entity Diagram List](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Entity%20Diagram%20Phase%203.png)

### Component Diagram

![Component Diagram List](https://github.com/analpa1997/AMICOurses/blob/master/Readme%20ScreenShots/Components%20Diagram%20Phase%203.png)

### IDE Configuration

We created a Maven project and we imported in pom.xml all the dependencies we needed to manage the application. For the database connection, we used JPA Repository interfaces, based on CRUD method, to manage the queries and the modifications into the BD

## Phase IV

<a href="https://www.getpostman.com/run-collection/:collection_id" target="_blank"><img src="https://run.pstmn.io/button.svg" alt="Run in Postman"></a>
<a href="https://github.com/analpa1997/AMICOurses/blob/master/API.md" target="_blank">Documentation API Rest</a>

### Updated Component Diagram

![Component Diagram List](https://i.imgur.com/Tlzoau6.png)

## Docker

To deploy the application in docker it is necessary:

Create the image of the web application - from the docker directory execute create_image.bat

Optionally the image can be uploaded to docker hub. To upload the image to docker hub - from the docker directory run plublish_image.bat

Once the image is generated, from the docker directory, using docker-compose up, the containers are displayed. the application is available when "Tomcat started on port" appears

to stop docker-compose using docker-compose stop from the docker directory.

## Phase V

### Docker

Docker Community Edition (CE) for windows required
Docker containers require the windows local drives to be shared

The create_image.ps1 (powershell script):

1.  builds the angular client files and publish them to the HTTP erver
2.  generates the jar files
3.  generates the docker image

The publish_image.bat uploads the docker image to the docker hub
The docker-compose.yml file creates the MySQL and the application containers

The create_image.bat file execute the create_image.ps1 script in a windows CMD screen

To start the application:

1. open a CDM windows
2. go to docker directory and execute:
   2.1. .\create_image.bat
   2.2. docker-compose up

To stop the application execute in docker directory docker-compose stop

### Component Diagram

![Component Diagram Phase V](https://raw.githubusercontent.com/analpa1997/AMICOurses/master/Readme%20ScreenShots/Component%20Diagram%20Phase%205.png)
