# Projeto de Casos de Teste (Técnicas Funcional, Estrutural e Baseada em Defeitos) — `AdminController`

Este documento consolida a aplicação das três técnicas de projeto de casos de teste — **Funcional (Caixa-Preta)**, **Estrutural (Caixa-Branca — Todas-Arestas)** e **Baseada em Defeitos (Teste de Mutação com PIT)** — aplicadas à classe de alta complexidade **`com.example.demo.controllers.AdminController`** (responsável: **Beatriz Farias**), nos níveis **unitário** e **integração**. O teste de sistema (E2E) relacionado ao AdminController é descrito na seção 5.

---

## 1. Seleção da Classe de Alta Complexidade

Conforme o [Plano de Testes](plano-de-testes-cos482-webapp2.md) e a medição do JaCoCo/PMD:

| Integrante | Classe Alvo | Método de Maior Complexidade | CC (JaCoCo) |
| --- | --- | --- | --- |
| **Beatriz Farias** | **`AdminController`** | **`modifyCourse` (curso, CC = 13)** | **24 (classe)** |

Complexidade ciclomática por método (JaCoCo):

| Método | Linha | CC |
| --- | :---: | :---: |
| `<init>` | 28 | 1 |
| `createCourse` | 46 | 1 |
| `createTeacher` | 56 | 3 |
| `modifyCourse(userInternalName)` — endpoint de exclusão de usuário (corpo vazio) | 65 | 3 |
| `modifyCourse(courseInternalName, ...)` | 78 | 13 |
| `viewProfile` | 127 | 3 |

---

## 2. Técnica Funcional (Caixa-Preta)

Casos derivados das regras de negócio da área administrativa (criação de curso e de professor, edição/exclusão de curso e listagem), sem depender da estrutura interna.

### 2.1 Particionamento de Equivalência e Análise de Valor Limite (AVL)

| Funcionalidade / Campo | Partição Válida | Valores Limite Válidos | Partições Inválidas / Valores Limite Inválidos | Testes que Cobrem |
| --- | --- | --- | --- | --- |
| Perfil do usuário logado | Administrador (`ROLE_ADMIN`) | — | Aluno, visitante (`null`) | `AdminControllerTest`, `AdminControllerIntegrationTest` |
| `createTeacher.newUsername` | `5 <= len <= 15` e `^[a-zA-Z0-9_-]*$` | `len = 5`, `len = 15` | `len = 4`, `len = 16`, espaço, `@`, `.`, caractere acentuado | `createTeacher_usernameLengthBoundaries`, `createTeacher_rejectsInvalidUsernames`, `createTeacher_rejectsUsernamesWithSpecialCharacters` |
| `createTeacher.newPassword` | `8 <= len <= 14` | `len = 8`, `len = 14` | `len = 7`, `len = 15` | `createTeacher_acceptsPasswordsFrom8To14Chars`, `createTeacher_rejectsShortOrLongPasswords` |
| `createTeacher.newUserMail` | e-mail RFC 822 válido | `carlos@mail.com` | `email-sem-arroba` | `createTeacher_rejectsInvalidEmail` |
| Unicidade (username / e-mail) | ambos livres | — | username já usado; e-mail já usado | `createTeacher_rejectsUsernameOrEmailAlreadyInUse` |
| `modifyCourse` — campos | todos preenchidos | — | todos vazios; apenas um preenchido (nome, tipo, idioma ou descrição) | `saveUpdatesTheFilledFields`, `saveKeepsValuesWhenFieldsComeEmpty`, `saveChangesOnlyTheNameWhenOthersAreEmpty` |
| `modifyCourse` — botão | `btnSave` ou `btnDelete` | — | nenhum botão; ambos os botões (salvar prevalece) | `noButtonMeansNoChange`, `saveWinsWhenBothButtonsArrive` |
| `modifyCourse` — curso | curso existente | — | curso inexistente | `modifyCourse_unknownCourseIsIgnored` |

### 2.2 Tabela de Decisão — Controle de Acesso e Ações (Unitário / Integração)

