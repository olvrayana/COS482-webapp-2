# Avaliação de Qualidade (ISO/IEC 25010:2023) — `SignUpController`

Este documento apresenta a definição dos níveis alvo (requeridos) para as características de qualidade de produto do sistema **AMICOurses** (`AMICOServer`), com atenção especial ao fluxo de cadastro suportado por **`com.example.demo.controllers.SignUpController`** (`GET /signup` e `POST /registered`) — responsável: **Rayana Oliveira**.

**Princípio de avaliação:** conforme a norma ISO/IEC 25010, os níveis abaixo descrevem como o sistema deve ser com base no domínio educacional e nos riscos do produto — e não apenas o estado atual da implementação.

---

## 1. Contextualização do Modelo (ISO/IEC 25010:2011 vs. ISO/IEC 25010:2023)
A edição **ISO/IEC 25010:2023** revisou o modelo de qualidade de produto de **2011** (8 características) para **9 características**:
- **Usabilidade** (2011) foi renomeada e ampliada para **Capacidade de Interação** (*Interaction Capability*) (2023).
- **Portabilidade** (2011) foi renomeada para **Flexibilidade** (*Flexibility*) (2023).
- **Confiabilidade** (*Reliability*) passou a incorporar a subcaracterística **Ausência de Falhas** (*Faultlessness*) em substituição à antiga denominação *Maturidade*.
- Foi adicionada a 9ª característica **Segurança Operacional** (*Safety*), voltada à prevenção de danos físicos, financeiros ou ambientais severos.

A avaliação a seguir contempla todas as **9 características** do modelo **ISO/IEC 25010:2023**, indicando o mapeamento para a edição de **2011** quando há mudança de nomenclatura.

---

## 2. Escala Ordinal Definida

| Nível | Significado e Critério de Exigência |
| --- | --- |
| **Não Aplicável (N/A)** | A característica não se aplica ao domínio ou ao escopo operacional do sistema; eventual ausência não gera risco relevante ao usuário ou à organização. |
| **Baixo** | Requisito desejável, porém não prioritário. Desvios causam incômodo mínimo ou exigem contornos simples, sem comprometer os objetivos acadêmicos ou a integridade dos dados. |
| **Médio** | Requisito importante para a operação cotidiana. Falhas degradam a experiência ou aumentam esforço operacional, mas podem ser mitigadas sem perda de dados nem interrupção prolongada do serviço. |
| **Alto** | Requisito essencial para a confiabilidade e adoção da plataforma. Desvios provocam falhas em fluxos críticos (cadastro, matrícula, submissão de práticas, manutenção), gerando retrabalho relevante ou perda de confiança dos usuários. |
| **Crítico** | Requisito inegociável de primeira ordem. Qualquer falha compromete dados pessoais/credenciais, integridade de avaliações ou disponibilidade das funções centrais do sistema, podendo inviabilizar o uso em produção ou violar normas de privacidade (ex.: LGPD/GDPR). |

---

## 3. Avaliação dos Atributos de Qualidade (Níveis Requeridos)

