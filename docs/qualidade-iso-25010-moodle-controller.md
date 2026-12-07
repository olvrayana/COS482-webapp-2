# Avaliação de qualidade (ISO/IEC 25010:2023) — funcionalidades do Moodle

**Responsável:** Gabriella Lima.

## 1. Escopo e modelo

A avaliação abrange as funcionalidades da disciplina atendidas pelo
`MoodleController` no AMICOurses, da perspectiva de alunos e professores.
O escopo inclui a visualização da disciplina (`allCourses`), a adição e
exclusão de módulos (`moduleAction`), a publicação de materiais
(`uploadStudyItem`), o download de materiais e entregas (`getStudyItemFile`),
a edição e exclusão de itens de estudo (`modifyStudyItem`), a correção de
práticas (`updateCalificationPractice`) e a submissão e modificação de
entregas (`modifyPractice`). Os níveis se aplicam à qualidade esperada
desses fluxos do produto. A
[ISO/IEC 25010:2023](https://www.iso.org/standard/78176.html) fornece as
nove características de qualidade de produto. Conforme as orientações da
Aula 27, cada uma recebe um nível de exigência justificado pelo contexto, e
as duas de maior nível recebem requisitos verificáveis.

## 2. Escala ordinal

A escala do grupo expressa a **qualidade exigida para o produto**. A
avaliação da implementação atual aparece nas evidências de cada requisito.

| Nível | Critério de exigência |
| --- | --- |
| **N/A** | A característica fica fora do domínio ou do escopo operacional avaliado. Sua ausência não gera risco relevante nesse contexto. |
| **Baixo** | Desejável. Um desvio provoca incômodo pequeno e pode ser contornado sem comprometer o objetivo acadêmico ou os dados. |
| **Médio** | Importante para a operação cotidiana. Um desvio degrada a experiência ou aumenta o esforço, com possibilidade de recuperação sem perda de dados nem interrupção prolongada. |
| **Alto** | Essencial para o uso regular. Uma falha compromete um fluxo importante e pode causar retrabalho ou perda de confiança. |
| **Crítico** | Indispensável. Uma falha pode comprometer a integridade de avaliações, a proteção dos dados ou a realização de uma função central do produto. |

## 3. Características e níveis requeridos

| Característica | Nível | Justificativa no AMICOurses |
| --- | --- | --- |
| Adequação funcional | **Crítico** | A disciplina precisa exibir os módulos, materiais e práticas corretos. Alterações no conteúdo devem atingir apenas o item selecionado, e cada aluno deve recuperar seu arquivo e consultar sua nota na atividade correspondente. Um erro pode retirar material necessário a toda a turma ou comprometer uma avaliação. |
| Eficiência de desempenho | **Médio** | A turma pode abrir a disciplina, baixar materiais e enviar entregas simultaneamente. A lentidão atrasa a consulta e pode induzir o reenvio de um arquivo. A expectativa de resposta deve levar em conta a carga da turma e o tamanho dos anexos. |
| Compatibilidade | **Médio** | Na coexistência com outros serviços institucionais, o uso compartilhado de rede e armazenamento deve permitir que o Moodle continue disponibilizando materiais e recebendo entregas. Na interoperabilidade com os navegadores suportados, a troca de informações deve preservar o conteúdo dos arquivos e os dados exibidos da disciplina, das entregas e das notas. |
| Capacidade de interação | **Alto** | O aluno deve localizar materiais e práticas e reconhecer o resultado de cada envio. O professor precisa identificar o módulo, o item ou a entrega antes de editar, excluir ou corrigir. Uma indicação ambígua pode levar à exclusão do item errado ou à atribuição de nota à entrega errada. |
| Confiabilidade | **Alto** | Uma falha ao publicar um material não deve deixar um link para um arquivo indisponível. Na primeira entrega, o aluno deve poder tentar novamente, e a atividade deve continuar pendente até o arquivo estar disponível. No reenvio, a última versão confirmada deve permanecer recuperável se a tentativa falhar. |
| Segurança | **Crítico** | O acesso à disciplina e aos materiais depende do vínculo com o curso, e os arquivos entregues precisam de proteção adicional por proprietário e papel. Alterar módulos, publicar ou remover conteúdo e corrigir notas exige autorização na disciplina. Uma falha pode expor trabalhos ou alterar indevidamente o conteúdo e a avaliação da turma. |
| Manutenibilidade | **Alto** | Mudanças na organização da disciplina, no tratamento de arquivos ou nas permissões precisam ser verificáveis por fluxo. Por exemplo, uma mudança no download de materiais pode afetar também a recuperação das entregas, embora os dois fluxos tenham regras de acesso diferentes. |
| Flexibilidade | **Médio** | Ao mudar de ambiente de implantação ou de local de armazenamento, a instituição precisa preservar a organização dos módulos e a disponibilidade dos materiais e das entregas existentes. A capacidade exigida aqui é a adaptação à mudança de ambiente. A coexistência e a troca com outros produtos no ambiente em uso são tratadas em compatibilidade. |
| *Safety* | **N/A** | A visualização da disciplina, a gestão de conteúdo e a avaliação de práticas não controlam equipamentos nem processos com risco direto à integridade física ou ao ambiente. Os riscos identificados neste escopo são acadêmicos e informacionais. |

## 4. Requisitos verificáveis das características críticas

Os critérios abaixo são propostas para verificar a qualidade esperada.
A seção de evidências indica quais verificações já foram executadas.

Os cenários usam uma disciplina com pelo menos dois módulos, dois
itens ou atividades distinguíveis e entregas de dois alunos matriculados.
As verificações de acesso incluem também um aluno não matriculado, um
professor autorizado na disciplina, um professor sem essa autorização e
um visitante sem sessão. Cada operação compara a resposta e, quando
aplicável, o estado persistido com o resultado esperado.

| ID e subcaracterística | Qualidade esperada | Critério de aceitação |
| --- | --- | --- |
| AF-01 · Correção funcional | Materiais e entregas recuperados correspondem aos arquivos enviados e ao item selecionado. | Publicar um material no módulo selecionado e realizar a primeira entrega e um reenvio com arquivos distintos. Após cada operação, reabrir a disciplina, localizar o item ou a entrega correspondente e comparar byte a byte o download com o arquivo enviado naquela operação. |
| AF-02 · Correção funcional | O aluno consulta a nota atribuída pelo professor à sua atividade. | O professor autorizado salva uma nota válida e, em seguida, altera esse valor. Após cada salvamento, o aluno entra em uma sessão independente e vê, na atividade selecionada, exatamente o valor confirmado pelo professor. |
| AF-03 · Correção funcional | A página da disciplina reflete a gestão dos módulos e itens. Arquivos e notas permanecem vinculados ao aluno e à atividade corretos. | Reabrir a disciplina após adicionar e excluir um módulo vazio e após editar e excluir um item. Conferir que a lista contém os módulos e itens esperados, que a edição aparece no item selecionado e que a exclusão de uma prática remove suas entregas do cadastro. Conferir os vínculos do arquivo e da nota salvos em outra prática e verificar que os demais registros não foram afetados. |
| SEG-01 · Confidencialidade | A disciplina e seus arquivos são acessíveis conforme a matrícula, o papel e a autoria da entrega. | Usar uma sessão autorizada para confirmar a visualização da disciplina e o download dos materiais. Verificar que um usuário sem matrícula não recebe o conteúdo da disciplina nem os arquivos protegidos. Para uma mesma entrega, confirmar que o dono e o professor responsável recebem o arquivo e que outro aluno matriculado não recebe os bytes nem o cabeçalho de anexo. |
| SEG-02 · Integridade | A gestão de módulos e itens, a submissão e a correção respeitam as permissões da disciplina. | Confirmar que o professor autorizado pode gerir módulos e itens e atribuir ou modificar notas, e que o aluno matriculado pode enviar sua própria entrega editável. Repetir as operações docentes como aluno, visitante e professor sem autorização. Tentar também modificar a entrega de outro aluno. Nenhuma ação fora das permissões deve ser efetivada. |
| SEG-03 · Integridade | Operações não autorizadas preservam os dados existentes. | Antes e depois das tentativas de SEG-02, comparar o estado persistido dos recursos visados. Módulos, itens, arquivos, entregas, vínculos, notas e estados de apresentação e correção devem permanecer iguais. |

## 5. Evidências existentes e lacunas

Os cenários não contemplados representam possibilidades de ampliação futura da suíte de testes.

| Requisito | Evidência já obtida | Cenários não contemplados pelos testes atuais |
| --- | --- | --- |
| **AF-01** | A integração verifica a publicação no módulo correto e o download de material pelo aluno, com os mesmos bytes. Também verifica envio e download de uma entrega partindo de um registro preparado. O E2E da Practice 2 compara byte a byte o arquivo reenviado após recarregar a página. | Publicação e download de material pelo navegador e o fluxo completo de primeira entrega pela interface, desde a criação do registro inicial. |
| **AF-02** | A integração recarrega do banco a nota e o estado corrigido. No E2E da Practice 1, o professor altera a nota de 5,25 para 8,5 e o aluno vê 8,5 na atividade em uma sessão independente. | A publicação da primeira nota ao aluno pela interface. |
| **AF-03** | Os unitários verificam o modelo da disciplina, a adição e exclusão de módulos e a edição de item. A integração confirma a adição de módulo, a exclusão dos registros de uma prática e de suas entregas sem afetar a prática vizinha, e os vínculos no envio e na correção. | Verificar na interface a lista após excluir um módulo e editar um item. Conferir, em um cenário com várias entregas, a preservação dos arquivos, notas e vínculos das demais entregas. |
| **SEG-01** | Os unitários verificam acesso à página e ao material conforme a matrícula, restrição por proprietário e download da entrega pelo professor. A integração e o [teste de confidencialidade no navegador](testes-sistema-moodle-controller.md#confidencialidade-das-entregas) verificam o download pelo dono e a recusa ao outro aluno matriculado, com corpo vazio e nenhum cabeçalho de anexo. A asserção deixa livre o status HTTP. | Verificar no navegador a recusa de acesso à página e aos arquivos para um usuário sem matrícula e o download autorizado pelo professor. |
| **SEG-02 e SEG-03** | Os unitários exercitam recusas selecionadas para gestão de módulos, publicação, submissão e correção. A integração confirma operações docentes autorizadas e o envio pelo aluno. O E2E confirma o reenvio e a revisão autorizada de nota. | Executar a matriz completa de sessões não autorizadas com persistência real, incluindo edição ou exclusão de itens e tentativa de alterar entrega alheia. Conferir o estado exigido por SEG-03 após cada tentativa. |

Referências de execução:
[testes unitários](../AMICOServer/src/test/java/com/example/demo/controllers/MoodleControllerTest.java),
[relatório de integração](testes-integracao-moodle-controller.md) e
[relatório E2E](testes-sistema-moodle-controller.md).