| Cenário | Regra / Condição | Resultado Esperado | Nível de Teste |
| --- | --- | --- | --- |
| Admin cria professor | Dados válidos e únicos | Persiste `User` com `isStudent = false` e senha criptografada; redireciona para `/admin/` | Unitário + Integração |
| Professor criado consegue logar | Senha gravada pelo fluxo real | `GET /api/logIn` autentica com `HTTP 200` | Integração |
| Aluno / visitante cria professor | `user == null` ou `!isAdmin()` | Nada é gravado; redireciona | Unitário + Integração |
| Admin edita curso | `btnSave` e campos preenchidos | Campos não vazios atualizados e `save`; nome muda também o `internalName` | Unitário + Integração |
| Aluno / visitante edita ou exclui curso | `user == null` ou `!isAdmin()` | Curso inalterado, sem `save` nem `delete` | Unitário + Integração |
| Admin exclui curso | `btnDelete` | Desfaz vínculos com disciplinas, inscritos e habilidades; `delete` do curso; outras matrículas do aluno preservadas | Unitário |
| Admin vê painel | `viewProfile` | Modelo com `allCourses` e `teachers`; listas vazias se não houver dados | Unitário |
| Aluno / visitante vê painel | `!isAdmin()` | Página sem dados no modelo, sem `findAll` | Unitário |
| Criação de curso | `createCourse` | Delegada ao `CourseService`; exceção do serviço não é engolida | Unitário |

---

## 3. Técnica Estrutural (Caixa-Branca — Critério Todas-Arestas)

A medição estrutural foi executada com **JaCoCo 0.8.11** (`BRANCH` = cobertura de desvios, usada como aproximação de todas-arestas).

### 3.1 Resultado (`com.example.demo.controllers.AdminController`)

| Método | CC | Arestas | Linhas |
| --- | :---: | :---: | :---: |
| `<init>` | 1 | — | 1/1 (100%) |
| `createCourse` | 1 | — | 2/2 (100%) |
| `createTeacher` | 3 | 4/4 (100%) | 4/4 (100%) |
| `modifyCourse(userInternalName)` | 3 | 3/4 (75,0%) | 3/3 (100%) |
| `modifyCourse(courseInternalName, ...)` | 13 | 24/24 (100%) | 35/35 (100%) |
| `viewProfile` | 3 | 4/4 (100%) | 7/7 (100%) |
| **Total `AdminController`** | **24** | **35/36 (97,22%)** | **52/52 (100,00%)** |

> **Meta (>= 80% todas-arestas):** superada com **97,22% (35/36 arestas)**, **100% das linhas** e **100% das instruções (233/233)**.

### 3.2 Aresta Descoberta

A única aresta não coberta está na **linha 66** (`if (user != null && user.isAdmin()) { }` do endpoint `/admin/delete/{userInternalName}`). O corpo do `if` é vazio, então os dois desvios levam ao mesmo comportamento observável e nenhum teste distingue o caminho. A aresta passa a ser coberta quando o endpoint for implementado; nesse momento o teste `deleteUserEndpointDoesNothingYet` deve ser trocado por testes do comportamento real.

---

## 4. Técnica Baseada em Defeitos (Teste de Mutação — PIT)

### 4.1 Configuração Utilizada

- **Ferramenta:** `org.pitest:pitest-maven:1.15.0` com `org.pitest:pitest-junit5-plugin:1.2.1`
- **Conjunto de mutadores:** grupo padrão **`DEFAULTS`** do PIT.
- **Classe alvo:** `com.example.demo.controllers.AdminController`
- **Suítes avaliadas:** `AdminControllerTest` (unitário) e `AdminControllerIntegrationTest` (integração)

### 4.2 Resultados Antes vs. Depois

| Métrica | Antes | Depois |
| --- | :---: | :---: |
| Arestas (JaCoCo) | 35/36 (97,22%) | 35/36 (97,22%) |
| Linhas (JaCoCo) | 52/52 (100%) | 52/52 (100%) |
| Mutantes gerados | 27 | 27 |
| Mutantes mortos | 25 | 25 |
| Mutantes sobreviventes | 2 | 2 |
| Mutantes sem cobertura | 0 | 0 |
| **Escore de mutação** | **92,59% (93%)** | **92,59% (93%)** |

A suíte já superava as metas no baseline, então a ampliação **não alterou os números**. Os 6 testes acrescentados (limites de username, caracteres especiais, edição parcial, exclusão preservando outras matrículas, painel com listas vazias e propagação de exceção do serviço) reforçam o projeto funcional e a robustez contra regressões. Foram mantidos apenas os que cobrem casos ainda não exercitados; variações redundantes foram descartadas.

### 4.3 Detalhamento por Mutador

