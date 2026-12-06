# Projeto de Casos de Teste (Técnicas Funcional, Estrutural e Baseada em Defeitos) — `CourseInformationController`

Este documento reúne as três técnicas de projeto de casos de teste — **Funcional (Caixa-Preta)**, **Estrutural (Caixa-Branca — Todas-Arestas)** e **Baseada em Defeitos (Teste de Mutação com PIT)** — aplicadas à classe **`com.example.demo.controllers.CourseInformationController`** (responsável: **Giulia Cadorin**), nos níveis **unitário**, **integração** e **sistema (E2E)**.

---

## 1. Classe Alvo e Escopo

- **Classe:** `com.example.demo.controllers.CourseInformationController`
- **Endpoints:** `course` (`GET /course/{internalName}`), `subjects` (`GET /course/{internalName}/subjects`), `skills` (`GET /course/{internalName}/skills`), `addCourseToUser` (`GET /course/{internalName}/add`) e `getCourseImage` (`GET /courses/img/{courseID}`)
- **Complexidade ciclomática da classe (`Cxty`, JaCoCo):** **17**
- **Método de maior complexidade:** `addCourseToUser` (inscrição do usuário logado no curso), com 3 `if/else` de listas vazias, 2 laços de busca e 3 saídas possíveis (aviso de login, aviso de curso já inscrito/concluído e redirecionamento ao perfil)
- **Correções feitas no código durante a entrega:**
  - formato das datas da página do curso de `dd-mm-yyyy` (minutos no lugar do mês) para `dd-MM-yyyy` ([issue #9](https://github.com/olvrayana/COS482-webapp-2/issues/9));
  - SonarQube: injeção por construtor (`java:S6813`), `@GetMapping` nos 5 endpoints e `try-with-resources` no `InputStream` da imagem (`java:S2095`).
- **Resumo das métricas:**
  - **JaCoCo:** **22/22 arestas (100%)** e **88/88 linhas (100%)** — na linha de base da A5 eram 0/22 arestas
  - **PIT 1.15.0 (`DEFAULTS`):** **28/29 mutantes mortos (97%)**; o único sobrevivente é equivalente
  - **Testes:** **27** unitários (`CourseInformationControllerTest`), **11** de integração (`CourseInformationControllerIntegrationTest`) e **3** E2E (`inscricao-curso-erros.spec.ts`)

---

## 2. Técnica Funcional (Caixa-Preta)

Casos derivados da especificação da inscrição em curso (README original do AMICOurses e casos manuais CT-INSC-01 a CT-INSC-09 da Entrega 1), sem depender da estrutura interna.

### 2.1 Particionamento de Equivalência e Análise de Valor Limite (AVL)

| Entrada / Condição | Partições Válidas | Partições Inválidas | Valores Limite | Testes que Cobrem |
| --- | --- | --- | --- | --- |
| Usuário da sessão | Aluno logado | Visitante sem login | — | `visitanteSemLogin_*`, `alunoLogado_*`, E2E "Visitante sem login" |
| Situação do aluno no curso | Sem relação com o curso | Já inscrito; já concluiu | Curso na 1ª e na 2ª posição da lista | `usuarioSemHistorico_*`, `usuarioJaInscrito*`, `usuarioQueJaConcluiuOCurso_*`, `usuarioJaInscrito_cursoNaSegundaPosicaoDaLista_tambemEhEncontrado` |
| Lista de cursos inscritos do aluno | Vazia; com outros cursos | — | Tamanho 0 e 1; lista vazia imutável | `usuarioSemHistorico_*`, `usuarioComOutrasInscricoes_*`, `listasVaziasImutaveis_*` |
| Lista de cursos concluídos do aluno | Vazia; com outro curso | Contém este curso | Tamanho 0 e 1 | `usuarioQueConcluiuOutroCurso_aindaPodeSeInscreverNesteCurso`, `usuarioQueJaConcluiuOCurso_*` |
| `courseID` da imagem | Curso existente | Curso inexistente | — | `imagemDeCursoExistente_eEnviadaComoJpeg`, `imagemDeCursoInexistente_responde404` |
| `internalName` do curso | Curso existente | Curso inexistente | — | `paginaDoCurso_*`, `cursoInexistente_comportamentoAtual_lancaNullPointerException` |
| Datas do curso | Dia e mês com dois dígitos | — | 31/01/2019 e 30/07/2019 (último dia do mês) | `paginaDoCurso_mostraAsDatasNoFormatoDiaMesAno`, `paginaDoCurso_mostraDadosEDatasNoFormatoDiaMesAno` |

### 2.2 Tabela de Decisão — `addCourseToUser`

| Regra | Logado? | Já concluiu? | Já inscrito? | Resultado Esperado | Nível de Teste |
| --- | :---: | :---: | :---: | --- | --- |
| R1 | Não | — | — | Volta para `/course/{internalName}` com o aviso de login; nada é gravado | Unitário + Integração + E2E |
| R2 | Sim | Sim | — | Volta para a página do curso com "You have already completed this course."; nada é gravado | Unitário + Integração + E2E |
| R3 | Sim | Não | Sim | Volta para a página do curso com "You are already registered in this course."; nada é gravado | Unitário + Integração + E2E |
| R4 | Sim | Não | Não | Inscreve o aluno (curso na lista do aluno, aluno na lista do curso, contador +1) e redireciona para `/profile/{internalName}` | Unitário + Integração |

A regra R2 tem prioridade sobre a R3: quem concluiu e continua inscrito vê a mensagem de concluído (verificado no E2E "Aluno tenta se inscrever em curso que já concluiu"). O aviso de erro aparece só uma vez e some na visita seguinte (`mensagemDeErroSoApareceUmaVez_depoisOErroEhLimpo` e `avisoDeErroSomeNaVisitaSeguinte`).

---

## 3. Técnica Estrutural (Caixa-Branca — Critério Todas-Arestas)

Medição com **JaCoCo 0.8.11** (`BRANCH` = cobertura de desvios, usada como aproximação de todas-arestas), executando os testes unitários e de integração.

### 3.1 Resultado (`com.example.demo.controllers.CourseInformationController`)

| Medida | Linha de base (A5) | Entrega 2 |
| --- | :---: | :---: |
| Complexidade (`Cxty`) | 17 | 17 |
| Arestas (desvios) | 0/22 (0%) | **22/22 (100%)** |
| Linhas | — | **88/88 (100%)** |

> **Meta (>= 80% todas-arestas):** superada com **100% (22/22 arestas)**.

Prints: [cobertura JaCoCo da classe](entrega2/course-information/jacoco-cobertura-classe.png) e [cobertura por linha](entrega2/course-information/jacoco-cobertura-linhas.png).

### 3.2 Arestas que exigiram casos específicos

| Aresta | Caso de teste que a cobre |
| --- | --- |
| Lista de inscritos do curso vazia × não vazia | `usuarioSemHistorico_*` × `usuarioComOutrasInscricoes_*` |
| Laço de busca que avança até a 2ª posição | `usuarioJaInscrito_cursoNaSegundaPosicaoDaLista_tambemEhEncontrado` |
| Lista de concluídos com outro curso (laço percorre e não acha) | `usuarioQueConcluiuOutroCurso_aindaPodeSeInscreverNesteCurso` |
| `course != null` falso em `getCourseImage` | `imagemDeCursoInexistente_responde404` |

---

## 4. Técnica Baseada em Defeitos (Teste de Mutação — PIT)

### 4.1 Configuração

- **Ferramenta:** `org.pitest:pitest-maven:1.15.0` com `org.pitest:pitest-junit5-plugin:1.2.1`
- **Mutadores:** grupo padrão **`DEFAULTS`**
- **Classe alvo:** `com.example.demo.controllers.CourseInformationController`
- **Suítes avaliadas:** `CourseInformationControllerTest` e `CourseInformationControllerIntegrationTest`

### 4.2 Resultado

| Métrica | Valor |
| --- | :---: |
| Mutantes gerados | 29 |
| Mortos | 28 |
| Sobreviventes | 1 |
| Sem cobertura | 0 |
| **Escore de mutação** | **97%** |

Prints: [resumo do PIT](entrega2/course-information/pit-mutacao-resumo.png) e [mutantes por linha](entrega2/course-information/pit-mutacao-classe.png).

Durante a análise, dois mutantes sobreviviam porque os testes só usavam listas mutáveis (`ArrayList`). Eles foram mortos pelo teste `listasVaziasImutaveis_inscreveSemAlterarAsListasOriginais`, que entrega listas vazias imutáveis (`Collections.emptyList()`) e confere que o controller cria listas novas em vez de alterá-las.

### 4.3 Mutante sobrevivente (mantido no cálculo)

| Linha | Mutação | Classificação |
| :---: | --- | --- |
| 137 | `user.getCompletedCourses().size() > 0` trocado por `>= 0` (limite da condição) | **Equivalente.** A lista de concluídos só é lida (nunca alterada) e `User.getCompletedCourses()` sempre devolve uma lista nova, então usar a lista do usuário ou um `ArrayList` vazio dá o mesmo resultado. |

Descontando o equivalente, o escore efetivo é 28/28 (100%).

---

## 5. Teste de Sistema (E2E — Playwright)

| Arquivo | Fluxo | Responsável |
| --- | --- | --- |
| [inscricao-curso-erros.spec.ts](../playwright/tests/inscricao-curso-erros.spec.ts) | Recusas de inscrição em curso pela interface | Giulia Cadorin |

| Teste | Caso manual (Entrega 1) | Resultado esperado verificado |
| --- | --- | --- |
| Visitante sem login tenta se inscrever | CT-INSC-01 | Continua em `/course/introduction-to-ai2` e vê o alerta de login |
| Aluno (`student-1`) tenta se inscrever em curso em que já está | CT-INSC-04 | Alerta "You are already registered in this course." |
| Aluno (`student-1`) tenta se inscrever em curso que já concluiu | CT-INSC-05 | Alerta "You have already completed this course." e não o de já inscrito |

O backend precisa estar no ar em `http://localhost:8000`. O workflow [e2e.yml](../.github/workflows/e2e.yml) roda os testes a cada push.

---

## 6. Comandos de Execução

A partir da raiz do repositório:

```bash
# 1. Testes unitários + integração e relatório JaCoCo (target/site/jacoco/index.html)
cd AMICOServer
mvn clean verify

# 2. Mutação com PIT só no CourseInformationController (target/pit-reports/index.html)
mvn org.pitest:pitest-maven:mutationCoverage \
  -DtargetClasses=com.example.demo.controllers.CourseInformationController \
  -DtargetTests='com.example.demo.controllers.CourseInformationController*Test'

# 3. E2E (com o backend rodando em localhost:8000)
cd ../playwright
npm install
npx playwright test tests/inscricao-curso-erros.spec.ts
```
