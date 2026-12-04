# Projeto de Casos de Teste (Técnicas Funcional, Estrutural e Baseada em Defeitos) — `SignUpController`

Este documento consolida a aplicação das três técnicas de projeto de casos de teste — **Funcional (Caixa-Preta)**, **Estrutural (Caixa-Branca — Todas-Arestas)** e **Baseada em Defeitos (Teste de Mutação com PIT)** — aplicadas à classe **`com.example.demo.controllers.SignUpController`** (responsável: **Rayana Oliveira**), nos níveis **unitário**, **integração** e **sistema (E2E)**.

---

## 1. Classe Alvo e Escopo
- **Classe:** `com.example.demo.controllers.SignUpController`
- **Métodos / Endpoints:** `<init>` (construtor), `signup` (`GET /signup`) e `registered` (`POST /registered`) — 3 métodos, complexidade ciclomática da classe (`Cxty`) = **18**
- **Refatorações realizadas (SonarQube):** adoção de injeção por construtor (`private final` em `UserRepository` e `UserService`) e restrição explícita do método HTTP (`@GetMapping("/signup")`)
- **Resumo das métricas:**
  - **JaCoCo (arestas / desvios):** **100%** (`0` desvios não cobertos) e **35/35 linhas (100%)**
  - **PIT (1.7.4):** **22/22 mutantes mortos (100% de Mutation Coverage)** e **22/22 (100% de Test Strength)**, sem mutantes sobreviventes
  - **Testes:** **21** unitários (`SignUpControllerTest`), **7** de integração (`SignUpControllerIntegrationTest`) e **4** E2E (`SignUpE2ETest`)

---

## 2. Técnica Funcional (Caixa-Preta)

### 2.1 Particionamento de Equivalência e Análise de Valor Limite (AVL)
| Funcionalidade / Campo | Partição Válida | Valores Limite Válidos | Partições Inválidas / Valores Limite Inválidos | Testes que Cobrem |
| --- | --- | --- | --- | --- |
| Acesso ao formulário (`GET /signup`) | Requisição `GET` em `/signup` | — | — | `SignUpControllerTest`, `SignUpControllerIntegrationTest`, `SignUpE2ETest` |
| `username` | `5 <= len <= 15` e caracteres permitidos (`[A-Za-z0-9_-]`) | `len = 5`, `len = 15` | Vazio (`""`), `len = 3`, `len = 4`, `len = 16`, `len = 17`, caracteres inválidos (ex.: `user@name`), já existente | `SignUpControllerTest`, `SignUpControllerIntegrationTest`, `SignUpE2ETest` |
| `userMail` | Formato de e-mail válido e não cadastrado | — | Vazio (`""`), formato inválido (`email-invalido`), e-mail já cadastrado | `SignUpControllerTest`, `SignUpControllerIntegrationTest`, `SignUpE2ETest` |
| `password` / `repeatPassword` | Senhas iguais dentro da faixa válida (`8 <= len <= 14`) | `len = 8`, `len = 14` | Vazias (`""`), senhas diferentes, `len = 6`, `len = 7`, `len = 15`, `len = 16` | `SignUpControllerTest`, `SignUpControllerIntegrationTest`, `SignUpE2ETest` |

### 2.2 Tabela de Decisão — Fluxo de Cadastro (`POST /registered`)
| Cenário | Condições Principais | Resultado Esperado | Nível de Teste |
| --- | --- | --- | --- |
| Cadastro válido | Campos preenchidos, senhas iguais, `username` e e-mail válidos e únicos | Persiste usuário, redireciona/exibe tela de login (`HTML/LogIn/login`) e permite login | Unitário + Integração + E2E |
| Campos obrigatórios vazios | `username`, `password` ou `userMail` vazio | Retorna `HTML/LogIn/signup` com `wrongData = true` e mensagem específica | Unitário |
| Senhas divergentes ou fora do limite | `password != repeatPassword` ou tamanho fora da faixa válida | Retorna `HTML/LogIn/signup` com `wrongData = true` e mensagem correspondente | Unitário + Integração + E2E |
| `username` inválido ou duplicado | Fora do limite/padrão ou já cadastrado | Retorna `HTML/LogIn/signup` com `wrongData = true` e mensagem correspondente | Unitário + Integração + E2E |
| `userMail` inválido ou duplicado | Formato inválido ou já cadastrado | Retorna `HTML/LogIn/signup` com `wrongData = true` e mensagem correspondente | Unitário + Integração + E2E |

---

## 3. Técnica Estrutural (Caixa-Branca — Critério Todas-Arestas)
A medição estrutural foi apurada com **JaCoCo 0.8.11** (`BRANCH` = cobertura de desvios/arestas):

| Métrica (`com.example.demo.controllers.SignUpController`) | Valor Apurado | Cobertura |
| --- | :---: | :---: |
| Complexidade ciclomática (`Cxty`) | 18 | — |
| Métodos | 3 | 100% (`0` não cobertos) |
| Desvios / Arestas (`Missed Branches = 0`) | 0 perdidos | **100%** |
| Linhas | 35/35 (`0` perdidas) | **100%** |
| Instruções | 100% (`0` perdidas) | **100%** |

> **Meta (>= 80% todas-arestas):** superada com **100% de cobertura de desvios/arestas** e **35/35 linhas (100%)**.

---

## 4. Técnica Baseada em Defeitos (Teste de Mutação — PIT)
- **Ferramenta:** PIT (`1.7.4`)
- **Classe alvo:** `com.example.demo.controllers.SignUpController`
- **Suítes avaliadas:** `SignUpControllerTest` (21 testes) e `SignUpControllerIntegrationTest` (7 testes)

| Métrica | Resultado |
| --- | :---: |
| Line Coverage | **100% (35/35)** |
| Mutation Coverage | **100% (22/22)** |
| Test Strength | **100% (22/22)** |
| Mutantes sobreviventes | **0** |

Todos os **22/22 mutantes gerados (100%)** foram eliminados pelos casos de teste, sem mutantes sobreviventes.

---

## 5. Teste de Sistema (E2E — Selenium / HtmlUnitDriver)
- **Arquivo:** [SignUpE2ETest.java](../AMICOServer/src/test/java/com/example/demo/e2e/SignUpE2ETest.java)
- **Execução:** 4 cenários E2E (`0` falhas, `0` erros) utilizando `HtmlUnitDriver` em porta aleatória (`WebEnvironment.RANDOM_PORT`).
- **Cenários cobertos:** cadastro válido com persistência e avanço para a tela de login; rejeição de senhas diferentes; rejeição de e-mail inválido; rejeição de `username` duplicado — todos verificando o comportamento na interface e o estado no banco, com limpeza dos registros de teste ao final.

---

## 6. Comandos de Execução
A partir da pasta `AMICOServer`:
```bash
./mvnw test
./mvnw org.pitest:pitest-maven:mutationCoverage \
  -DtargetClasses=com.example.demo.controllers.SignUpController \
  -DtargetTests='com.example.demo.controllers.SignUpController*Test'
