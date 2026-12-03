# Medidas dos Atributos de Qualidade (ISO/IEC 25010) — AMICOurses / `AdminController`

Este documento apresenta a definição dos **níveis alvo (requeridos)** para as características de qualidade de produto do sistema **AMICOurses**, com atenção especial à área administrativa suportada por `AdminController`: criação de cursos, cadastro de professores, edição e exclusão de cursos e o painel `/admin`.

> **Princípio de avaliação:** conforme a norma ISO/IEC 25010, os níveis abaixo descrevem **como o sistema *deve* ser** com base no domínio educacional e nos riscos do produto — e **não** o estado atual da implementação. As lacunas conhecidas entre o requerido e o implementado estão listadas na seção 5.

---

## 1. Contextualização do Modelo (ISO/IEC 25010:2011 vs. ISO/IEC 25010:2023)

A edição **ISO/IEC 25010:2023** revisou o modelo de qualidade de produto de 2011 (8 características) para **9 características**:

- **Usabilidade** (2011) foi renomeada e ampliada para **Capacidade de Interação (*Interaction Capability*)** (2023).
- **Portabilidade** (2011) foi renomeada para **Flexibilidade (*Flexibility*)** (2023).
- **Confiabilidade (*Reliability*)** passou a incorporar a subcaracterística **Ausência de Falhas (*Faultlessness*)** em substituição à antiga denominação *Maturidade*.
- Foi adicionada a 9ª característica **Segurança Operacional (*Safety*)**, voltada à prevenção de danos físicos, financeiros ou ambientais severos.

