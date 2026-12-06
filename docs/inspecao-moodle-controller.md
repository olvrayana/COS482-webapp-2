# Inspeção de código do MoodleController

A referência oficial é a análise da `master` no commit `2b9c56f`. O arquivo
Java daquela revisão e o arquivo anterior à correção em `testes-moodle`
(`4f526d8`) têm o mesmo blob Git
`94f51e11a36e5e274eb4dadfb4b30e2e984fde2f`. A API do SonarQube Cloud
registrou 14 ocorrências abertas. Os JSONs originais e as capturas do
painel ficam em [before-fix](../sonarqube-analysis/moodle-controller-issues/before-fix/).

| Regra | Referência inicial | Antes | Depois no código local |
| --- | --- | --- | --- |
| `java:S2095` | 2 bugs, Blocker. Confiabilidade bloqueadora. `getStudyItemFile`, linhas 262 e 280. | `FileCopyUtils.copy(Files.newInputStream(filePath), res.getOutputStream())` abria a entrada antes de obter a saída. Se a segunda operação falhasse, o utilitário de cópia nem chegaria a ser chamado. | `try (InputStream input = Files.newInputStream(filePath))` garante o fechamento da entrada. `StreamUtils.copy(input, res.getOutputStream())` copia os bytes e mantém a saída sob gestão do contêiner. Os dois fluxos preservam cabeçalhos e condições de acesso. |
| `java:S6813` | 9 code smells, Major. Confiabilidade e manutenibilidade médias. Linhas 48, 50, 52, 54, 56, 60, 62, 64 e 67. | Nove campos com `@Autowired`. | O único construtor recebe as sete dependências efetivamente usadas e inicializa os campos `final`. `UserRepository` e `SubjectRepository` só apareciam na declaração e no import. |
| `java:S3752` | 3 vulnerabilidades, Minor. Segurança baixa. `allCourses`, linha 70, `getStudyItemFile`, linha 224, e `moduleAction`, linha 167. | `@RequestMapping` sem verbo explícito. | `@GetMapping` na página da disciplina e nas duas URLs de download. `moduleAction` ainda exige uma mudança coordenada com a interface. |

Os links de curso e download e os redirecionamentos do MVC usam GET.
Os POSTs dos formulários e as chamadas REST têm rotas próprias.
`moduleAction` concentra a ocorrência de S3752 que ficou fora desta
etapa. Os templates HTML usam links GET para adicionar e excluir módulos,
ações que alteram o estado da disciplina. A migração para POST exige
alterar o mapeamento no controller, substituir os links por formulários
nos templates e adaptar os testes para verificar o novo fluxo.
A mudança ficou como melhoria futura para limitar o escopo da inspeção
e reduzir o risco de regressões na gestão de módulos.

`allCourses` continua criando registros iniciais ausentes durante o GET.
A anotação explicita o acesso HTTP e o efeito colateral continua no método.
As issues #13, #14 e #16, os casos de referências inexistentes e os
identificadores com acento ficam fora do escopo desta etapa.

Capturas oficiais iniciais por regra:
[S2095](../sonarqube-analysis/moodle-controller-issues/before-fix/s2095-stream-download.png),
[S6813](../sonarqube-analysis/moodle-controller-issues/before-fix/s6813-injecao-por-campo.png) e
[S3752](../sonarqube-analysis/moodle-controller-issues/before-fix/s3752-metodo-http.png).
O JSON registra todas as instâncias e suas linhas.

## Confirmação oficial em código completo

O SonarQube Cloud analisou o commit `ec72ac6` na `master`, após a
integração do PR #30. O **Quality Gate ficou OK** e a consulta de código
completo para `MoodleController.java` confirmou a redução de **14 para
1 ocorrência aberta**.

| Regra | Referência inicial (`2b9c56f`) | Após a integração (`ec72ac6`) |
| --- | ---: | ---: |
| S2095 | 2 | 0 |
| S6813 | 9 | 0 |
| S3752 | 3 | 1 |
| **Total** | **14** | **1** |

