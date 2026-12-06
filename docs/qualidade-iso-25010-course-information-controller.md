# Medidas dos Atributos de Qualidade (ISO/IEC 25010) — AMICOurses / `CourseInformationController`

Este documento define os **níveis alvo (requeridos)** das características de qualidade de produto do **AMICOurses** para a parte suportada pelo `CourseInformationController`: as páginas públicas de um curso (descrição, datas, disciplinas e habilidades), a imagem do curso e a **inscrição do aluno no curso**.

> **Princípio de avaliação:** conforme a ISO/IEC 25010, os níveis abaixo descrevem **como o sistema *deve* ser**, com base no domínio educacional e nos riscos do produto, e **não** o estado atual da implementação. As diferenças entre o requerido e o implementado estão na seção 4.

---

## 1. Contextualização do Modelo (ISO/IEC 25010:2011 vs. ISO/IEC 25010:2023)

A edição **ISO/IEC 25010:2023** revisou o modelo de 2011 (8 características) para **9 características**:

- **Usabilidade** (2011) passou a ser **Capacidade de Interação** (*Interaction Capability*).
- **Portabilidade** (2011) passou a ser **Flexibilidade** (*Flexibility*).
- Em **Confiabilidade**, a subcaracterística *Maturidade* foi substituída por **Ausência de Falhas** (*Faultlessness*).
- Foi incluída a 9ª característica, **Segurança Operacional** (*Safety*).

A avaliação usa as 9 características de 2023, indicando o nome de 2011 quando ele mudou.

---

## 2. Escala Ordinal

| Nível | Significado |
| --- | --- |
| **Não Aplicável (N/A)** | A característica não se aplica ao domínio ou ao escopo da classe; sua ausência não gera risco relevante. |
| **Baixo** | Desejável, mas não prioritário. Desvios causam incômodo mínimo e têm contorno simples. |
| **Médio** | Importante para o uso cotidiano. Falhas degradam a experiência ou aumentam o esforço, sem perda de dados. |
| **Alto** | Essencial para a confiança no sistema. Desvios quebram fluxos centrais (como a inscrição em curso) ou exibem informação errada ao aluno. |
| **Crítico** | Inegociável. Falhas comprometem dados pessoais, credenciais ou a integridade dos registros acadêmicos. |

---

## 3. Avaliação dos Atributos de Qualidade (Níveis Requeridos)

