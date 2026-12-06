# Projeto de Casos de Teste (Técnicas Funcional, Estrutural e Baseada em Defeitos) — `UserService`

Este documento consolida a aplicação das três técnicas de projeto de casos de teste — **Funcional (Caixa-Preta)**, **Estrutural (Caixa-Branca — Todas-Arestas)** e **Baseada em Defeitos (Teste de Mutação com PIT)** — aplicadas à classe de alta complexidade **`com.example.demo.user.UserService`** (responsável: **Thomas Cardoso**), distribuídas nos níveis **unitário**, **integração** e **sistema (E2E)**.

---

## 1. Seleção da Classe de Alta Complexidade

Conforme o [Plano de Testes](plano-de-testes-cos482-webapp2.md) e a medição do JaCoCo/PMD, cada integrante atua sobre uma classe de alta complexidade ciclomática (`CC >= 10`):

| Integrante | Classe Alvo | Método de Maior Complexidade | CC (JaCoCo) |
| --- | --- | --- | --- |
| Gabriella Lima | `MoodleController` | `allCourses` | 85 (classe) |
| Beatriz Farias | `AdminController` | `modifyCourse` | 24 (classe) |
| Rayana Oliveira | `SignUpController` | `registered` | 18 (classe) |
| **Thomas Cardoso** | **`UserService`** | **`updateUser` (CC = 28)** | **55 (classe)** |
| Giulia Cadorin | `CourseInformationController` | `addCourseToUser` | 17 (classe) |

---

## 2. Técnica Funcional (Caixa-Preta)

Casos derivados exclusivamente das especificações e regras de negócio de cadastro, autenticação, atualização de perfil, foto de perfil e exclusão de usuários, sem depender da estrutura interna.

### 2.1 Particionamento de Equivalência e Análise de Valor Limite (AVL)

| Funcionalidade / Campo | Partição Válida | Valores Limite Válidos | Partições Inválidas / Valores Limite Inválidos | Testes que Cobrem |
| --- | --- | --- | --- | --- |
| `passwordMatch` (senha) | `s1.equals(s2)` com `8 <= len <= 14` | `len = 8`, `len = 14` | `s1 != s2`, `len = 7`, `len = 15`, `s1 = null`, `s2 = null` | `UserServiceTest` (unitário), `UserServiceIntegrationTest` (integração), `cadastro-perfil-usuario.spec.ts` (E2E) |
| `correctName` (username) | `5 <= len <= 15` e `^[a-zA-Z0-9_-]*$` | `len = 5` (`"abcde"`), `len = 15` (`"ABCde-123_45678"`) | `len = 4`, `len = 16`, ponto (`"valid.user"`), espaço (`"nome invalido"`) | `UserServiceTest` |
| `isValidEmailAddress` | RFC 822 / `InternetAddress` válido | `"joao.silva+estudos@exemplo.com.br"` | `"not-an-email"`, `""`, `"sem dominio@exemplo.com"` | `UserServiceTest` |
| `updateUser.userFirstName` / `userLastName` | `3 <= len <= 19` | `len = 3` (`"Ana"`, `"Rey"`), `len = 19` | `null`, `len = 2` (`"Al"`, `"Lu"`), `len = 20` | `UserServiceTest`, `UserServiceIntegrationTest` |
| `updateUser.userAddress` | `0 <= len <= 34` | `len = 34` | `null`, `len = 35` | `UserServiceTest`, `UserServiceIntegrationTest` |
| `updateUser.city` / `country` | `0 <= len <= 19` | `len = 19` | `null`, `len = 20` | `UserServiceTest`, `UserServiceIntegrationTest` |
| `updateUser.phoneNumber` | `len == 9` | `len = 9` (`"999876543"`) | `null`, `len = 8` (`"12345678"`) | `UserServiceTest`, `UserServiceIntegrationTest` |
| `updateUser.interests` | `0 <= len <= 49` | `len = 49` | `null`, `len = 50` | `UserServiceTest`, `UserServiceIntegrationTest` |
| `updateUser.urlProfileImage` | `0 <= len <= 79` | `len = 79` | `null`, `len = 80` | `UserServiceTest` |