| # | Característica (ISO/IEC 25010:2023 / 2011) | Nível Alvo | Justificativa no Contexto do AMICOurses e Consequência de Falha | Métricas / Medidas Observáveis (ref. ISO/IEC 25023) |
| :-: | --- | :---: | --- | --- |
| 1 | **Adequação Funcional** (*Functional Suitability*) | **Alto** | O fluxo de cadastro (`GET /signup` e `POST /registered`) deve renderizar o formulário e validar campos vazios, senhas (`8` a `14` caracteres e correspondência), `username` (`5` a `15` caracteres, caracteres válidos e unicidade) e `userMail` (formato válido e unicidade). Se falhar, usuários inválidos são cadastrados ou cadastros legítimos são bloqueados indevidamente. | 100% dos cenários funcionais de cadastro passando nos testes unitários (21), de integração (7) e E2E (4); todas as partições e valores-limite das seções 2.1 e 2.2 do documento de técnicas cobertas. |
| 2 | **Segurança** (*Security*) | **Crítico** | O endpoint `POST /registered` cria contas com `username`, `userMail` e senha, integrando-se à autenticação da aplicação. Falhas de validação ou exposição indevida de método HTTP em rotas podem permitir criação indevida de contas ou comprometer o controle de acesso e dados de usuários. | Endpoint `/signup` restrito explicitamente a `@GetMapping("/signup")` (alerta de método HTTP resolvido no SonarCloud); 0 alertas de injeção por campo no SonarCloud; autenticação de usuário cadastrado verificada em teste de integração (`/api/logIn`). |
| 3 | **Confiabilidade** (*Reliability*, incl. *Faultlessness* / 2011: *Maturidade*) | **Alto** | Quando há erro de validação, campos vazios ou duplicidade de `username` ou `userMail`, o sistema deve manter `wrongData = true`, informar a mensagem adequada e não gravar registros inválidos ou duplicados no banco. Se falhar, surgem contas duplicadas ou inconsistentes que exigem limpeza manual. | 0 falhas ou erros nos testes unitários, de integração e E2E; 100% dos cenários de duplicidade e entrada inválida sem persistência indevida e com limpeza dos dados de teste ao final. |
| 4 | **Capacidade de Interação** (*Interaction Capability* / 2011: *Usabilidade*) | **Médio** | O cadastro é realizado por alunos, professores ou novos usuários que precisam entender rapidamente por que um envio foi recusado (senha fora do tamanho, senhas diferentes, e-mail inválido ou usuário já existente). Se o feedback falhar, o usuário abandona o cadastro sem saber o que corrigir. | Atributos `wrongData` e `errorMessage` verificados na view `HTML/LogIn/signup` e mensagens de erro visíveis na interface em 100% dos cenários inválidos cobertos pelo `SignUpE2ETest`. |
| 5 | **Manutenibilidade** (*Maintainability*) | **Médio** | A classe `SignUpController` possui complexidade ciclomática `Cxty = 18` concentrada nas verificações de `registered`, mas o fluxo de cadastro em si muda com menor frequência que regras específicas de domínio. Ainda assim, alterações exigem testes firmes para evitar regressões silenciosas. | Cobertura estrutural de desvios/linhas no JaCoCo = **100%** (`35/35` linhas, `0` desvios perdidos); escore de mutação (PIT) = **100%** (`22/22` mutantes mortos); injeção por construtor (`private final`) aplicada em `UserRepository` e `UserService`. |
| 6 | **Eficiência de Desempenho** (*Performance Efficiency*) | **Baixo** | O fluxo de cadastro executa validações diretas e consultas pontuais por `username` e `userMail`, não representando um gargalo crítico em comparação a consultas mais pesadas ou operações em lote da plataforma. | Execução unitária em ~2,8s, integração em ~10,7s e E2E via `HtmlUnitDriver` sem navegador gráfico; monitorar tempo de resposta caso o volume de cadastros simultâneos cresça. |
| 7 | **Compatibilidade** (*Compatibility*) | **Baixo** | O cadastro opera integrado ao backend Spring MVC/Spring Security e ao formulário HTML do `AMICOServer`, enviando parâmetros padrão (`username`, `userMail`, `password`, `repeatPassword`) sem depender de integrações externas complexas. | Testes de integração (`MockMvc` + Spring Security) e E2E (`HtmlUnitDriver` com `WebEnvironment.RANDOM_PORT`) passando com 0 falhas. |
| 8 | **Flexibilidade** (*Flexibility* / 2011: *Portabilidade*) | **Médio** | A aplicação e sua suíte de testes precisam rodar de forma consistente em desenvolvimento local, no CI do GitHub Actions e em ambiente de teste com porta dinâmica, sem depender de configuração manual de navegador gráfico ou caminhos fixos. | Build e testes reproduzíveis via `./mvnw test` no CI e localmente; `SignUpE2ETest` executando com `HtmlUnitDriver` em `WebEnvironment.RANDOM_PORT` sem interface gráfica. |
| 9 | **Segurança Operacional** (*Safety* — novo em 2023) | **Não Aplicável (N/A)** | O fluxo de cadastro de usuários é puramente educacional/web, sem controle de equipamentos físicos, processos industriais, sistemas médicos ou transações financeiras diretas. Falhas não ameaçam integridade física, vidas ou meio ambiente. | Não aplicável no escopo educacional atual do `AMICOServer` (reavaliar apenas se módulos críticos fora do escopo educacional forem adicionados). |

---

## 4. Decisões Guiadas pelos Níveis Alvo
1. **Priorização em Segurança e Adequação Funcional:** focamos na correção do método HTTP em `/signup` (`@GetMapping("/signup")`) e na cobertura completa das regras, fronteiras e cenários de erro de cadastro nos níveis unitário, de integração e E2E.
2. **Confiabilidade e Manutenibilidade equilibradas:** aplicamos injeção por construtor na `SignUpController` mantendo a compatibilidade com o Spring Boot 1.5.10 e cobrimos os fluxos inválidos/duplicados; caso novas regras sejam adicionadas a `registered` no futuro, convém acompanhar a complexidade ciclomática (`Cxty = 18`).
