# Requisitos de Software

> **Projeto:** Music School Student Receipts
> **Versão do documento:** 1.1
> **Milestone:** `MVP v1.0`
> **Última atualização:** 2026-12-02

## Sumário

1. [Objetivo do sistema](#1-objetivo-do-sistema)
2. [Escopo do MVP v1.0](#2-escopo-do-mvp-v10)
3. [Fora de escopo](#3-fora-de-escopo)
4. [Requisitos funcionais](#4-requisitos-funcionais)
5. [Requisitos não funcionais](#5-requisitos-não-funcionais)
6. [Rastreabilidade](#6-rastreabilidade)
7. [Modelo de dados e mapeamento para Java](#7-modelo-de-dados-e-mapeamento-para-java)
8. [Glossário](#8-glossário)
9. [Documentos relacionados](#9-documentos-relacionados)

---

## 1. Objetivo do sistema

O sistema apoia a rotina diária da secretaria de uma escola de música em duas frentes:

1. **Gestão de alunos:** cadastrar, consultar, buscar, editar, inativar e reativar alunos, mantendo uma base única e atualizada.
2. **Emissão de recibos numerados:** emitir recibos vinculados a um aluno, com numeração sequencial única gerada automaticamente, valor, referência e data de emissão. O recibo pode ser consultado, visualizado em layout formatado e impresso em folha A4.

Recibos emitidos **nunca são excluídos fisicamente**. Quando um recibo precisa ser invalidado, ele é **cancelado**: o registro, o número e o valor originais permanecem no banco, e apenas o status muda para `CANCELADO`. Assim a numeração e o histórico ficam íntegros.

O sistema permite consultar o valor de cada recibo emitido e o total emitido, mas **não é um sistema de controle financeiro** (ver seção 3).

### Usuários previstos

| Perfil | Uso principal |
|---|---|
| Secretaria | Cadastrar alunos, emitir, imprimir e cancelar recibos |
| Professor / gestor | Consultar alunos, recibos e totais emitidos |

O MVP é de uso local e **não** possui autenticação nem controle de perfis.

---

## 2. Escopo do MVP v1.0

Está **dentro do escopo** do `MVP v1.0`:

- Cadastro de alunos, com edição, inativação e reativação (sem exclusão física).
- Listagem de alunos com busca por nome e filtro por status (ativo/inativo).
- Consulta dos detalhes de um aluno.
- Emissão de recibo vinculado a um aluno ativo, com número sequencial único, valor, referência e data.
- Listagem de recibos com número, aluno, valor, data e status, com filtros por aluno e status.
- Visualização do recibo em layout formatado.
- Impressão do recibo em folha A4 (`@media print` / `window.print()`).
- Cancelamento lógico de recibos, preservando o histórico no banco.
- Resumo da quantidade e do total em valor dos recibos emitidos.

### Premissas técnicas do MVP

| Item | Definição |
|---|---|
| Front-end | HTML5, CSS3 e JavaScript puro, com `fetch` e JSON |
| Back-end | Java 17, Maven, JDBC, `HttpServer` do JDK e Gson |
| Banco de dados | SQLite (arquivo local) |
| Valores monetários | Inteiro em centavos no banco e no back-end; formatação `R$` apenas na exibição |
| Execução | Local, em uma única máquina |

---

## 3. Fora de escopo

Os itens abaixo **não** fazem parte do `MVP v1.0`:

- Módulo financeiro completo de fluxo de caixa.
- Contas a pagar e a receber.
- Controle de pagamentos, baixas, conciliação, inadimplência e parcelamento.
- Integração com gateway de pagamento ou Pix.
- Emissão de nota fiscal eletrônica (NFS-e/NFC-e).
- Controle de agenda, turmas, aulas e frequência.
- Autenticação multiusuário, perfis de acesso e trilha de auditoria por usuário.
- Exclusão física de recibos.
- Envio de recibo por e-mail ou mensageria.
- Publicação em servidor remoto (deploy em nuvem).

---

## 4. Requisitos funcionais

### 4.1 Gestão de alunos

#### RF01 — Cadastrar aluno

- **Descrição:** o sistema deve permitir cadastrar um novo aluno.
- **Regras de negócio:**
  - O nome é obrigatório, sem espaços nas extremidades (trim) e com no máximo 120 caracteres.
  - E-mail, telefone, CPF e data de nascimento são opcionais.
  - Quando informado, o e-mail deve ter formato válido.
  - Quando informado, o CPF deve ter 11 dígitos e não pode repetir o de outro aluno.
  - Todo aluno novo nasce com status **ativo**.
  - Dados inválidos são rejeitados com mensagem clara e sem gravar no banco.

#### RF02 — Listar, buscar e filtrar alunos

- **Descrição:** o sistema deve listar os alunos cadastrados, com busca por nome e filtro por status.
- **Regras de negócio:**
  - A busca por nome é parcial e não diferencia maiúsculas de minúsculas.
  - O filtro de status aceita `Ativos`, `Inativos` e `Todos`.
  - A busca e o filtro podem ser combinados.
  - A listagem é ordenada por nome.
  - Quando não há resultados, o sistema exibe a mensagem "nenhum aluno encontrado" (lista vazia, nunca erro).

#### RF03 — Consultar detalhes do aluno

- **Descrição:** o sistema deve permitir consultar todos os dados de um aluno a partir do seu identificador.
- **Regras de negócio:**
  - Identificador inexistente resulta em resposta "não encontrado" (HTTP 404 na API), sem exceção não tratada.
  - Alunos inativos também podem ser consultados.

#### RF04 — Editar aluno

- **Descrição:** o sistema deve permitir alterar os dados de um aluno existente.
- **Regras de negócio:**
  - As mesmas validações do RF01 se aplicam.
  - A data de última atualização é atualizada a cada edição.
  - Editar um aluno **não altera** recibos já emitidos: o nome gravado no recibo na emissão é preservado.
  - Editar um identificador inexistente resulta em "não encontrado".

#### RF05 — Inativar e reativar aluno

- **Descrição:** o sistema deve permitir inativar e reativar um aluno, sem exclusão física.
- **Regras de negócio:**
  - Inativar muda o status para inativo e mantém a linha no banco, com todo o histórico de recibos.
  - Aluno inativo não aparece entre as opções de emissão de recibo.
  - Aluno inativo pode ser reativado a qualquer momento.
  - A exclusão física de aluno não existe no sistema.
  - A interface pede confirmação antes de inativar.

### 4.2 Gestão de recibos

#### RF06 — Emitir recibo vinculado a aluno ativo

- **Descrição:** o sistema deve permitir emitir um recibo para um aluno ativo, informando valor, referência e data de emissão.
- **Regras de negócio:**
  - O aluno deve existir e estar ativo. Aluno inexistente resulta em "não encontrado", e aluno inativo resulta em conflito (HTTP 409).
  - O valor deve ser maior que zero e no máximo R$ 999.999.999,99 (99.999.999.999 centavos). Ele é informado em reais na tela e convertido para centavos antes do envio.
  - A referência é obrigatória, por exemplo "Mensalidade 12/2026".
  - A data de emissão é opcional na requisição e, se omitida, assume a data atual.
  - O status inicial é `EMITIDO`.
  - O nome do aluno é copiado para o recibo no momento da emissão, como registro histórico imutável.
  - Após a emissão, o usuário é direcionado à visualização do recibo.

#### RF07 — Gerar numeração sequencial única

- **Descrição:** o sistema deve atribuir automaticamente a cada recibo um número sequencial único.
- **Regras de negócio:**
  - O número é gerado pelo back-end no momento da emissão (o usuário não o informa).
  - O número é `maior número existente + 1`, calculado na mesma transação do `INSERT`; o primeiro recibo recebe o número 1.
  - Números nunca são reutilizados nem renumerados, inclusive quando o recibo é cancelado.
  - Se a emissão falhar, a transação sofre rollback e nenhum número é consumido.
  - Uma restrição `UNIQUE` no banco garante a unicidade mesmo em caso de concorrência.
  - O número é exibido com zeros à esquerda (por exemplo, `000123`).

#### RF08 — Listar recibos com valor e status

- **Descrição:** o sistema deve listar os recibos emitidos, exibindo o valor e o status de cada um.
- **Regras de negócio:**
  - Colunas mínimas: número, data de emissão, aluno, referência, valor (`R$`) e status.
  - Filtros por aluno e por status (`EMITIDO` / `CANCELADO`).
  - Ordenação por número, do maior para o menor.
  - Recibos cancelados **permanecem na lista** e são identificados visualmente (badge distinto).

#### RF09 — Consultar recibo individual formatado

- **Descrição:** o sistema deve exibir um recibo em layout formatado, a partir do seu identificador.
- **Regras de negócio:**
  - O layout mostra: título "RECIBO Nº" com o número, nome do aluno, valor em `R$`, referência, data de emissão e espaço para assinatura.
  - Recibo `CANCELADO` exibe a marca "CANCELADO" de forma destacada, além do motivo e da data do cancelamento.
  - Identificador inexistente exibe a mensagem "recibo não encontrado".

#### RF10 — Imprimir recibo em layout A4

- **Descrição:** o sistema deve permitir imprimir o recibo em folha A4.
- **Regras de negócio:**
  - A impressão é acionada por botão "Imprimir", que chama `window.print()`.
  - Na impressão ficam ocultos menu, botões e demais elementos de navegação.
  - O recibo cabe em uma única página A4, com margens adequadas.
  - Recibos cancelados são impressos com a marca "CANCELADO".

#### RF11 — Cancelar recibo mantendo o registro

- **Descrição:** o sistema deve permitir cancelar um recibo emitido sem apagá-lo.
- **Regras de negócio:**
  - Somente recibos com status `EMITIDO` podem ser cancelados. Cancelar um recibo já cancelado resulta em conflito (HTTP 409).
  - O motivo do cancelamento é obrigatório.
  - O cancelamento altera o status para `CANCELADO` e registra o motivo e a data/hora do cancelamento.
  - Número, aluno, valor, referência e data de emissão permanecem inalterados.
  - Não existe operação de exclusão de recibo na API nem na interface.
  - Um recibo cancelado não pode ser reativado.

#### RF12 — Exibir resumo e total de recibos emitidos

- **Descrição:** o sistema deve exibir a quantidade e o valor total dos recibos emitidos.
- **Regras de negócio:**
  - O resumo contém: quantidade de recibos `EMITIDO`, valor total dos recibos `EMITIDO` e quantidade de recibos `CANCELADO`.
  - Recibos cancelados **não entram** na soma do valor total.
  - O resumo respeita o filtro por aluno quando aplicado.
  - Sem recibos, o resumo exibe zeros (nunca erro).
  - O total é um dado informativo e **não** representa recebimento ou caixa.

---

## 5. Requisitos não funcionais

| ID | Categoria | Requisito | Critério verificável |
|---|---|---|---|
| **RNF01** | Integridade e persistência de dados | Os dados são persistidos em SQLite com integridade referencial. Recibos são imutáveis após emitidos, exceto pelos campos de cancelamento. | (a) `PRAGMA foreign_keys=ON` ativo em toda conexão. (b) `DELETE` de aluno com recibos é rejeitado pelo banco (`ON DELETE RESTRICT`). (c) `INSERT` com status fora de `EMITIDO`/`CANCELADO` é rejeitado por `CHECK`. (d) Não existe `DELETE FROM recibo` no código nem rota `DELETE` de recibo (a API responde 405). (e) Após o cancelamento, número, valor e aluno do recibo permanecem idênticos aos da emissão. |
| **RNF02** | Precisão monetária | Valores são armazenados e processados em centavos (inteiro). A formatação em reais ocorre somente na exibição. | (a) Coluna `valor_centavos` do tipo `INTEGER` e campo `long` no `Model`. (b) Nenhum `double`/`float` representa dinheiro no back-end. (c) `formatarCentavos(123456)` retorna `R$ 1.234,56`. (d) `paraCentavos("1.234,56")` retorna `123456` e `paraCentavos("0,5")` retorna `50`. (e) Valores com mais de 2 casas decimais, negativos ou vazios são rejeitados. |
| **RNF03** | Stack e portabilidade | O sistema roda localmente com Java 17, SQLite embarcado e front-end em HTML/CSS/JS puro, sem servidor de banco e sem frameworks pesados. | (a) `mvn -B verify` em `backend/` com JDK 17 conclui sem erro. (b) O banco é criado automaticamente na primeira execução. (c) O front-end abre no navegador sem etapa de build. (d) O `README.md` permite que outra pessoa execute o sistema sem instalar servidor de banco de dados. |
| **RNF04** | Usabilidade e layout de impressão | A interface é simples e objetiva para uso da secretaria. O recibo possui CSS `@media print` otimizado para A4. | (a) Cadastrar um aluno e emitir um recibo exige no máximo 2 telas cada. (b) Ações destrutivas ou irreversíveis (inativar, cancelar) pedem confirmação. (c) Na pré-visualização de impressão aparece apenas o recibo, sem menu ou botões. (d) `@page { size: A4 }` definido e o recibo cabe em 1 página. |
| **RNF05** | Validação e tratamento de erros | Entradas são validadas no front-end e no back-end. A API responde em JSON, com status HTTP coerentes e mensagens claras. | (a) Erros seguem o formato `{"erro": "mensagem"}`. (b) Entrada inválida retorna 400, inexistente retorna 404, método não permitido retorna 405, conflito de regra retorna 409 e falha interna retorna 500. (c) Erros 500 não expõem stack trace nem detalhes de SQL ao cliente (o detalhe fica só no log do servidor). (d) Com o back-end desligado, o front-end exibe mensagem amigável. (e) Todo SQL usa `PreparedStatement`, sem concatenação de valores. |
| **RNF06** | Desempenho e resposta local | Operações de listagem, busca e emissão respondem rapidamente em ambiente local. | Em máquina local comum, com até 1.000 alunos e 5.000 recibos: (a) listagens e buscas respondem em até 1 segundo. (b) a emissão de recibo (incluindo a geração do número) responde em até 500 ms. (c) as listagens usam índices em `aluno(nome)`, `recibo(aluno_id)` e `recibo(status)`. |
| **RNF07** | Manutenibilidade e testabilidade | O back-end é organizado em camadas separadas (`model`, `dao`, `controller`, `http`) e possui testes automatizados e um plano de testes manuais. | (a) SQL existe apenas nas classes `dao`; regras de negócio apenas em `controller`; os handlers `http` só traduzem requisição/resposta. (b) Existem testes automatizados (JUnit) para `dao` e `controller`, executados em `mvn -B verify`. (c) Os testes de DAO usam arquivo SQLite temporário. (d) O plano de testes manuais em `docs/testing/test-strategy.md` cobre cada RF e os casos de borda. (e) Decisões técnicas relevantes estão registradas como ADR em `docs/decisions/`. |

---

## 6. Rastreabilidade

Relação entre requisitos funcionais e os principais requisitos não funcionais que os restringem.

| Requisito funcional | RNFs relacionados |
|---|---|
| RF01 — Cadastrar aluno | RNF01, RNF05, RNF07 |
| RF02 — Listar, buscar e filtrar alunos | RNF04, RNF06 |
| RF03 — Consultar detalhes do aluno | RNF05, RNF06 |
| RF04 — Editar aluno | RNF01, RNF05 |
| RF05 — Inativar e reativar aluno | RNF01, RNF04 |
| RF06 — Emitir recibo | RNF01, RNF02, RNF05 |
| RF07 — Numeração sequencial única | RNF01, RNF07 |
| RF08 — Listar recibos com valor e status | RNF02, RNF04, RNF06 |
| RF09 — Consultar recibo formatado | RNF02, RNF04 |
| RF10 — Imprimir recibo em A4 | RNF04 |
| RF11 — Cancelar recibo | RNF01, RNF04, RNF05 |
| RF12 — Resumo e total emitido | RNF02, RNF06 |

---

## 7. Modelo de dados e mapeamento para Java

Esta seção especifica o modelo relacional (SQLite) e o mapeamento para as classes do pacote `br.com.recibos.model`. O script `database/schema.sql` (issue #21) deve implementar exatamente o que está descrito aqui.

### 7.1 Convenções

| Tema | Convenção |
|---|---|
| Nomes | Tabelas e colunas em `snake_case`, singular (`aluno`, `recibo`). Atributos Java em `camelCase`. |
| Chaves primárias | `INTEGER PRIMARY KEY AUTOINCREMENT`, geradas pelo banco e recuperadas com `getGeneratedKeys()`. |
| Booleano | `INTEGER` com `CHECK (col IN (0, 1))`, pois o SQLite não possui tipo booleano. |
| Dinheiro | `INTEGER` em centavos (R$ 150,50 = `15050`). Nunca `REAL`. |
| Data | `TEXT` em ISO-8601 `yyyy-MM-dd` (por exemplo, `2026-12-02`). |
| Data e hora | `TEXT` em ISO-8601 `yyyy-MM-dd'T'HH:mm:ss`, no fuso local, sem fração de segundo. |
| Enumeração | `TEXT` com `CHECK (col IN (...))`, com o mesmo nome da constante do `enum` Java. |
| Valores ausentes | Colunas opcionais usam `NULL`. Texto vazio enviado pelo usuário é convertido em `NULL` no `controller`. |
| Integridade | `PRAGMA foreign_keys=ON` em toda conexão (`Conexao`), pois o SQLite o mantém desligado por padrão. |

### 7.2 Diagrama entidade-relacionamento

Um aluno pode ter zero ou muitos recibos (`1:N`). Cada recibo pertence a exatamente um aluno.

````text
+-----------------------------+                +-----------------------------------+
| aluno                       |                | recibo                            |
+-----------------------------+                +-----------------------------------+
| PK id                       | 1            N | PK id                             |
|    nome                     |----------------|    numero            (UNIQUE)     |
|    cpf             (UNIQUE) |    possui      | FK aluno_id  --> aluno.id         |
|    email                    |                |    aluno_nome        (snapshot)   |
|    telefone                 |                |    valor_centavos                 |
|    data_nascimento          |                |    referencia                     |
|    ativo                    |                |    data_emissao                   |
|    criado_em                |                |    status   (EMITIDO | CANCELADO) |
|    atualizado_em            |                |    motivo_cancelamento            |
+-----------------------------+                |    cancelado_em                   |
                                               |    criado_em                      |
                                               +-----------------------------------+
````

Versão em Mermaid (renderizada pelo GitHub):

````mermaid
erDiagram
    ALUNO ||--o{ RECIBO : possui
    ALUNO {
        INTEGER id PK
        TEXT nome
        TEXT cpf UK
        TEXT email
        TEXT telefone
        TEXT data_nascimento
        INTEGER ativo
        TEXT criado_em
        TEXT atualizado_em
    }
    RECIBO {
        INTEGER id PK
        INTEGER numero UK
        INTEGER aluno_id FK
        TEXT aluno_nome
        INTEGER valor_centavos
        TEXT referencia
        TEXT data_emissao
        TEXT status
        TEXT motivo_cancelamento
        TEXT cancelado_em
        TEXT criado_em
    }
````

### 7.3 Tabela `aluno`

| Coluna | Tipo SQLite | Nulo? | Padrão | Restrições e observações |
|---|---|---|---|---|
| `id` | `INTEGER` | Não | autoincremento | **PK** (`AUTOINCREMENT`). |
| `nome` | `TEXT` | Não | — | `COLLATE NOCASE`. `CHECK (length(trim(nome)) BETWEEN 1 AND 120)`. |
| `cpf` | `TEXT` | Sim | `NULL` | **UNIQUE** (o SQLite permite vários `NULL`). Quando informado, somente 11 dígitos: `CHECK (cpf IS NULL OR (length(cpf) = 11 AND cpf NOT GLOB '*[^0-9]*'))`. Gravado sem pontuação. |
| `email` | `TEXT` | Sim | `NULL` | Formato validado no `controller` (RF01). |
| `telefone` | `TEXT` | Sim | `NULL` | Texto livre, pois pode ter DDD, `+55`, espaços ou hífen. |
| `data_nascimento` | `TEXT` | Sim | `NULL` | `yyyy-MM-dd`. `CHECK (data_nascimento IS NULL OR date(data_nascimento) = data_nascimento)`. |
| `ativo` | `INTEGER` | Não | `1` | `CHECK (ativo IN (0, 1))`. `1` = ativo e `0` = inativo. |
| `criado_em` | `TEXT` | Não | data/hora atual local | `yyyy-MM-dd'T'HH:mm:ss`. Não muda após a criação. |
| `atualizado_em` | `TEXT` | Não | data/hora atual local | Atualizado pelo DAO a cada edição, inativação ou reativação (RF04, RF05). |

O valor padrão das colunas de data/hora é `strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime')`.

### 7.4 Tabela `recibo`

| Coluna | Tipo SQLite | Nulo? | Padrão | Restrições e observações |
|---|---|---|---|---|
| `id` | `INTEGER` | Não | autoincremento | **PK** (`AUTOINCREMENT`). Identificador técnico, independente do número do recibo. |
| `numero` | `INTEGER` | Não | — | **UNIQUE**. `CHECK (numero > 0)`. Gerado pelo back-end (RF07). Imutável. |
| `aluno_id` | `INTEGER` | Não | — | **FK** para `aluno(id)` com `ON DELETE RESTRICT ON UPDATE RESTRICT`. Imutável. |
| `aluno_nome` | `TEXT` | Não | — | Cópia do nome do aluno na emissão (snapshot). `CHECK (length(trim(aluno_nome)) > 0)`. Imutável. |
| `valor_centavos` | `INTEGER` | Não | — | `CHECK (valor_centavos BETWEEN 1 AND 99999999999)`. Imutável. |
| `referencia` | `TEXT` | Não | — | `CHECK (length(trim(referencia)) BETWEEN 1 AND 200)`. Imutável. |
| `data_emissao` | `TEXT` | Não | — | `yyyy-MM-dd`. `CHECK (date(data_emissao) = data_emissao)`. O padrão "hoje" é aplicado no `controller` (RF06). |
| `status` | `TEXT` | Não | `'EMITIDO'` | `CHECK (status IN ('EMITIDO', 'CANCELADO'))`. |
| `motivo_cancelamento` | `TEXT` | Sim | `NULL` | Obrigatório quando `status = 'CANCELADO'`. |
| `cancelado_em` | `TEXT` | Sim | `NULL` | `yyyy-MM-dd'T'HH:mm:ss`. Obrigatório quando `status = 'CANCELADO'`. |
| `criado_em` | `TEXT` | Não | data/hora atual local | Momento da emissão. Imutável. |

### 7.5 Restrições nomeadas

| Nome | Tabela | Tipo | Regra |
|---|---|---|---|
| `pk_aluno` | `aluno` | PK | `id` |
| `uq_aluno_cpf` | `aluno` | UNIQUE | `cpf` |
| `ck_aluno_nome` | `aluno` | CHECK | Nome com 1 a 120 caracteres após trim |
| `ck_aluno_cpf` | `aluno` | CHECK | CPF nulo ou com 11 dígitos numéricos |
| `ck_aluno_ativo` | `aluno` | CHECK | `ativo` em (0, 1) |
| `pk_recibo` | `recibo` | PK | `id` |
| `uq_recibo_numero` | `recibo` | UNIQUE | `numero` |
| `fk_recibo_aluno` | `recibo` | FK | `aluno_id` referencia `aluno(id)`, `ON DELETE RESTRICT` |
| `ck_recibo_numero` | `recibo` | CHECK | `numero > 0` |
| `ck_recibo_valor` | `recibo` | CHECK | `valor_centavos` entre 1 e 99.999.999.999 |
| `ck_recibo_status` | `recibo` | CHECK | `status` em (`EMITIDO`, `CANCELADO`) |
| `ck_recibo_cancelamento` | `recibo` | CHECK | Coerência entre status e campos de cancelamento (abaixo) |

Regra de `ck_recibo_cancelamento`:

- Se `status = 'EMITIDO'`, então `motivo_cancelamento IS NULL` e `cancelado_em IS NULL`.
- Se `status = 'CANCELADO'`, então `length(trim(motivo_cancelamento)) > 0` e `cancelado_em IS NOT NULL`.

### 7.6 Índices

| Índice | Definição | Finalidade |
|---|---|---|
| `idx_aluno_nome` | `aluno(nome)` | Ordenação da listagem por nome (RF02). |
| `idx_recibo_aluno_id` | `recibo(aluno_id)` | Filtro de recibos por aluno, resumo por aluno e verificação da FK (RF08, RF12). |
| `idx_recibo_status` | `recibo(status)` | Filtro por status e resumo (RF08, RF12). |
| (implícito) | `recibo(numero)` | Criado pela restrição `UNIQUE`. Atende a ordenação por número e a consulta `MAX(numero)`. |
| (implícito) | `aluno(cpf)` | Criado pela restrição `UNIQUE`. |

O filtro `nome LIKE '%termo%'` tem curinga no início e por isso não usa o índice. Para o volume do MVP (RNF06) isso é aceitável.

### 7.7 Regras de integridade

| # | Regra | Como é garantida |
|---|---|---|
| I1 | Todo recibo pertence a um aluno existente. | FK `fk_recibo_aluno` com `PRAGMA foreign_keys=ON`. |
| I2 | Aluno com recibos não pode ser excluído fisicamente. | `ON DELETE RESTRICT`. Além disso, não existe `DELETE` de aluno no sistema (RF05). |
| I3 | Recibo nunca é excluído. | Gatilho `trg_recibo_bloqueia_delete` (`BEFORE DELETE ON recibo`, com `RAISE(ABORT, ...)`). No código não existe `DELETE FROM recibo` e a API não tem rota `DELETE` de recibo (405). |
| I4 | Número do recibo é único e nunca reutilizado. | `UNIQUE (numero)`, geração por `MAX(numero) + 1` dentro de transação e proibição de `DELETE` (I3), que impede a regressão do `MAX`. |
| I5 | Campos do recibo, exceto os de cancelamento, são imutáveis. | Gatilho `trg_recibo_imutavel` (`BEFORE UPDATE ON recibo`) que aborta quando `numero`, `aluno_id`, `aluno_nome`, `valor_centavos`, `referencia`, `data_emissao` ou `criado_em` mudam de valor (`WHEN NEW.x IS NOT OLD.x`). |
| I6 | Cancelamento é lógico e rastreável. | O DAO executa `UPDATE ... SET status = 'CANCELADO', motivo_cancelamento = ?, cancelado_em = ? WHERE id = ? AND status = 'EMITIDO'`. O `CHECK` `ck_recibo_cancelamento` impede cancelamento sem motivo ou data. |
| I7 | Recibo cancelado não volta a `EMITIDO`. | Gatilho `trg_recibo_status_irreversivel` (`BEFORE UPDATE OF status ON recibo`, `WHEN OLD.status = 'CANCELADO' AND NEW.status <> 'CANCELADO'`). |
| I8 | O recibo mantém o nome que o aluno tinha na emissão. | Coluna `aluno_nome`, copiada na emissão e protegida por I5. Editar o aluno (RF04) não toca em `recibo`. |
| I9 | Recibo é emitido só para aluno ativo. | Regra de negócio no `ReciboController`. Não é uma restrição do banco, porque um aluno pode ser inativado depois sem afetar recibos já emitidos. |
| I10 | O status de recibo só aceita os valores do domínio. | `CHECK` `ck_recibo_status` e `enum StatusRecibo`. |

### 7.8 Mapeamento para as classes Java (`br.com.recibos.model`)

#### Convenções de tipos

| Situação | Tipo Java |
|---|---|
| Coluna `NOT NULL` preenchida pela aplicação | Primitivo (`long`, `boolean`) ou tipo imutável (`String`, `LocalDate`). |
| Coluna gerada pelo banco antes do `INSERT` (`id`, `numero`, `criado_em`) | Wrapper ou objeto (`Long`, `LocalDateTime`), que vale `null` até o objeto ser persistido. |
| Coluna `NULL`-ável | Wrapper ou objeto (`String`, `LocalDate`, `LocalDateTime`), com `null` representando ausência. |
| `INTEGER` do SQLite (64 bits) | `long` / `Long`. |

#### Enum `StatusRecibo`

````java
public enum StatusRecibo {
    EMITIDO,
    CANCELADO
}
````

| Valor no banco (`recibo.status`) | Constante Java |
|---|---|
| `'EMITIDO'` | `StatusRecibo.EMITIDO` |
| `'CANCELADO'` | `StatusRecibo.CANCELADO` |

O DAO grava `status.name()` e lê com `StatusRecibo.valueOf(texto)`. Um valor desconhecido no banco indica dado corrompido e deve gerar `IllegalStateException`, nunca um valor padrão silencioso.

#### Classe `Aluno` (tabela `aluno`)

| Coluna | Atributo Java | Tipo Java | JSON | Observação |
|---|---|---|---|---|
| `id` | `id` | `Long` | `id` | `null` antes do `inserir`. |
| `nome` | `nome` | `String` | `nome` | O `controller` aplica `trim`. |
| `cpf` | `cpf` | `String` | `cpf` | `null` se não informado. Somente dígitos. |
| `email` | `email` | `String` | `email` | `null` se não informado. |
| `telefone` | `telefone` | `String` | `telefone` | `null` se não informado. |
| `data_nascimento` | `dataNascimento` | `LocalDate` | `dataNascimento` | `null` se não informada. JSON `"yyyy-MM-dd"`. |
| `ativo` | `ativo` | `boolean` | `ativo` | `true` por padrão em um aluno novo. |
| `criado_em` | `criadoEm` | `LocalDateTime` | `criadoEm` | Preenchido pelo banco. Somente leitura para o cliente. |
| `atualizado_em` | `atualizadoEm` | `LocalDateTime` | `atualizadoEm` | Preenchido pelo DAO. Somente leitura para o cliente. |

#### Classe `Recibo` (tabela `recibo`)

| Coluna | Atributo Java | Tipo Java | JSON | Observação |
|---|---|---|---|---|
| `id` | `id` | `Long` | `id` | `null` antes da emissão. |
| `numero` | `numero` | `Long` | `numero` | Atribuído pelo DAO em `emitir`. O zero à esquerda (`000123`) é formatação da tela. |
| `aluno_id` | `alunoId` | `long` | `alunoId` | Obrigatório na emissão. |
| `aluno_nome` | `alunoNome` | `String` | `alunoNome` | Copiado do aluno pelo `controller`/DAO na emissão. |
| `valor_centavos` | `valorCentavos` | `long` | `valorCentavos` | Inteiro em centavos. Nunca `double`/`float`/`BigDecimal`. |
| `referencia` | `referencia` | `String` | `referencia` | Obrigatória. |
| `data_emissao` | `dataEmissao` | `LocalDate` | `dataEmissao` | JSON `"yyyy-MM-dd"`. |
| `status` | `status` | `StatusRecibo` | `status` | JSON `"EMITIDO"` ou `"CANCELADO"`. |
| `motivo_cancelamento` | `motivoCancelamento` | `String` | `motivoCancelamento` | `null` enquanto `EMITIDO`. |
| `cancelado_em` | `canceladoEm` | `LocalDateTime` | `canceladoEm` | `null` enquanto `EMITIDO`. |
| `criado_em` | `criadoEm` | `LocalDateTime` | `criadoEm` | Preenchido pelo banco. |

As classes `Aluno` e `Recibo` são POJOs com construtor vazio, getters/setters e `toString()`. Elas não contêm SQL nem regras de negócio.

### 7.9 Conversões entre SQLite/JDBC, Java e JSON

| Dado | Leitura (`ResultSet`) | Escrita (`PreparedStatement`) | Cuidados |
|---|---|---|---|
| `INTEGER` não nulo (`id`, `valor_centavos`, `aluno_id`) | `rs.getLong("col")` | `ps.setLong(i, v)` | Usar `long` ponta a ponta, sem `int` (risco de estouro) e sem `double`. |
| `INTEGER` nulo | `long v = rs.getLong("col"); rs.wasNull() ? null : v` | `ps.setNull(i, Types.INTEGER)` | `getLong` devolve `0` para `NULL`. Sempre verificar com `wasNull()`. |
| Booleano (`ativo`) | `rs.getInt("ativo") == 1` | `ps.setInt(i, ativo ? 1 : 0)` | Não usar `getBoolean`/`setBoolean`. O mapeamento explícito mantém o significado de `0`/`1` claro. |
| `TEXT` opcional | `rs.getString("col")` (já devolve `null`) | `ps.setString(i, v)` ou `ps.setNull(i, Types.VARCHAR)` | O `controller` converte `""` em `null` antes de chegar ao DAO. |
| Data (`LocalDate`) | `LocalDate.parse(rs.getString("col"))` quando não nulo | `ps.setString(i, data.toString())` | O `toString()` de `LocalDate` já é `yyyy-MM-dd`. Não usar `rs.getDate`/`setDate`, que são frágeis com colunas `TEXT` no SQLite. |
| Data e hora (`LocalDateTime`) | `LocalDateTime.parse(rs.getString("col"))` quando não nulo | `ps.setString(i, dt.truncatedTo(ChronoUnit.SECONDS).format(FORMATO))` | `FORMATO` = `DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")`. O `toString()` omite os segundos quando valem zero, o que quebraria o formato padronizado. |
| Enum (`status`) | `StatusRecibo.valueOf(rs.getString("status"))` | `ps.setString(i, status.name())` | Ver 7.8. |
| Chave gerada | `ps.getGeneratedKeys()` | `Statement.RETURN_GENERATED_KEYS` | O DAO preenche `id` no objeto retornado. |
| Valor em reais na tela | — | — | A conversão `R$ 1.234,56` ↔ centavos ocorre **somente** em `format.js` (`paraCentavos` / `formatarCentavos`). O back-end só trafega centavos. |

Cuidados adicionais:

- **Gson e `java.time`:** no Java 17 o Gson não serializa `LocalDate` e `LocalDateTime` por reflexão, por causa do encapsulamento do JDK. A issue `JsonUtil` deve registrar `TypeAdapter`s para esses dois tipos, com os formatos `yyyy-MM-dd` e `yyyy-MM-dd'T'HH:mm:ss`.
- **Números no JSON:** `valorCentavos` é lido pelo JavaScript como `Number` (inteiro seguro até 9.007.199.254.740.991). O limite de 99.999.999.999 centavos fica muito abaixo desse valor, o que preserva a exatidão.
- **Busca sem diferenciar caixa:** `COLLATE NOCASE` e o `LIKE` do SQLite ignoram maiúsculas/minúsculas **somente para caracteres ASCII**. "ana" encontra "Ana", mas "ângela" não encontra "Ângela". Isso é uma limitação aceita no MVP, e uma coluna de busca normalizada pode ser avaliada em versões futuras.
- **Concorrência na numeração:** o SQLite aceita uma escrita por vez. Em caso de colisão no `UNIQUE (numero)`, o DAO repete a transação, conforme a decisão registrada na ADR de numeração e cancelamento.

---

## 8. Glossário

| Termo | Definição |
|---|---|
| **Aluno ativo / inativo** | Aluno ativo pode receber recibos. Aluno inativo permanece no banco com seu histórico, mas não recebe novos recibos. |
| **Recibo `EMITIDO`** | Recibo válido, que entra nos totais emitidos. |
| **Recibo `CANCELADO`** | Recibo invalidado que mantém número, valor e registro no banco, sem entrar nos totais. |
| **Cancelamento lógico** | Alteração de status para `CANCELADO` com motivo e data, sem apagar a linha. |
| **Centavos** | Representação do valor monetário como inteiro (R$ 150,50 = `15050`). |
| **Referência** | Texto que descreve o motivo do recibo (por exemplo, "Mensalidade 12/2026"). |
| **Snapshot do nome** | Cópia do nome do aluno gravada no recibo na emissão, para não mudar caso o cadastro seja editado depois. |
| **PK / FK / UK** | Chave primária, chave estrangeira e chave única (restrição `UNIQUE`). |
| **POJO** | Classe Java simples, com atributos, getters e setters, sem regra de negócio nem SQL. |

---

## 9. Documentos relacionados

- Esquema SQL que implementa o modelo da seção 7: `database/schema.sql` (a criar).
- Arquitetura e fluxo entre camadas: `docs/architecture/architecture.md` (a criar).
- Contrato da API: `docs/architecture/api-contract.md` (a criar).
- Decisões técnicas: `docs/decisions/` (ADRs).
- Estratégia de testes: `docs/testing/test-strategy.md` (a criar).
- Fluxo de contribuição: `docs/contributing/workflow.md` (a criar).
````
````

## Commit

Como a M0 é direto na `main`:

````bash
git add docs/requirements/software-requirements.md
git commit -m "docs: document data model and Java mapping (#4)" -m "Closes #4"
git push origin main
````

## O que mudou em relação à versão anterior

- **Novo:** a seção 7 (modelo relacional, ER, restrições, índices, integridade, mapeamento Java e conversões). O glossário passou a ser a seção 8 e os documentos relacionados a 9.
- **Ajustado:** a versão do documento (1.1), o sumário e a seção "Documentos relacionados".
- **Ajustado:** o RF06, que agora cita o limite máximo do valor (R$ 999.999.999,99). Isso mantém o requisito coerente com o `CHECK` de `valor_centavos`. Se não quiser limite, remova o trecho do RF06 e o `BETWEEN` do `CHECK`.

## Decisões minhas que valem sua revisão

- **Três gatilhos (I3, I5, I7):** bloqueiam `DELETE` de recibo, alteração de campos imutáveis e reversão de cancelamento no próprio banco. Isso torna o RNF01 verificável por teste de DAO. Se achar excessivo para o MVP, mantenha só o I3.
- **`COLLATE NOCASE` em `nome`:** faz a ordenação ignorar caixa, e sem ele "ana" apareceria depois de "Zé". Há a limitação de acentos descrita na seção 7.9.
- **Datas como `TEXT` ISO-8601:** é a forma recomendada no SQLite e simplifica o `LocalDate.parse`. O ponto de atenção é o formato com segundos, descrito na tabela de conversões.
- **Registrar na issue #21 (`schema.sql`):** os nomes das restrições e gatilhos da seção 7 devem ser usados literalmente, para que o documento e o script fiquem alinhados.
- **Registrar na issue do `JsonUtil`:** o `TypeAdapter` para `java.time`, que é um tropeço comum com Gson no Java 17.

Ao fechar a issue, marque os três critérios de aceite e mova o card para `Done`. Depois me diga e seguimos para a **#5** (`architecture.md`).