### 2.2 Tabela de Decisão — Cadastro (`checkUser`) e Controle de Acesso (Integração / E2E)

| Cenário | Regra / Condição | Resultado Esperado | Nível de Teste |
| --- | --- | --- | --- |
| Cadastro aluno válido | Senha, username, e-mail válidos; ambos únicos; `admin = false` | Cria `User` com `isStudent = true`, senha BCrypt, persiste no banco | Unitário + Integração + E2E |
| Cadastro admin/professor | Mesmas condições; `admin = true` | Cria `User` com `isStudent = false`, persiste no banco | Unitário |
| Duplicidade de username | Username já existente no repositório | Retorna `null`, não consulta e-mail, não persiste | Unitário + Integração |
| Duplicidade de e-mail | Username livre, e-mail já existente | Retorna `null`, não persiste | Unitário + Integração |
| Edição de perfil próprio | Sessão autenticada com mesmo `userID` | HTTP `200`, aplica campos válidos e ignora inválidos | Integração + E2E |
| Edição de perfil alheio / sem login | Sessão de outro usuário ou visitante | HTTP `401 Unauthorized`, dados preservados no banco | Integração |
| Exclusão por aluno vs. admin | `ROLE_USER` vs. `ROLE_ADMIN` em `DELETE /api/users/{internalName}` | Aluno recebe HTTP `403 Forbidden`; Admin recebe HTTP `200`, remove vínculos/práticas e revoga acesso (`401`) | Integração + E2E (funcional e não funcional) |

---

## 3. Técnica Estrutural (Caixa-Branca — Critério Todas-Arestas)

A medição estrutural foi executada com **JaCoCo 0.8.11** (`BRANCH` = cobertura de desvios / todas-arestas).

### 3.1 Comparativo Antes vs. Depois (`com.example.demo.user.UserService`)

| Método | Complexidade (CC) | Arestas Antes | Arestas Depois | Linhas Antes | Linhas Depois |
| --- | :---: | :---: | :---: | :---: | :---: |
| `<init>` | 1 | — | — | 7/7 (100%) | 7/7 (100%) |
| `checkUser` | 7 | 12/12 (100%) | 12/12 (100%) | 7/7 (100%) | 7/7 (100%) |
| `updateUser` | 28 | 52/54 (96,3%) | **54/54 (100%)** | 50/50 (100%) | 50/50 (100%) |
| `deleteUser` | 4 | 6/6 (100%) | 6/6 (100%) | 18/18 (100%) | 18/18 (100%) |
| `passwordMatch` | 4 | 6/6 (100%) | 6/6 (100%) | 1/1 (100%) | 1/1 (100%) |
| `correctName` | 4 | 6/6 (100%) | 6/6 (100%) | 1/1 (100%) | 1/1 (100%) |
| `isValidEmailAddress` | 1 | — | — | 7/7 (100%) | 7/7 (100%) |
| `getImgPath` | 2 | 0/2 (0,0%) | **2/2 (100%)** | 0/5 (0,0%) | **5/5 (100%)** |
| `saveImg` | 4 | 3/6 (50,0%) | **6/6 (100%)** | 2/15 (13,3%) | **15/15 (100%)** |
| **Total `UserService`** | **55** | **85/92 (92,39%)** | **92/92 (100,00%)** | **93/111 (83,78%)** | **111/111 (100,00%)** |

