# Medidas dos Atributos de Qualidade (ISO/IEC 25010) — AMICOurses / `UserService`

Este documento apresenta a definição dos **níveis alvo (requeridos)** para as características de qualidade de produto do sistema **AMICOurses**, com atenção especial aos fluxos de gestão de identidade, cadastro, perfil, autenticação e exclusão de contas suportados por `UserService`.

> **Princípio de avaliação:** conforme a norma ISO/IEC 25010, os níveis abaixo descrevem **como o sistema *deve* ser** com base no domínio educacional e nos riscos do produto — e **não** o estado atual da implementação.

---

## 1. Contextualização do Modelo (ISO/IEC 25010:2011 vs. ISO/IEC 25010:2023)

A edição **ISO/IEC 25010:2023** revisou o modelo de qualidade de produto de 2011 (8 características) para **9 características**:

- **Usabilidade** (2011) foi renomeada e ampliada para **Capacidade de Interação (*Interaction Capability*)** (2023).
- **Portabilidade** (2011) foi renomeada para **Flexibilidade (*Flexibility*)** (2023).
- **Confiabilidade (*Reliability*)** passou a incorporar a subcaracterística **Ausência de Falhas (*Faultlessness*)** em substituição à antiga denominação *Maturidade*.
- Foi adicionada a 9ª característica **Segurança Operacional (*Safety*)**, voltada à prevenção de danos físicos, financeiros ou ambientais severos.

