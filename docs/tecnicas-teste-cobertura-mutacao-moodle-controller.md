# MoodleController — testes unitários, cobertura e mutação

## Escopo e testes por método

A suíte final preserva os 29 casos da Entrega 1 e acrescenta 14, totalizando 43. A revisão mantém os fluxos de matrícula, docência, seleção de entrega e download. Para recursos ausentes, a suíte prioriza a operação e o alvo mais relevantes de cada fluxo.

A complexidade ciclomática inicial da classe foi **85**, medida pelo PMD e registrada no [plano de testes](plano-de-testes-cos482-webapp2.md#4-funcionalidades-a-serem-testadas-features-to-be-tested).

| Método | O que a suíte verifica | Novos casos |
|---|---|---:|
| `allCourses` | Página por perfil e matrícula. O caso nominal agora inclui dois módulos, duas práticas e entregas de alunos diferentes. O captor verifica dono, item e estado inicial da entrega salva. | 0 |
| `moduleAction` | Adição, exclusão e bloqueios por opção, perfil ou parâmetro. Professor inscrito sem vínculo docente não pode adicionar módulo. | 1 |
| `uploadStudyItem` | Delegação com arquivo válido e bloqueio de nome vazio, aluno, arquivo vazio e professor fora da disciplina. | 2 |
| `getStudyItemFile` | Material e entrega própria com bytes, nome, MIME e comprimento corretos. Professor pode baixar entrega de aluno. A entrega alheia, falta de matrícula e IDs ausentes bloqueiam o acesso ao arquivo. | 4 |
| `modifyStudyItem` | Edição de nome e tipo, exclusão de material, remoção e desvinculação de múltiplas entregas e ausência de efeito sem ação ou com item inexistente. | 1 |
| `updateCalificationPractice` | Notas 0, 8,5 e 10, estado corrigido e persistência. Aluno e submissão inexistente não provocam alteração. | 3 |
| `modifyPractice` | Upload e preservação de outra entrega, bloqueios por perfil, nome vazio e ausência de matrícula ou submissão. Renomear entrega existente preserva o arquivo. | 3 |

## Técnicas e uso do Mockito

- **Funcional.** A análise de valor-limite verifica a aceitação de 0 e 10, extremos da faixa válida definida pela interface. A nota 8,5 representa o interior da faixa, e a nota inicial 7 torna observável a alteração para zero. A suíte não verifica a rejeição de valores fora da faixa, pois o servidor não valida esses limites, conforme a [issue #13 da Entrega 1](https://github.com/olvrayana/COS482-webapp-2/issues/13).
- Na [integração](testes-integracao-moodle-controller.md), a técnica funcional orienta a verificação de que o dono recebe os bytes da entrega e outro aluno matriculado tem o acesso bloqueado. Nos [testes de sistema](testes-sistema-moodle-controller.md), os cenários verificam o reenvio seguido do download e a alteração de nota pelo professor seguida da consulta pelo aluno, ambos pela interface.
- **Estrutural.** O JaCoCo orientou o teste de download de entrega por professor. Esse cenário percorre a saída que dispensa a checagem de propriedade do aluno. O upload de material vazio exercita a guarda antes de chamar o serviço.
- **Baseada em defeitos.** Os sobreviventes no PIT mostraram que a suíte não observava os vínculos da entidade enviada a `save` nem todos os cabeçalhos de download. O captor e as novas asserções passaram a observar esses efeitos. Duas práticas no modelo também exercitam a atualização do índice que a fixture com uma prática não observava.
- **Isolamento.** Mockito simula sessão, serviços e repositórios. As entidades são reais para inspecionar mudanças de estado. Os downloads leem arquivos em `@TempDir`, com caminho fornecido pelo serviço simulado. Foram removidos dois mocks de repositórios sem uso e os stubs de lookup que o fluxo de nota não consulta. A reflexão chama diretamente os handlers privados, deixando binding e filtros fora do teste unitário.

### Seleção dos cenários

Pela técnica funcional, o particionamento de equivalência distinguiu perfis, matrícula e vínculo docente. Os testes verificam, por exemplo, a recusa de adicionar módulo sem vínculo docente e de enviar uma entrega sem matrícula. Na correção, verificam a alteração da nota pelo professor e sua preservação na tentativa do aluno. No download, cobrem a entrega própria e a alheia. No envio, a presença de outra entrega permite conferir que somente a selecionada muda. Nome vazio, opção de módulo inválida e IDs inexistentes exercitam recusas ou ausência de efeito.

A análise estrutural orientou a inclusão do download pelo professor e do caso de material sem arquivo. A análise de mutantes sobreviventes orientou asserções sobre os vínculos da entrega criada e os cabeçalhos do download. A ampliação encerrou com 43 testes e 88,96% de branches após verificar os fluxos prioritários e atingir as duas metas de 80%. Os 17 branches restantes seguem sem cobertura.

## Interface, caracterizações e defeitos conhecidos

- **Renomear entrega existente.** Na [página da disciplina](../AMICOServer/src/main/resources/templates/HTML/Moodle/student-subject.html#L230), o formulário de uma entrega ainda não corrigida expõe o campo `Rename`, o arquivo sem `required` e a ação `Modify` para uma entrega apresentada. A interface permite enviar o novo nome sem selecionar arquivo. O teste unitário reproduz o multipart vazio e verifica que o nome muda e que o arquivo anterior não é substituído. A conclusão sobre a interface vem da leitura do template, sem execução em navegador.
- **Caracterizações.** Os NPEs herdados de curso ou disciplina ausente em `allCourses` e de sessão nula no upload descrevem a chamada direta atual. Os dois casos de `allCourses` cobrem falhas distintas em `MoodleController`, na rota `/moodle/{curso}/{disciplina}`. A [issue #10](https://github.com/olvrayana/COS482-webapp-2/issues/10) trata do erro 500 ao abrir a página pública `/course/{internalName}`, atendida por `CourseInformationController.course`. A [issue #7](https://github.com/olvrayana/COS482-webapp-2/issues/7) trata da inscrição em curso inexistente em `CourseInformationController.addCourseToUser`, na rota `/course/{internalName}/add`.
- **Entrega 1.** A #13 registra ausência de validação de faixa no servidor, apesar dos limites no formulário. A #14 trata da **primeira entrega** marcada como apresentada sem arquivo válido, situação distinta de renomear uma entrega que já tem arquivo. A #16 registra o uso de `count()` como ID. O stub de `getOne` permite testar o modelo, mas mascara esse problema de persistência. [Registros da Entrega 1](casos-de-teste-manuais-praticas-moodle.md)

## Medição

As tabelas comparam a linha de base, a conclusão da etapa unitária e a [medição final após as correções do SonarQube](inspecao-moodle-controller.md#regressão).

Java 8, Maven 3.5.2, JaCoCo 0.8.11 e PIT 1.15.0 com plugin Jupiter 1.2.1 e operadores padrão. As execuções usaram cópias temporárias independentes, com `$m` apontando para o Maven do Wrapper e `$cache` para o repositório Maven local já abastecido.

```powershell
& $m -o -B "-Dmaven.repo.local=$cache" '-Dtest=MoodleControllerTest' `
  '-DtargetClasses=com.example.demo.controllers.MoodleController' `
  '-DtargetTests=com.example.demo.controllers.MoodleController*Test' `
  clean test org.pitest:pitest-maven:1.15.0:mutationCoverage
& $m -o -B "-Dmaven.repo.local=$cache" verify
```

| Indicador | Linha de base | Conclusão da etapa unitária | Após o SonarQube |
|---|---:|---:|---:|
| Linhas | 190/194 · 97,94% | 190/194 · 97,94% | **200/204 · 98,04%** |
| Instruções | 919/929 · 98,92% | 919/929 · 98,92% | **948/958 · 98,96%** |
| Branches | 118/154 · 76,62% | 137/154 · 88,96% | **137/154 · 88,96%** |

Na conclusão da etapa unitária, o JaCoCo registrou 26/26 branches em `allCourses`, 17/20 em `moduleAction`, 10/12 em `uploadStudyItem`, 27/28 em `getStudyItemFile`, 12/14 em `modifyStudyItem`, 16/20 em `updateCalificationPractice` e 29/34 em `modifyPractice`. Nessa medição anterior às correções do SonarQube, as quatro linhas sem cobertura ficam nos blocos de tratamento de I/O dos dois uploads.

| Indicador | Linha de base | Conclusão da etapa unitária | Após o SonarQube |
|---|---:|---:|---:|
| Testes do Moodle aprovados | 29 | 43 | **43** |
| Mutantes gerados / mortos | 94 / 80 | 94 / 92 | **87 / 85** |
| Sobreviventes / sem cobertura | 12 / 2 | 0 / 2 | **0 / 2** |
| Escore de mutação | 85,11% | 97,87% | **97,70%** |

Na conclusão da etapa unitária, as duas execuções terminaram sem falhas, erros ou casos ignorados. O `verify` reproduziu os contadores JaCoCo da classe. As duas metas de 80% foram atingidas. Os dois mutantes sem cobertura removem os `println` dos tratamentos de I/O de `uploadStudyItem` (linha 213) e `modifyPractice` (linha 424). A força dos testes foi 100% (92/92 mutantes alcançados).

Após as correções do SonarQube, as alterações de produção mudaram o conjunto de mutantes de 94 para 87. O escore passou de 97,87% para 97,70%, com zero sobreviventes e dois sem cobertura nas duas medições. A cobertura de mutação do PIT, expressa aqui como escore, divide os mutantes mortos pelo total gerado. A força dos testes considera somente os cobertos e permaneceu em 100% (92/92 antes e 85/85 depois).

[Evidência da Entrega 1](../artifacts/baseline-moodle-entrega2-323d460.zip) · [Evidência da conclusão da etapa unitária](../artifacts/moodle-testes-unitarios-entrega2-final.zip). Os ZIPs incluem os relatórios JaCoCo e PIT da classe, os resultados Surefire do Moodle e um resumo da execução. Os ZIPs intermediários e os logs brutos ficam locais.