> **Meta mínima (>= 80% todas-arestas):** superada com **100,00% (92/92 arestas)** e **100,00% de instruções (512/512)**.
>
> **Atualização pós-inspeção SonarQube (`ecd6c6a`):** com a correção do `javabugs:S2259` (`s1 != null && s1.equals(s2)` em `passwordMatch`, acompanhada do caso `passwordMatch(null, null)`) e da injeção por método `configureDependencies` (`java:S6813`), o SonarQube Cloud / JaCoCo na branch `master` confirmou **100,00% de cobertura** com **94/94 desvios (arestas)** e **115/115 linhas** cobertas.

### 3.2 Arestas Descobertas e Testes Estruturais Adicionados

1. **`updateUser` (linha 72 — `!username.isEmpty()` falso):** adicionado `updateUser_ignoresEmptyUsernameWithoutRepositoryLookup`, garantindo que `username = ""` desvia sem invocar `findByUsername`.
2. **`updateUser` (linha 94 — `MINLENGTH < userLastName.length()` falso):** ampliado `updateUser_rejectsFirstNameAtMaximumLengthAndLastNameAtMinimumBoundary` com sobrenome `"Lu"` (tamanho 2).
3. **`getImgPath` (linha 178 — `!Files.exists(image)` verdadeiro e falso):** adicionados `getImgPath_returnsUserImagePathWhenFileExists` e `getImgPath_returnsDefaultImagePathWhenUserFileDoesNotExist` com diretório temporário `@TempDir`.
4. **`saveImg` (linhas 186, 190 e 202 — arquivo válido, diretório inexistente/existente e `IOException`):** adicionados `saveImg_createsDirectoryTransfersFileAndPersistsUser`, `saveImg_overwritesImageWhenDirectoryAlreadyExists` e `saveImg_returnsNullWhenTransferThrowsIOException`.

---

## 4. Técnica Baseada em Defeitos (Teste de Mutação — PIT)

### 4.1 Configuração Utilizada

- **Ferramenta:** `org.pitest:pitest-maven:1.15.0` com `org.pitest:pitest-junit5-plugin:1.2.1`
- **Conjunto de mutadores:** grupo padrão **`DEFAULTS`** do PIT (`ConditionalsBoundaryMutator`, `NegateConditionalsMutator`, `VoidMethodCallMutator`, `BooleanTrueReturnValsMutator`, `BooleanFalseReturnValsMutator`, `NullReturnValsMutator`, entre outros).
- **Classe alvo:** `com.example.demo.user.UserService`
- **Suíte avaliada:** `com.example.demo.controllers.UserServiceTest` (baseline: 25 testes; após melhorias: 31 testes)

### 4.2 Resultados Antes vs. Depois

| Métrica PIT (`UserService`) | Antes (Baseline — 25 testes) | Depois (Melhorado — 31 testes) | Evolução |
| --- | :---: | :---: | :---: |
| Cobertura de Linhas (PIT) | 93/111 (84%) | **111/111 (100%)** | +16 pp |
| Mutantes Gerados | 83 | 83 | — |
| Mutantes Mortos (*KILLED*) | 71 | **80** | +9 mortos |
| Mutantes Sobreviventes (*SURVIVED*) | 5 | **3** | -2 |
| Mutantes Sem Cobertura (*NO_COVERAGE*) | 7 | **0** | -7 |
| **Escore de Mutação (*Mutation Coverage*)** | **85,54% (86%)** | **96,39% (96%)** | **+10,85 pp** |
| Força dos Testes (*Test Strength*) | 93,42% (71/76) | **96,39% (80/83)** | +2,97 pp |

### 4.3 Detalhamento por Mutador (Antes vs. Depois)

| Mutador (`DEFAULTS`) | Gerados | Mortos Antes | Mortos Depois |
| --- | :---: | :---: | :---: |
| `ConditionalsBoundaryMutator` | 13 | 12 (92%) | **13 (100%)** |
| `NegateConditionalsMutator` | 43 | 40 (93%) | **43 (100%)** |
| `VoidMethodCallMutator` | 18 | 12 (67%) | **15 (83%)** |
| `NullReturnValsMutator` | 5 | 3 (60%) | **5 (100%)** |
| `BooleanTrueReturnValsMutator` | 3 | 3 (100%) | **3 (100%)** |
| `BooleanFalseReturnValsMutator` | 1 | 1 (100%) | **1 (100%)** |
| **Total** | **83** | **71 (86%)** | **80 (96%)** |