A avaliação a seguir contempla todas as **9 características do modelo ISO/IEC 25010:2023**, indicando o mapeamento para a edição de 2011 quando há mudança de nomenclatura.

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
| --- | --- | --- | --- | --- |
| 1 | **Adequação Funcional** (*Functional Suitability*) | **Alto** | A área administrativa deve criar cursos, cadastrar professores com as mesmas regras de validação do cadastro de usuários (username de 5 a 15 caracteres, senha de 8 a 14, e-mail válido e únicos), editar apenas os campos preenchidos de um curso e excluí-lo desfazendo todos os vínculos (disciplinas, inscritos, habilidades). Se falhar, cursos ficam com dados errados ou órfãos e professores não conseguem ser cadastrados. | Taxa de correção funcional em testes de aceitação (100% dos fluxos de `/admin` passando); 0 defeitos severos abertos nas regras de edição e exclusão de curso; todas as partições e valores-limite das seções 2.1 e 2.2 do [documento de técnicas](tecnicas-teste-cobertura-mutacao-admin-controller.md) cobertas. |
| 2 | **Segurança** (*Security*) | **Crítico** | Todas as rotas `/admin/**` alteram dados institucionais (cursos, contas de professores) e devem ser acessíveis **somente** por `ROLE_ADMIN`. Uma falha de controle de acesso permite que aluno ou visitante crie professores (conta com privilégios de ensino), edite ou apague cursos de outras pessoas, com impacto acadêmico e legal severo. | 100% das rotas `/admin/**` com verificação de papel admin (0 alterações persistidas por aluno ou visitante); senha de professor gravada com hash BCrypt; nome de arquivo e caminhos vindos do cliente sanitizados (0 vulnerabilidades de path injection no SonarQube). |
| 3 | **Confiabilidade** (*Reliability*, incl. *Faultlessness*) | **Alto** | A exclusão de curso toca várias tabelas (disciplinas, usuários inscritos, habilidades). Falhas no meio do processo ou erro HTTP 500 diante de curso inexistente deixam vínculos quebrados no banco e bloqueiam o trabalho administrativo, sobretudo em início de período letivo. | Taxa de respostas HTTP 5xx < 0,1% nas rotas administrativas; integridade referencial de 100% após exclusão de curso (nenhuma disciplina, habilidade ou matrícula apontando para o curso removido); curso inexistente ignorado sem erro. |
| 4 | **Capacidade de Interação** (*Interaction Capability* / 2011: *Usabilidade*) | **Médio** | O público é pequeno e treinado (administradores), então a exigência é menor que nos fluxos de aluno. Ainda assim, a tabela de cursos editável e os formulários de professor e curso devem indicar claramente o resultado da ação (sucesso ou erro de validação), para evitar que o administrador acredite ter salvo algo que foi rejeitado. | Taxa de conclusão sem assistência das tarefas "editar curso" e "cadastrar professor" >= 90%; mensagem de erro exibida em 100% das rejeições de validação (hoje o controller apenas redireciona). |
| 5 | **Manutenibilidade** (*Maintainability*) | **Alto** | O `modifyCourse` concentra salvar e excluir com complexidade ciclomática 13 (classe com CC = 24) e há um endpoint de exclusão de usuário ainda vazio. Código assim é fácil de regredir a cada mudança, então precisa de testes que protejam o comportamento. | Cobertura estrutural todas-arestas >= 80% (medido: 97,22%); escore de mutação (PIT) >= 80% (medido: 93%); 0 bugs/vulnerabilidades críticas no SonarQube; injeção de dependência por construtor em código novo. |
| 6 | **Eficiência de Desempenho** (*Performance Efficiency*) | **Baixo** | O painel é usado por poucos administradores e de forma esporádica. A listagem carrega todos os cursos e professores de uma vez (`findAll`), o que é aceitável no volume atual do projeto. | Tempo de resposta p95 de `/admin` <= 2.000 ms com o volume de dados de teste; revisar com paginação se o número de cursos crescer de forma significativa. |
| 7 | **Compatibilidade** (*Compatibility*) | **Médio** | O painel é uma página HTML renderizada no servidor (Mustache + Bootstrap) e deve funcionar nos navegadores modernos (Chrome, Firefox, Edge). Os formulários enviam campos pelo padrão HTTP (`POST` com parâmetros), sem depender de recursos específicos de um navegador. | Testes E2E passando em Chromium; formulários de edição enviando os parâmetros `newName`, `newLanguage`, `newType`, `newDescription` e `btnSave`/`btnDelete` conforme o contrato do controller. |
| 8 | **Flexibilidade** (*Flexibility* / 2011: *Portabilidade*) | **Médio** | A aplicação precisa rodar em desenvolvimento local (H2), no CI do GitHub Actions e em Docker com MySQL. O controller não pode depender de caminhos locais fixos. O upload de imagem de curso, delegado ao `CourseService`, deve usar caminhos relativos ao diretório de execução. | Build e testes reproduzíveis via `mvnw` em Windows e Linux; nenhum caminho absoluto no controller; configuração de ambiente externalizada em propriedades. |
| 9 | **Segurança Operacional** (*Safety* — novo em 2023) | **Não Aplicável (N/A)** | A área administrativa é puramente educacional, sem controle de dispositivos físicos, processos industriais, sistemas médicos ou transações financeiras. Falhas não oferecem risco direto à integridade física, ao meio ambiente ou a patrimônio crítico. *(Reavaliar caso sejam incorporados módulos financeiros.)* | Não se aplica no escopo educacional atual. |

---

## 4. Priorização para Verificação no `AdminController`

A definição acima orienta a estratégia de testes aplicada à Entrega 2:

1. **Segurança (Crítico)** → verificada nos testes unitários de perfil (admin, aluno e visitante em `createTeacher`, `modifyCourse` e `viewProfile`) e nos de integração `alunoNaoConsegueCriarProfessor` e `alunoNaoConsegueEditarCurso`; no E2E, pelo teste "Aluno não vê os cursos do painel administrativo" (`admin-edita-curso.spec.ts`). A sanitização de nomes de arquivo foi tratada nas correções do SonarQube no `StudyItemService`.
2. **Adequação Funcional (Alto)** → verificada por particionamento de equivalência e análise de valor limite (seção 2 do documento de técnicas), nos níveis unitário (`AdminControllerTest`, 27 testes), integração (`AdminControllerIntegrationTest`, 5 testes) e E2E (`admin-edita-curso.spec.ts`).
3. **Confiabilidade e Manutenibilidade (Alto)** → verificadas por cobertura todas-arestas (97,22%), teste de mutação com PIT (93%) e pelo teste de exclusão que confere o desfazimento de todos os vínculos e a preservação das outras matrículas.
4. **Capacidade de Interação, Compatibilidade e Flexibilidade (Médio)** → verificadas parcialmente pelo E2E em Chromium e pela execução do build via Maven Wrapper; sem medição quantitativa de usabilidade.
5. **Eficiência de Desempenho (Baixo)** → sem teste dedicado nesta entrega.