| # | Característica (2023 / 2011) | Nível Alvo | Justificativa no AMICOurses e Consequência de Falha | Métricas / Medidas Observáveis (ref. ISO/IEC 25023) |
| --- | --- | --- | --- | --- |
| 1 | **Adequação Funcional** (*Functional Suitability*) | **Alto** | A inscrição é o fluxo principal do aluno: quem está logado e não tem relação com o curso deve ser inscrito; quem já está inscrito ou já concluiu deve receber a mensagem correta, sem duplicar registros. A página do curso deve mostrar nome, descrição e datas corretas. Se falhar, o aluno fica sem acesso ao curso, aparece duas vezes na lista de inscritos ou vê informação errada (como as datas com o mês trocado pelos minutos, corrigidas na [issue #9](https://github.com/olvrayana/COS482-webapp-2/issues/9)). | 100% das regras da tabela de decisão (R1 a R4) da seção 2.2 do [documento de técnicas](tecnicas-teste-cobertura-mutacao-course-information-controller.md) passando nos testes; 0 inscrições duplicadas no banco após nova tentativa; datas no formato `dd-MM-yyyy`. |
| 2 | **Segurança** (*Security*) | **Alto** | A inscrição só pode ser feita por usuário autenticado e sempre para o próprio usuário da sessão, nunca para um terceiro. As páginas de informação do curso são públicas e não expõem dados pessoais. O nível não é Crítico porque a classe não trata credenciais nem dados sensíveis; ela só associa o aluno logado a um curso. | 0 inscrições gravadas para visitante sem login; usuário inscrito sempre igual ao da sessão (`SessionUserComponent`); ações que alteram dados feitas por método HTTP que não seja `GET` (ver lacuna L3). |
| 3 | **Confiabilidade** (*Reliability*, incl. *Faultlessness*) | **Alto** | Um link quebrado ou um curso excluído não pode derrubar a página com erro 500, e a mensagem de aviso de um aluno não pode aparecer para outro. Recursos como o arquivo da imagem precisam ser fechados para não esgotar o servidor com o tempo. | Taxa de respostas HTTP 5xx < 0,1% nas rotas `/course/**` e `/courses/img/**`; curso inexistente respondendo 404 (hoje: 500, ver lacuna L1); 0 vazamentos de recurso apontados pelo SonarQube (`java:S2095` corrigido). |
| 4 | **Capacidade de Interação** (*Interaction Capability* / 2011: *Usabilidade*) | **Médio** | Os usuários são alunos sem treinamento. Quando a inscrição é recusada, o aviso precisa explicar o motivo (falta de login, já inscrito ou já concluído) e aparecer uma única vez. Datas devem estar num formato que o aluno entenda. | 100% das recusas com mensagem visível (`role="alert"`), verificado pelo E2E `inscricao-curso-erros.spec.ts`; aviso some na visita seguinte; taxa de conclusão sem ajuda da tarefa "se inscrever em um curso" >= 90%. |
| 5 | **Manutenibilidade** (*Maintainability*) | **Alto** | `addCourseToUser` concentra a regra de negócio da inscrição, com vários desvios e laços (classe com Cxty = 17). O código original tinha injeção por campo e `@RequestMapping` sem método, o que dificultava testar e entender a classe. | Cobertura todas-arestas >= 80% (medido: **100%**, 22/22); escore de mutação PIT >= 80% (medido: **97%**, 28/29); 0 issues abertas da classe no SonarQube (as 5 encontradas nos filtros do grupo foram corrigidas no código); injeção por construtor. |
| 6 | **Eficiência de Desempenho** (*Performance Efficiency*) | **Baixo** | As páginas são consultas simples por `internalName` e a busca do curso nas listas do aluno é linear, adequada ao número de cursos de um aluno. A imagem é enviada em fluxo, sem carregar o arquivo inteiro na memória. | Tempo de resposta p95 de `/course/{internalName}` <= 2.000 ms com os dados de teste; imagem enviada com `Content-Length` correto. |
| 7 | **Compatibilidade** (*Compatibility*) | **Médio** | As páginas são HTML renderizado no servidor (Mustache + Bootstrap) e precisam funcionar nos navegadores modernos. A imagem é servida como `image/jpeg`, um formato aceito por todos eles. | Testes E2E passando em Chromium; resposta da imagem com `Content-Type: image/jpeg` (verificado no teste de integração). |
| 8 | **Flexibilidade** (*Flexibility* / 2011: *Portabilidade*) | **Médio** | A aplicação roda em H2 local, no CI do GitHub Actions e em Docker. O caminho da imagem vem do `CourseService` e não deve ser um caminho absoluto fixo no controller. | Build e testes reproduzíveis no Windows e no Linux (CI); nenhum caminho absoluto no controller. |
| 9 | **Segurança Operacional** (*Safety*, novo em 2023) | **Não Aplicável (N/A)** | A classe só mostra informações de cursos e registra inscrições. Não controla dispositivos físicos nem movimenta dinheiro, então falhas não causam dano físico, financeiro ou ambiental. | Não se aplica no escopo atual. |

---

## 4. Lacunas Conhecidas entre o Requerido e o Implementado

| # | Lacuna | Característica afetada | Situação |
| --- | --- | --- | --- |
| L1 | Curso inexistente em `/course/{internalName}` (e em `/subjects`, `/skills` e, com usuário logado, `/add`) gera `NullPointerException` e erro 500, em vez de 404. | Confiabilidade | Registrada em [issue-course-not-found-500.md](issue-course-not-found-500.md). O comportamento atual está documentado pelo teste `cursoInexistente_comportamentoAtual_lancaNullPointerException`. |
| L2 | `message` e `error` são atributos do controller, que é um *singleton* do Spring. Com dois usuários ao mesmo tempo, o aviso de um pode aparecer na página do outro. | Confiabilidade, Capacidade de Interação | Não corrigida. A solução seria guardar o aviso na sessão ou usar `RedirectAttributes` (*flash attributes*). |
| L3 | A inscrição é feita por `GET /course/{internalName}/add`, que altera dados. Isso permite inscrever o aluno logado só por ele abrir um link (CSRF). | Segurança | Não corrigida. A solução seria trocar para `POST` com token CSRF. |
| L4 | `java:S2095`: o `InputStream` da imagem não era fechado. | Confiabilidade | **Corrigida** com `try-with-resources` (seção 8 do README). |
| L5 | Datas exibidas com `dd-mm-yyyy` (minutos no lugar do mês). | Adequação Funcional | **Corrigida** na [issue #9](https://github.com/olvrayana/COS482-webapp-2/issues/9). |

---

## 5. Priorização para Verificação no `CourseInformationController`

1. **Adequação Funcional (Alto)** → particionamento de equivalência e tabela de decisão da inscrição, nos níveis unitário (`CourseInformationControllerTest`, 27 testes), integração (`CourseInformationControllerIntegrationTest`, 11 testes) e E2E (`inscricao-curso-erros.spec.ts`, 3 testes).
2. **Segurança (Alto)** → testes de visitante sem login nos três níveis (nada é gravado e o aviso de login aparece) e teste de integração com login real pelo Spring Security.
3. **Confiabilidade (Alto)** → testes de imagem (200 e 404), teste do aviso que some na visita seguinte e correção do `java:S2095`; as lacunas L1 a L3 ficam registradas para correção futura.
4. **Manutenibilidade (Alto)** → cobertura todas-arestas (100%), mutação com PIT (97%) e correção das 5 issues do SonarQube.
5. **Capacidade de Interação, Compatibilidade e Flexibilidade (Médio)** → verificadas parcialmente pelo E2E em Chromium (mensagens de alerta) e pela execução do build no CI; sem medição quantitativa de usabilidade.
6. **Eficiência de Desempenho (Baixo)** → sem teste dedicado nesta entrega.