### 4.4 Mutantes Eliminados com os Novos Testes (+9)

- **Linha 77 (`NegateConditionalsMutator`) e Linha 78 (`VoidMethodCallMutator` — `setPasswordCrypt`):** antes, o teste apenas verificava `assertFalse("novasenha".equals(updated.getPassword()))`, o que passava mesmo sem atualizar a senha porque `existingUser` já possuía o hash BCrypt de `"senhaantiga"`. A verificação explícita com `BCryptPasswordEncoder.matches("novasenha", updated.getPassword())` e confirmação de preservação da senha original quando vazia/nula matou ambos os mutantes.
- **Linha 94 (`ConditionalsBoundaryMutator`):** testar `userLastName = "Lu"` (tamanho `MINLENGTH = 2`) matou a mutação `<` → `<=`.
- **Linhas 178 e 182 (`getImgPath`):** antes sem cobertura (`NO_COVERAGE`); os dois testes isolados com `@TempDir` mataram `NegateConditionalsMutator` e `NullReturnValsMutator`.
- **Linhas 190, 197, 198 e 200 (`saveImg`):** antes sem cobertura (`NO_COVERAGE`); o uso de `MockMultipartFile` real em diretório temporário inexistente garantiu falha real de I/O caso `Files.createDirectories` fosse pulado (matando linha 190) e verificou bytes gravados no disco, `urlProfileImage` e retorno não nulo (matando linhas 197, 198 e 200).

### 4.5 Análise dos 3 Mutantes Sobreviventes (Mantidos no Cálculo do Escore)

Todos os 3 mutantes remanescentes foram mantidos integralmente no denominador (`80 / 83 = 96,39%`), sem exclusão artificial:

| Linha | Método | Mutador | Descrição | Classificação e Explicação |
| :---: | --- | --- | --- | --- |
| **75** | `updateUser` | `VoidMethodCallMutator` | `removed call to User::setInternalName` | **Mutante equivalente verdadeiro.** Na linha 74, `u.setUsername(username)` já executa `internalName = this.username.replaceAll(" ", "-").toLowerCase()` em `User.java` (linhas 293–296). Remover a chamada redundante na linha 75 produz comportamento observável idêntico para qualquer entrada válida. |
| **59** | `updateUser` | `VoidMethodCallMutator` | `removed call to PrintStream::println` | **Saída de depuração não comportamental.** Trata-se de `System.out.println(user.getUserFirstName())` deixado no código legado; não faz parte do contrato de domínio nem afeta estado ou retorno (o filtro de logging do PIT ignora apenas SLF4J/log4j, não `System.out`). |
| **203** | `saveImg` | `VoidMethodCallMutator` | `removed call to PrintStream::println` | **Saída de depuração não comportamental.** Trata-se de `System.out.println(e.getMessage())` dentro do bloco `catch (IOException)` antes de `return null`. |

---

## 5. Comandos de Execução

A partir da raiz do repositório:

```bash
# 1. Executar testes unitários + integração e gerar relatório JaCoCo (target/site/jacoco/index.html)
cd AMICOServer
./mvnw test

# 2. Executar análise de mutação PIT exclusivamente no UserService (target/pit-reports/index.html)
./mvnw org.pitest:pitest-maven:1.15.0:mutationCoverage \
  -DtargetClasses=com.example.demo.user.UserService \
  -DtargetTests=com.example.demo.controllers.UserServiceTest

# 3. Executar testes E2E (Playwright) com o backend rodando em http://localhost:8000
cd ../playwright
npm install
npx playwright install chromium
npm test
```