A avaliação a seguir contempla todas as **9 características do modelo ISO/IEC 25010:2023**, indicando explicitamente o mapeamento para a edição de 2011 quando há mudança de nomenclatura.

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
| 1 | **Adequação Funcional** (*Functional Suitability*) | **Crítico** | O sistema deve executar corretamente cadastro de contas, controle de unicidade de username/e-mail, atualização validada de perfis, inscrição em cursos, submissão/correção de práticas e emissão de certificados. Se falhar, alunos ficam impedidos de se cadastrar ou perdem entregas e certificados acadêmicos, invalidando o propósito da plataforma. | Taxa de completude funcional (requisitos implementados / especificados >= 98%); taxa de correção funcional em testes de aceitação (100% dos fluxos críticos passando); 0 defeitos severos abertos em regras de cadastro/avaliação. |
| 2 | **Segurança** (*Security*) | **Crítico** | O AMICOurses armazena credenciais (senhas), dados pessoais de alunos/professores (e-mail, endereço, telefone) e notas acadêmicas, além de possuir papéis distintos (`ROLE_USER`, `ROLE_ADMIN`, professor vs. aluno). Falhas em confidencialidade, integridade ou controle de acesso permitem invasão de contas, alteração indevida de notas/perfis ou exclusão não autorizada de usuários (`DELETE /api/users/*`), com risco legal (LGPD) e acadêmico severo. | 100% das senhas armazenadas com hash criptográfico forte (BCrypt); 100% das rotas administrativas e de mutação protegidas por RBAC/autenticação (0 acessos indevidos com HTTP 200); taxa de bloqueio de acesso não autorizado = 100% (401/403). |
| 3 | **Confiabilidade** (*Reliability*, incl. *Faultlessness*) | **Alto** | Durante períodos de matrícula, aulas e entregas de práticas, o sistema deve operar sem falhas inesperadas (ex.: `NullPointerException`, erro HTTP 500 em entidades inexistentes ou inconsistência ao excluir usuário com cursos/práticas vinculados). Falhas comprometem prazos acadêmicos e corrompem vínculos no banco de dados. | Disponibilidade alvo >= 99,0% no período letivo; taxa de respostas HTTP 5xx < 0,1% das requisições; MTBF elevado e integridade referencial de 100% em operações de exclusão/atualização de contas. |
| 4 | **Capacidade de Interação** (*Interaction Capability* / 2011: *Usabilidade*) | **Alto** | A plataforma atende alunos e professores com níveis variados de familiaridade técnica. Formulários de cadastro (`/signup`), login (`/login`), perfil e envio de práticas devem fornecer mensagens de erro claras, feedbacks imediatos e proteção contra erros de entrada (ex.: limites de caracteres e confirmação de senha). Uma interface confusa eleva a taxa de abandono e sobrecarga de suporte. | Taxa de conclusão sem assistência nos fluxos de cadastro e inscrição >= 95%; 100% dos erros de validação exibindo mensagem compreensível ao usuário; conformidade mínima WCAG 2.1 nível A/AA nos formulários principais. |
| 5 | **Manutenibilidade** (*Maintainability*) | **Alto** | Como plataforma acadêmica em evolução contínua (múltiplos módulos: `UserService`, controllers MVC/REST, Moodle, cursos e segurança), o código deve ser modular, testável e livre de duplicações ou alta complexidade ciclomática não controlada (como `updateUser` com CC = 28). Baixa manutenibilidade eleva o risco de regressões a cada correção e encarece novas funcionalidades. | Cobertura estrutural todas-arestas >= 80% nas classes críticas; escore de mutação (PIT) >= 80%; dívida técnica controlada no SonarQube (0 bugs/vulnerabilidades críticas; complexidade por método idealmente <= 15 em código novo). |
| 6 | **Eficiência de Desempenho** (*Performance Efficiency*) | **Médio** | O sistema deve atender simultaneamente turmas de alunos consultando materiais, perfis e enviando entregas sem degradação perceptível. Como não é um sistema de tempo real estrito, picos moderados são toleráveis, mas lentidão excessiva no login, listagem de cursos ou carregamento de imagens/PDFs prejudica a experiência em sala de aula. | Tempo de resposta p95 <= 1.000 ms para endpoints REST e páginas HTML principais (SLA máximo <= 2.000 ms em testes de sistema); uso controlado de memória/conexões sob carga simultânea de turma (ex.: 50–100 usuários concorrentes). |
| 7 | **Compatibilidade** (*Compatibility*) | **Médio** | O AMICOurses precisa funcionar de forma consistente nos principais navegadores modernos (Chrome, Firefox, Edge), oferecer interoperabilidade correta entre a API REST JSON (`/api/**`) e clientes web/Angular, e lidar corretamente com anexos padrão (JPEG, PDF, documentos de práticas). Incompatibilidades impedem que parte dos estudantes acesse o ambiente ou visualize certificados. | 100% dos testes E2E passando em Chromium (e compatibilidade validada em navegadores modernos); aderência aos contratos HTTP/JSON (`Content-Type`, códigos de status e `@JsonView`); abertura válida de 100% dos PDFs gerados. |
| 8 | **Flexibilidade** (*Flexibility* / 2011: *Portabilidade*) | **Médio** | A aplicação deve poder ser empacotada e implantada facilmente em diferentes ambientes (desenvolvimento local com H2, CI/CD Linux no GitHub Actions e containers Docker com MySQL em produção) sem acoplamento rígido a sistema operacional ou caminhos locais fixos. Baixa flexibilidade atrasa implantações e dificulta replicar o ambiente entre desenvolvedores e servidores institucionais. | Build e testes reproduzíveis via Maven Wrapper (`mvnw`) em Windows e Linux sem ajustes manuais; tempo de subida em container Docker <= 60 s; 100% das configurações de ambiente externalizáveis via propriedades/variáveis. |
| 9 | **Segurança Operacional** (*Safety* — novo em 2023) | **Não Aplicável (N/A)** | O AMICOurses é uma aplicação web puramente educacional, sem controle de dispositivos físicos, processos industriais, sistemas médicos ou transações financeiras de alto risco. Eventuais falhas do software não oferecem risco direto à integridade física humana, ao meio ambiente ou a patrimônio crítico. *(Caso no futuro passe a processar pagamentos de mensalidades, este atributo deve ser reavaliado para Médio/Alto.)* | Não se aplica no escopo educacional atual (reavaliação obrigatória caso sejam incorporados módulos financeiros ou críticos à vida). |

---

## 4. Priorização Resumida para Verificação no `UserService`

A definição acima orienta diretamente a estratégia de testes aplicada à Entrega 2:

1. **Adequação Funcional (Crítico)** → verificada nos testes unitários de especificação (`UserServiceTest`), integração (`UserServiceIntegrationTest`) e E2E funcional (`cadastro-perfil-usuario.spec.ts`).
2. **Segurança (Crítico)** → verificada via validação de hash BCrypt nos testes unitários, autenticação/autorização HTTP Basic e RBAC (`401`/`403`) em `UserServiceIntegrationTest` e no teste de sistema não funcional em Playwright.
3. **Confiabilidade e Manutenibilidade (Alto)** → verificadas por cobertura todas-arestas (100% em `UserService`), teste de mutação com PIT (96% em `UserService`), isolamento de sistema de arquivos/banco e validação real de integridade referencial em `deleteUser`.
4. **Eficiência de Desempenho (Médio)** → verificada por asserção de latência (<= 2.000 ms) no teste de sistema não funcional opcional.
