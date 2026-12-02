# Requisitos de Software

> **Projeto:** Music School Student Receipts
> **Versão do documento:** 1.0
> **Milestone:** `MVP v1.0`
> **Última atualização:** 2026-12-02

## Sumário

1. [Objetivo do sistema](#1-objetivo-do-sistema)
2. [Escopo do MVP v1.0](#2-escopo-do-mvp-v10)
3. [Fora de escopo](#3-fora-de-escopo)
4. [Requisitos funcionais](#4-requisitos-funcionais)
5. [Requisitos não funcionais](#5-requisitos-não-funcionais)
6. [Rastreabilidade](#6-rastreabilidade)
7. [Glossário](#7-glossário)
8. [Documentos relacionados](#8-documentos-relacionados)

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
  - O valor deve ser maior que zero e é informado em reais na tela, sendo convertido para centavos antes do envio.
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

## 7. Glossário

| Termo | Definição |
|---|---|
| **Aluno ativo / inativo** | Aluno ativo pode receber recibos. Aluno inativo permanece no banco com seu histórico, mas não recebe novos recibos. |
| **Recibo `EMITIDO`** | Recibo válido, que entra nos totais emitidos. |
| **Recibo `CANCELADO`** | Recibo invalidado que mantém número, valor e registro no banco, sem entrar nos totais. |
| **Cancelamento lógico** | Alteração de status para `CANCELADO` com motivo e data, sem apagar a linha. |
| **Centavos** | Representação do valor monetário como inteiro (R$ 150,50 = `15050`). |
| **Referência** | Texto que descreve o motivo do recibo (por exemplo, "Mensalidade 12/2026"). |
| **Snapshot do nome** | Cópia do nome do aluno gravada no recibo na emissão, para não mudar caso o cadastro seja editado depois. |

---

## 8. Documentos relacionados

- Modelo de dados e mapeamento para `Model` Java: seção a ser adicionada neste arquivo na issue #4.
- Arquitetura e fluxo entre camadas: `docs/architecture/architecture.md` (a criar).
- Decisões técnicas: `docs/decisions/` (ADRs).
- Estratégia de testes: `docs/testing/test-strategy.md` (a criar).
- Fluxo de contribuição: `docs/contributing/workflow.md` (a criar).