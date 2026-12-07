# Testes de integração do MoodleController

A suíte usa JUnit Jupiter, `@SpringBootTest` e `@AutoConfigureMockMvc`, como as demais suítes de integração do grupo. Os casos enviam requisições às rotas `/moodle/**` com segurança ativa. O login por `/api/logIn` exerce o provedor real de autenticação e o `UserRepository`. A sessão devolvida é usada pelo `SessionUserComponent` nas requisições do Moodle.

Os seis testes abaixo passaram isoladamente, em conjunto e em ordem alternativa.

| Cenário | Componentes exercitados pela operação | Comportamento e verificações |
| --- | --- | --- |
| 1. Aluno envia e baixa a própria entrega | `MoodleController`, `CourseRepository`, `PracticesRepository`, `PracticesService`, H2 e disco | O POST multipart persiste nome, nome original e estado de apresentação, preservando aluno e atividade. O download devolve os mesmos bytes e o nome do anexo. O registro inicial é preparado no banco para isolar a #16. |
| 2. Professor corrige uma entrega | `MoodleController`, `SubjectService`, consulta ao curso pelo `CourseRepository`, `PracticesRepository` e H2 | A nota 8,5 e o estado corrigido são recuperados numa nova consulta. A entrega continua apresentada e vinculada ao aluno e à atividade. |
| 3. Outro aluno matriculado tenta baixar a entrega | Sessões distintas, `MoodleController`, `CourseRepository`, persistência e gravação via `PracticesService` na preparação e no download de controle pelo dono | A requisição do dono confirma que os bytes estão disponíveis. Na requisição negada, a checagem de proprietário ocorre antes da chamada ao serviço de arquivo. O outro aluno recebe corpo vazio e nenhum cabeçalho de anexo. O teste deixa livre o status HTTP. |
| 4. Professor envia material e aluno baixa | `MoodleController`, `SubjectService`, `CourseRepository`, `StudyItemService`, `StudyItemRepository`, `SubjectRepository`, H2 e disco | O material é persistido como item comum no módulo 1 da disciplina, com nome e arquivo originais. A sessão do aluno recupera os bytes gravados pelo professor. |
| 5. Professor adiciona um módulo | `MoodleController`, `SubjectService`, `CourseRepository`, `SubjectRepository` e H2 | Uma nova leitura confirma o incremento de exatamente um no número de módulos. |
| 6. Professor exclui atividade com entregas | `MoodleController`, consultas via `SubjectService` e `CourseRepository`, exclusão via `StudyItemRepository` e `PracticesRepository`, H2 | A atividade e suas duas entregas deixam de existir. A atividade vizinha, sua entrega, seus vínculos e o usuário conferido permanecem. A operação foi validada no banco. A remoção de arquivos pela rota de exclusão ficou fora deste cenário. |

Os componentes listados são os envolvidos nas operações exercitadas. O contexto Spring sobe outros beans, e os repositórios também são usados para preparar e conferir fixtures. Isso, por si só, não significa que uma determinada rota valide a integração com esses componentes.

## Diferença em relação aos unitários

Os 43 unitários chamam os handlers diretamente e simulam serviços, sessão e repositórios com Mockito. A integração cobre a passagem de parâmetros web, a sessão autenticada, os vínculos JPA recarregados do H2 e a leitura de bytes efetivamente gravados. Cada teste cria dados próprios e usa IDs atribuídos pelo banco. A limpeza remove os vínculos e registros criados, além das pastas exclusivas de teste.

## Resultados e limitação do identificador

| Execução | Aprovados | Falhas | Erros | Ignorados |
| --- | ---: | ---: | ---: | ---: |
| Seis execuções individuais | 6 | 0 | 0 | 0 |
| Integração em ordem alternativa | 6 | 0 | 0 | 0 |
| Integração e unitários do Moodle | 49 | 0 | 0 | 0 |
| `verify` do grupo | 185 | 0 | 0 | 0 |

A primeira execução reproduziu uma rejeição real do filtro de segurança com o identificador `práticas-moodle` codificado na URL. O cadastro normal permite esse valor: [a criação de disciplina](../AMICOServer/src/main/java/com/example/demo/controllers/SubjectListController.java#L125) recebe o nome, e [a formação do identificador](../AMICOServer/src/main/java/com/example/demo/subject/Subject.java#L159) troca espaços por hífens e preserva acentos. [O link da interface](../AMICOServer/src/main/resources/templates/HTML/StudentCourses/student-course-overview.html#L61) insere esse identificador na rota Moodle. Portanto, a fixture expôs uma combinação que a aplicação pode gerar. A rejeição foi observada via MockMvc, antes do handler. O percurso em navegador não foi reproduzido. Os seis casos finais usam um identificador ASCII para testar as operações aprovadas.

[Evidências compactas das execuções](../artifacts/moodle-testes-integracao-entrega2.txt) · [Código da suíte](../AMICOServer/src/test/java/com/example/demo/controllers/MoodleControllerIntegrationTest.java)

O [CI Maven na master](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368402)
executou 185 testes na revisão `ec72ac6`, todos aprovados.