| Mutador (`DEFAULTS`) | Gerados | Mortos | Sobreviventes |
| --- | :---: | :---: | :---: |
| `NegateConditionalsMutator` | 15 | 13 (87%) | 2 |
| `VoidMethodCallMutator` | 7 | 7 (100%) | 0 |
| `NullReturnValsMutator` | 4 | 4 (100%) | 0 |
| `EmptyObjectReturnValsMutator` | 1 | 1 (100%) | 0 |
| **Total** | **27** | **25 (93%)** | **2** |

### 4.4 Análise dos 2 Mutantes Sobreviventes (Mantidos no Cálculo do Escore)

Ambos permanecem no denominador (`25 / 27 = 92,59%`), sem exclusão artificial:

| Linha | Método | Mutador | Descrição | Classificação e Explicação |
| :---: | --- | --- | --- | --- |
| **66** | `modifyCourse(userInternalName)` | `NegateConditionalsMutator` | `negated conditional` em `user != null` | **Mutante equivalente.** O corpo do `if` é vazio; inverter a condição não muda estado nem retorno. |
| **66** | `modifyCourse(userInternalName)` | `NegateConditionalsMutator` | `negated conditional` em `user.isAdmin()` | **Mutante equivalente**, pelo mesmo motivo. |

Descontando os equivalentes, o escore efetivo seria 25/25 (100%).

---

## 5. Teste de Sistema (E2E — Playwright)

| Arquivo | Fluxo | Passa pelo `AdminController`? | Responsável |
| --- | --- | :---: | --- |
| [admin-edita-curso.spec.ts](../playwright/tests/admin-edita-curso.spec.ts) | Admin edita nome e descrição de um curso pelo painel `/admin`; aluno não vê os cursos do painel | **Sim** (`viewProfile` e `modifyCourse`) | Beatriz Farias |

**Ferramenta:** Playwright (Chromium), com o backend real em `http://localhost:8000`. Os dois testes usam apenas a interface, sem conhecer a estrutura interna (técnica funcional, caixa-preta).

### 5.1 `admin-edita-curso.spec.ts`

| Teste | Etapa | Resultado esperado verificado |
| --- | --- | --- |
| Admin edita curso | Pré-condição: visitante; login com `admin` / `pass` | Página inicial com o título "The best way to learn" |
| | Abre `/admin` e localiza a linha do curso "Cocina Moderna" | Campos de nome e descrição visíveis; descrição original guardada |
| | Troca o nome para "Cocina Moderna Editado" e a descrição, e clica em "Save" | Redireciona para `/admin/` |
| | Recarrega `/admin` | Linha com o novo nome e a nova descrição (veio do banco); o nome antigo não existe mais |
| | `finally`: devolve nome e descrição originais | Curso "Cocina Moderna" visível de novo (o `internalName` é recalculado a partir do nome) |
| Aluno sem acesso | Login com `student-0`; abre `/admin` | Nenhum campo `newName` na página (modelo sem dados) |

**Relação com as seções 3 e 4:** o primeiro teste percorre `viewProfile` (administrador vê `allCourses`) e o ramo "salvar" do `modifyCourse`; o segundo percorre o ramo de `viewProfile` para quem não é admin. Esses caminhos já estavam cobertos pelos testes unitário e de integração, então o E2E **não altera** os números de arestas (97,22%) nem de mutação (93%). Ele valida o fluxo de ponta a ponta, com navegador, formulário HTML e banco reais.

**Limite conhecido:** os testes não cobrem a exclusão de curso (`btnDelete`) pela interface, para não destruir os dados usados pelos demais testes.

### 5.3 Execução

```bash
cd playwright
npm install
npx playwright install chromium
npx playwright test tests/admin-edita-curso.spec.ts
```

O backend precisa estar no ar em `http://localhost:8000`. O workflow [e2e.yml](../.github/workflows/e2e.yml) roda os testes a cada push e publica os vídeos como artefato `e2e-videos`.

---

## 6. Comandos de Execução

A partir da raiz do repositório:

```bash
# 1. Testes unitários + integração e relatório JaCoCo (target/site/jacoco/index.html)
cd AMICOServer
./mvnw test

# 2. Análise de mutação PIT exclusivamente no AdminController (target/pit-reports/index.html)
./mvnw org.pitest:pitest-maven:1.15.0:mutationCoverage \
  -DtargetClasses=com.example.demo.controllers.AdminController \
  -DtargetTests='com.example.demo.controllers.AdminController*Test'
```
