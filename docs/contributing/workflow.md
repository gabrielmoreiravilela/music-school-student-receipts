# Fluxo de Contribuição

> **Projeto:** Music School Student Receipts
> **Versão do documento:** 1.0
> **Milestone:** `MVP v1.0`
> **Última atualização:** 2026-12-04

## Sumário

1. [Visão geral e gestão de tarefas](#1-visão-geral-e-gestão-de-tarefas)
2. [Fases e modo de integração](#2-fases-e-modo-de-integração)
3. [Nomenclatura de branches (a partir da M1)](#3-nomenclatura-de-branches-a-partir-da-m1)
4. [Padrão de commits e referências (#NN)](#4-padrão-de-commits-e-referências-nn)
5. [Fluxo de Pull Requests, revisão e squash merge](#5-fluxo-de-pull-requests-revisão-e-squash-merge)
6. [Definição de Done](#6-definição-de-done)
7. [Rotina diária](#7-rotina-diária)
8. [Boas práticas e armadilhas comuns](#8-boas-práticas-e-armadilhas-comuns)
9. [Documentos relacionados](#9-documentos-relacionados)

---

## 1. Visão geral e gestão de tarefas

O projeto é mantido por uma única pessoa, em pequenos incrementos diários. O fluxo é propositalmente leve: o suficiente para manter rastreabilidade e qualidade, sem burocracia que trave o ritmo.

### 1.1 Como as tarefas são organizadas

| Elemento | Uso |
|---|---|
| **Issue** | Unidade de trabalho. Cada issue tem contexto, entregáveis e critérios de aceite. Criada a partir dos templates `Task`, `Feature`, `Bug` ou `Docs`. |
| **Milestone `MVP v1.0`** | Escopo fechado da primeira versão funcional. Todas as issues do MVP pertencem a ele. |
| **Project `Recibos - MVP`** | Quadro de acompanhamento, com os campos `Status`, `Priority`, `Phase`, `Size` e os nativos `Linked pull requests` e `Sub-issues progress`. |
| **Labels** | Classificam a issue por área (`area: frontend`, `area: backend`, `area: database`, `area: docs`, `area: devops`, `area: architecture`, `area: testing`) e por tipo (`type: feature`, `type: bug`, `type: technical-task`). |
| **Assignee** | A própria pessoa que mantém o projeto. |

### 1.2 Campos do Project

| Campo | Valores |
|---|---|
| `Status` | `Backlog` → `Ready` → `In progress` → `Done` |
| `Priority` | `P1 - High` (bloqueia o MVP), `P2 - Medium`, `P3 - Low` (opcional) |
| `Phase` | `M0 — Project Foundation`, `M1 — Database & Backend JDBC`, `M2 — Frontend & Receipt Print`, `M3 — Quality & Release` |
| `Size` | `S` (cerca de 20 a 30 minutos) e `M` (cerca de 45 a 60 minutos) |

### 1.3 Ciclo de vida de uma issue

```text
Backlog --> Ready --> In progress --> (PR aberto, só a partir da M1) --> Done
```

1. **Backlog:** issue criada, ainda não planejada.
2. **Ready:** é a próxima a ser executada (apenas as issues da fase atual e da seguinte ficam em `Ready`, para não gastar tempo mantendo o quadro).
3. **In progress:** trabalho iniciado, com a branch criada (M1 em diante).
4. **Done:** critérios de aceite atendidos e a mudança integrada na `main`. O fechamento por `Closes #NN` move o card automaticamente. Conferir se o `Status` do Project ficou `Done`.

---

## 2. Fases e modo de integração

A forma de integrar o trabalho depende da fase da issue.

| | `M0 — Project Foundation` | `M1`, `M2` e `M3` |
|---|---|---|
| **Natureza do trabalho** | Estrutura inicial do repositório, configuração e documentação | Código, banco, interface, testes e release |
| **Branch** | Direto na `main` | Branch dedicada criada a partir da `main` |
| **Pull Request** | Não | Sim, um por issue |
| **Forma de integração** | `git push origin main` | **Squash and merge** |
| **Referência da issue** | `Closes #NN` no corpo da mensagem de commit | `(#NN)` no título do commit/PR e `Closes #NN` no corpo do PR |
| **Mensagem final na `main`** | `docs: document test strategy (#10)` | `feat(alunos): add student DAO (#24)` |
| **CI** | Ainda não configurado até a issue #17 | Obrigatório (CI verde para mesclar) |

Observações:

- Na M0 não há código executável (apenas documentação e configuração), por isso não há o que revisar ou testar em PR, e o envio direto à `main` mantém o ritmo.
- A transição acontece na issue #18 (primeira da M1). A partir dela, **toda** mudança passa por branch e PR, inclusive as de documentação.
- Se uma issue da M0 for reaberta depois da M1 ter iniciado, ela segue o fluxo de PR.

---

## 3. Nomenclatura de branches (a partir da M1)

### 3.1 Padrão

```text
<tipo>/<número-da-issue>-<descrição-curta-em-kebab-case>
```

| Tipo | Quando usar | Exemplo |
|---|---|---|
| `feat/` | Funcionalidade nova (issues `[Feature]` e `[Task]` que adicionam código) | `feat/24-aluno-dao-insert-find` |
| `fix/` | Correção de bug (issues `[Bug]`) | `fix/51-recibo-numero-duplicado` |
| `docs/` | Documentação | `docs/18-api-contract` |
| `chore/` | Configuração, dependências, ferramentas e CI | `chore/17-ci-quality-gates` |
| `refactor/` | Reorganização de código sem mudar o comportamento | `refactor/33-extract-roteador` |
| `test/` | Apenas testes | `test/29-recibo-dao-queries` |

### 3.2 Regras

1. **Uma branch por issue.** O número da issue vai no nome, o que liga a branch ao quadro.
2. **Sempre criada a partir da `main` atualizada.**

   ```bash
   git switch main
   git pull origin main
   git switch -c feat/24-aluno-dao-insert-find
   ```

3. **Nomes curtos e descritivos:** minúsculas, palavras separadas por hífen, sem acentos, espaços ou caracteres especiais, em inglês (como os títulos das issues), com no máximo cerca de 50 caracteres.
4. **Vida curta.** Idealmente a branch existe por no máximo um ou dois dias. Issues grandes (`Size: M`) podem ser divididas em dois ou mais commits dentro da mesma branch.
5. **Sem trabalho direto na `main`** a partir da M1.
6. **Sincronização com a `main`:** se a `main` avançar durante o trabalho (por exemplo, um PR do Dependabot foi mesclado), atualizar a branch antes de abrir o PR.

   ```bash
   git fetch origin
   git rebase origin/main        # preferido: mantém o histórico linear
   # alternativa: git merge origin/main
   ```

   Se a branch já tiver sido publicada e houver rebase, atualizar com `git push --force-with-lease` (nunca `--force`).
7. **Não reaproveitar branch** de uma issue já concluída. Cada issue nova começa em uma branch nova a partir da `main`.

---

## 4. Padrão de commits e referências (#NN)

O projeto segue o [Conventional Commits](https://www.conventionalcommits.org/).

### 4.1 Estrutura

```text
<tipo>(<escopo opcional>): <descrição no imperativo, minúscula> (#NN)

<corpo opcional: o quê e por quê>

<rodapé opcional: Closes #NN>
```

### 4.2 Tipos permitidos

| Tipo | Uso | Exemplo |
|---|---|---|
| `feat` | Funcionalidade nova | `feat(alunos): add student DAO insert and find by id (#24)` |
| `fix` | Correção de bug | `fix(recibos): keep receipt number after rollback (#51)` |
| `docs` | Documentação | `docs: document API contract (#18)` |
| `chore` | Configuração, dependências, CI e manutenção | `chore: configure CI quality gates (#17)` |
| `refactor` | Mudança interna sem alterar o comportamento | `refactor(http): extract router (#33)` |
| `test` | Criação ou ajuste de testes | `test(dao): cover receipt cancellation (#30)` |
| `style` | Formatação sem mudança de lógica (espaços, ordem de imports) | `style(frontend): format print stylesheet (#46)` |

### 4.3 Escopos sugeridos

`alunos`, `recibos`, `backend`, `frontend`, `database`, `http`, `dao`, `controller`, `ci`. O escopo é opcional, mas recomendado quando ajuda a localizar a área (ADR-001, regra 7).

### 4.4 Regras de escrita

1. **Idioma:** inglês, como os títulos das issues. O corpo pode ser em português quando explicar uma decisão.
2. **Descrição no imperativo e em minúsculas:** `add`, `fix`, `configure`, não `added` nem `adds`.
3. **Sem ponto final** e com até cerca de 72 caracteres no título.
4. **Referência `(#NN)`:** número da issue entre parênteses ao final do título, **a partir da M1**. Na M0 o `Closes #NN` vai no corpo, e o `(#NN)` no título é opcional, mas recomendado para rastreabilidade.
5. **Um commit, uma ideia.** Não misturar, por exemplo, uma correção de bug com uma refatoração.
6. **A `main` sempre compila e passa nos testes** em qualquer commit mesclado.

### 4.5 Exemplos reais do projeto

```text
chore: initialize repository and base structure (#1)
chore: configure issue templates and pull request template (#2)
docs: document software requirements (#3)
docs: record ADR-004 SQLite database (#9)
docs: document test strategy (#10)
feat(database): create database schema (#21)
feat(config): implement JDBC connection (#22)
feat(alunos): add student DAO insert and find by id (#24)
feat(recibos): implement receipt issue with sequential number (#28)
feat(recibos): add receipt cancellation preserving record (#30)
fix(recibos): keep sequential number after failed insert (#52)
test(controller): cover inactive student receipt rule (#32)
feat(frontend): build formatted receipt view (#45)
feat(frontend): add print layout for receipts (#46)
```

### 4.6 Commits atômicos e uso do stage

Commits pequenos e focados são mais fáceis de revisar, reverter e entender. O **stage** (área de preparação) permite escolher exatamente o que entra em cada commit.

```bash
git status                                  # ver o que mudou
git add backend/src/main/java/br/com/recibos/dao/AlunoDAO.java    # adicionar arquivo específico
git add -p                                  # escolher trechos (hunks) de um arquivo
git diff --staged                           # conferir o que vai entrar
git commit -m "feat(alunos): add student DAO insert (#24)"
```

No VS Code, o painel **Source Control** permite o mesmo: clicar em **`+`** ao lado de um arquivo faz o *stage* dele, e é possível fazer *stage* de linhas ou trechos selecionados.

Boas práticas:

- **Evitar `git add .` e `git add -A`**: eles incluem arquivos que não deveriam entrar (`.env`, `.db`, arquivos temporários). Adicione por nome ou por pasta específica.
- Dividir a issue em commits que fazem sentido sozinhos: por exemplo, primeiro o DAO e depois os testes dele, ou primeiro o esquema e depois o código que o usa.
- Conferir `git diff --staged` antes de cada commit.
- Corrigir o último commit ainda não publicado com `git commit --amend`. Não reescrever histórico já publicado e compartilhado.
- Não commitar código quebrado, comentado sem motivo ou com `System.out.println` de depuração.

### 4.7 O que nunca deve ser commitado

- Arquivo `.env` com valores reais (somente o `.env.example`).
- Arquivos `.db`, `.db-wal`, `.db-shm` e `.db-journal`.
- Pasta `target/`, arquivos `.class`, `.jar` gerados, arquivos de IDE (`.idea/`) e temporários.
- Credenciais, tokens e dados pessoais reais de alunos.

---

## 5. Fluxo de Pull Requests, revisão e squash merge

Vale para todas as issues a partir da M1.

### 5.1 Passo a passo

```text
1. Issue em "Ready"   2. Branch a partir da main   3. Commits atômicos
        |                       |                          |
        v                       v                          v
4. Push da branch --> 5. Abrir PR --> 6. Auto-revisão --> 7. CI verde
                                                              |
                                                              v
        10. Issue "Done" <-- 9. Limpar branches <-- 8. Squash and merge
```

**1. Iniciar a issue.** Mover o card para `In progress` e atualizar a `main` local (`git switch main && git pull origin main`).

**2. Criar a branch** conforme a seção 3.

**3. Desenvolver em commits atômicos**, seguindo a seção 4. Para back-end, rodar `mvn -B verify` (em `backend/`) antes de publicar.

**4. Publicar a branch.**

```bash
git push -u origin feat/24-aluno-dao-insert-find
```

**5. Abrir o Pull Request** no GitHub:

| Campo | Preenchimento |
|---|---|
| **Título** | No padrão de commit, com a referência: `feat(alunos): add student DAO insert and find by id (#24)`. Como o merge é por squash, o título do PR **vira a mensagem do commit na `main`**. |
| **Resumo** | O que o PR muda, em uma ou duas frases. |
| **`Closes #NN`** | No corpo do PR, para vincular e fechar a issue automaticamente ao mesclar. |
| **Alterações** | Lista dos arquivos ou camadas alterados. |
| **Como testar** | Passos objetivos (comandos `mvn`, `curl` ou telas). |
| **Checklist** | Itens do `pull_request_template.md` marcados. |
| **Labels, milestone e Project** | Mesmas labels da issue, milestone `MVP v1.0` e o card do Project vinculado. |
| **Assignee** | A própria pessoa. |

Dica: ao colocar `Closes #NN` no corpo do PR, a issue aparece em **Linked pull requests** no Project.

**6. Auto-revisão do diff.** Antes de mesclar, abrir a aba **Files changed** e ler o diff como se fosse de outra pessoa:

- [ ] Só os arquivos esperados foram alterados (sem `.env`, `.db`, `target/`).
- [ ] Não restaram código de depuração, comentários soltos e `TODO` sem issue.
- [ ] SQL apenas com `PreparedStatement`, sem concatenação de valores.
- [ ] Nenhum `DELETE FROM recibo` foi introduzido.
- [ ] Nenhum `double` ou `float` representa dinheiro.
- [ ] Dados digitados pelo usuário são inseridos no DOM com `textContent`.
- [ ] A documentação em `docs/` foi atualizada, se necessário.

**7. Verificar os critérios de aceite e o CI.**

- Conferir um a um os critérios de aceite da issue e marcá-los.
- Aguardar o **CI verde** (`ci.yml` e `quality-gates.yml`). Sem CI verde não há merge.
- Para front-end, executar os cenários manuais correspondentes de `docs/testing/test-strategy.md`.

**8. Mesclar com Squash and merge.** No botão de merge, escolher **obrigatoriamente "Squash and merge"**.

| Regra | Detalhe |
|---|---|
| Forma de merge | Apenas **Squash and merge**. Não usar "Create a merge commit" nem "Rebase and merge". |
| Mensagem do commit | Título no padrão `<tipo>(<escopo>): <descrição> (#NN)`, sem duplicar o `(#PR)` que o GitHub acrescenta. Corpo curto ou vazio. |
| Resultado | **Um único commit por issue** na `main`, com histórico linear e legível. |

> **Sobre a numeração entre parênteses:** o número `(#NN)` do título é o da **issue**. Se o GitHub acrescentar o número do PR ao final, a referência fica duplicada. Edite a mensagem no campo de commit do squash para manter apenas uma referência, ou mantenha o padrão do seu repositório de referência (`(#PR)`), desde que o corpo tenha `Closes #NN`. O importante é que toda mensagem na `main` remeta a uma issue ou PR rastreável.

Recomendação: configurar o repositório em **Settings → General → Pull Requests** para permitir apenas *Squash merging* (desmarcando as outras duas opções) e usar "Pull request title and description" como mensagem padrão do squash.

**9. Limpar as branches.**

```bash
# remota: marcar "Automatically delete head branches" nas configurações do repositório,
# ou clicar em "Delete branch" após o merge

# local:
git switch main
git pull origin main
git branch -d feat/24-aluno-dao-insert-find
git fetch --prune
```

**10. Encerrar a issue.**

- A issue deve ter sido fechada automaticamente por `Closes #NN`.
- Marcar os critérios de aceite na issue.
- Conferir que o card está em `Done` no Project `Recibos - MVP`. Se não estiver, movê-lo manualmente.

### 5.2 Pull requests do Dependabot

- Chegam sozinhos, com labels `dependencies` e `github_actions` (ou `java`).
- Mesclar **somente com o CI verde**.
- Para dependências com mudança de versão maior (por exemplo, `sqlite-jdbc`, `gson`, JUnit), ler as notas de lançamento e rodar `mvn -B verify` localmente antes de mesclar.
- Usar também **Squash and merge**.

### 5.3 Correções após o merge

- Se um problema for encontrado depois do merge, abrir uma issue `[Bug]` e corrigir com uma nova branch `fix/`. Não reescrever a `main`.
- Se um merge quebrar a `main` (CI vermelho), a prioridade é corrigir ou reverter com `git revert` em um novo PR.

---

## 6. Definição de Done

Uma issue está `Done` quando **todos** os itens abaixo são verdadeiros:

- [ ] Todos os critérios de aceite da issue estão marcados.
- [ ] Mudança integrada na `main` (M0: commit direto. M1 em diante: PR com squash merge).
- [ ] CI verde (M1 em diante) e `mvn -B verify` passando para mudanças de back-end.
- [ ] Testes automatizados criados ou ajustados no back-end, e cenários manuais executados no front-end, conforme `docs/testing/test-strategy.md`.
- [ ] Documentação em `docs/` atualizada, se houve mudança de requisito, contrato ou decisão técnica.
- [ ] Issue fechada (por `Closes #NN`) e card em `Done` no Project.
- [ ] Branch remota e local apagadas (M1 em diante).

---

## 7. Rotina diária

Regra de ritmo: **uma issue por dia**, dividida em dois ou mais commits. Issues `Size: M` podem ser quebradas em dois commits no mesmo dia ou, se necessário, em dois dias.

```text
1. Escolher a próxima issue em "Ready" e mover para "In progress"
2. Atualizar a main e criar a branch (M1 em diante)
3. Implementar em pequenos commits atômicos
4. Rodar os testes (mvn -B verify) e a verificação manual aplicável
5. Abrir o PR, fazer a auto-revisão e mesclar com squash
6. Limpar a branch e conferir o card em "Done"
7. Deixar a próxima issue em "Ready"
```

Dia sem tempo: registrar o progresso com um commit mínimo útil (por exemplo, ajuste de documentação ou marcação de critérios de aceite já cumpridos) ou apenas atualizar o checklist da issue. Evitar commits vazios criados só para manter a sequência de contribuições.

Para não gastar tempo mantendo o quadro, criar no GitHub apenas as issues da fase atual e da seguinte.

---

## 8. Boas práticas e armadilhas comuns

| Situação | Boa prática |
|---|---|
| Mistura de assuntos na mesma mudança | Separar em commits, ou em PRs, por issue |
| Esqueceu o `Closes #NN` | Editar o corpo do PR antes do merge. Se já foi mesclado, fechar a issue manualmente |
| Branch muito desatualizada | `git fetch` e `git rebase origin/main`, e resolver conflitos antes do PR |
| Conflito de merge | Resolver localmente, rodar `mvn -B verify` e só depois publicar |
| Commit com arquivo indevido (`.db`, `.env`) | Remover do índice (`git rm --cached`), corrigir o `.gitignore`. Se for segredo, **trocá-lo** (apagar do histórico não basta) |
| Mensagem de commit ruim, ainda não publicada | `git commit --amend` |
| Dúvida sobre o tipo do commit | `feat` se muda o comportamento visível, `fix` se corrige defeito, `chore` se é configuração, `docs` se é só documentação |
| Mudança afeta SQL e código Java | Alterar `database/schema.sql` e os DAOs no mesmo PR (ADR-001, regra 4) |

---

## 9. Documentos relacionados

- Requisitos, escopo e modelo de dados: `docs/requirements/software-requirements.md`.
- Arquitetura e regras de dependência entre camadas: `docs/architecture/architecture.md`.
- Estratégia de testes e definição de pronto: `docs/testing/test-strategy.md`.
- Decisão sobre o monorepo e convenções de commit por escopo: `docs/decisions/ADR-001-monorepo.md`.
- Modelo de PR: `.github/pull_request_template.md`.
- Templates de issue: `.github/ISSUE_TEMPLATE/`.