A ocorrência restante de S3752 está em `moduleAction`, na linha 164.
A [captura oficial da lista filtrada](../sonarqube-analysis/moodle-controller-issues/after-fix/master-ec72ac6-overview.png)
mostra uma ocorrência aberta no arquivo. A
[captura do detalhe](../sonarqube-analysis/moodle-controller-issues/after-fix/master-ec72ac6-moduleAction.png)
identifica a regra e a linha.
O [JSON da análise na master](../sonarqube-analysis/moodle-controller-issues/after-fix/analise-sonar-master-ec72ac6.json)
registra a revisão, o Quality Gate e o resultado da consulta. A
[análise de `6800240` na branch curta](../sonarqube-analysis/moodle-controller-issues/after-fix/analise-sonar-6800240.json)
permanece como evidência histórica daquele escopo.

[CI da referência](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47462680952) ·
[CI da master integrada](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368402).

## Regressão

As medições usam Java 8, Maven 3.5.2, JaCoCo 0.8.11, PIT 1.15.0 e o
plugin PIT para JUnit 5 na versão 1.2.1. Nenhum operador de mutação foi
personalizado. A cobertura antes do `verify` veio de
`clean test -Dtest=MoodleControllerTest`. No PIT comparável, o filtro
`targetTests` seleciona exatamente `MoodleControllerTest`, pois o
curinga da execução histórica também alcança a classe de integração que
foi acrescentada depois daquela medição.

| Indicador | Referência antes | Após a correção |
| --- | ---: | ---: |
| Unitários do Moodle | 43 | 43 aprovados |
| Integração do Moodle | 6 | 6 aprovados |
| Testes executados pelo `verify` | — | 185 aprovados |
| Dois E2E do Moodle | 2 | 2 aprovados |
| Suíte Playwright completa | 10 no GitHub Actions | 10 aprovados localmente |
| Linhas, JaCoCo unitário | 190/194 (97,94%) | 200/204 (98,04%) |
| Instruções, JaCoCo unitário | 919/929 (98,92%) | 948/958 (98,96%) |
| Branches, JaCoCo unitário | 137/154 (88,96%) | 137/154 (88,96%) |
| Mutantes mortos, PIT unitário | 92/94 (97,87%) | 85/87 (97,70%) |

O PIT registrou zero sobreviventes e dois mutantes sem cobertura. Ambos
removem uma chamada a `println` nos tratamentos de I/O de
`uploadStudyItem` e `modifyPractice`. A força dos testes foi de 100% entre
os mutantes cobertos. Os relatórios locais do
[JaCoCo](../sonarqube-analysis/moodle-controller-issues/after-fix/jacoco-moodle-unitario.xml)
e do [PIT](../sonarqube-analysis/moodle-controller-issues/after-fix/pit-moodle-unitario.xml)
estão separados das evidências oficiais do Sonar.

O `verify` padrão executou os 185 testes com zero falhas, erros ou
ignorados. A sessão inicial terminou após a geração do relatório JaCoCo,
antes de registrar o encerramento do Maven. O empacotamento foi retomado
separadamente com `verify -DskipTests`, usando a mesma árvore compilada.
No GitHub Actions, o `sh mvnw -B verify` completo de `6800240`
terminou com `BUILD SUCCESS` e os mesmos 185 aprovados.
Após a integração, o [CI Maven da master](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368402)
também terminou com `BUILD SUCCESS`, com 185 testes aprovados e zero
falhas, erros ou ignorados.

O Playwright usou o canal Chrome instalado em Windows, o servidor
empacotado na porta 8000, H2 em memória e uma cópia dos arquivos de
demonstração. A configuração temporária só selecionou o navegador.
Após os testes, o SHA-256 do arquivo original da Practice 2 na cópia
descartável coincidiu com o do arquivo do projeto.
O [workflow E2E da correção](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47552873417)
também passou com 10 testes, usando o Chromium padrão do grupo.
Após a inclusão do teste de confidencialidade, o
[workflow E2E da master](https://github.com/olvrayana/COS482-webapp-2/actions/runs/47685368212)
aprovou os 11 testes da suíte em `ec72ac6`.
