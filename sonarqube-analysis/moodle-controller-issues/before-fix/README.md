# MoodleController antes das correções

Consulta de 5 de dezembro de 2026 ao projeto público AMICOServer no
SonarQube Cloud, chave `qualidade-software-grupo3_cos482-webapp-2`.

- [Issues do MoodleController na master](issues-moodle-master.json) e
  [histórico de análises da master](analises-master.json). A análise de
  referência é a revisão `2b9c56f`, de 4 de dezembro de 2026 às 22h40
  (Brasília). O arquivo Java dessa revisão tem o mesmo blob Git da branch
  `testes-moodle` no commit E2E `392fa9e`.
- [Branches do projeto](branches.json) e
  [consulta da branch testes-moodle](issues-moodle-testes-moodle.json).
  A tarefa de processamento do Sonar identificou a branch como `SHORT`.
  O componente do arquivo não está disponível nas métricas dessa branch,
  e a API retornou uma lista vazia para o arquivo. A referência de
  código completo vem da master.

## Contagem de referência

| Regra | Ocorrências abertas | Linhas | Impacto no Sonar |
| --- | ---: | --- | --- |
| `java:S6813` | 9 | 48, 50, 52, 54, 56, 60, 62, 64, 67 | Confiabilidade e manutenibilidade, média |
| `java:S3752` | 3 | 70, 167, 224 | Segurança, baixa |
| `java:S2095` | 2 | 262, 280 | Confiabilidade, bloqueadora |

A comparação posterior deve registrar revisão, branch, perfil Java e
filtro do arquivo. Capture a lista de ocorrências e o resultado de cada
regra trabalhada, mantendo a referência inicial junto das evidências.
