# Estratégia de Testes

> **Projeto:** Music School Student Receipts
> **Versão do documento:** 1.0
> **Milestone:** `MVP v1.0`
> **Última atualização:** 2026-12-04

## Sumário

1. [Visão geral e objetivos](#1-visão-geral-e-objetivos)
2. [Princípios e pirâmide de testes](#2-princípios-e-pirâmide-de-testes)
3. [Camadas testadas](#3-camadas-testadas)
4. [Testes unitários](#4-testes-unitários)
5. [Testes de integração](#5-testes-de-integração)
6. [Validação manual ponta a ponta](#6-validação-manual-ponta-a-ponta)
7. [Casos de borda e de segurança](#7-casos-de-borda-e-de-segurança)
8. [Matriz de rastreabilidade](#8-matriz-de-rastreabilidade)
9. [Critérios de qualidade e pronto para avançar](#9-critérios-de-qualidade-e-pronto-para-avançar)
10. [Evolução após o MVP v1.0](#10-evolução-após-o-mvp-v10)
11. [Documentos relacionados](#11-documentos-relacionados)

---

## 1. Visão geral e objetivos

Esta estratégia define **o que** é testado, **como** e **quando** no `MVP v1.0`, de modo proporcional a um projeto solo, com ritmo diário de pequenos commits.

Objetivos:

| # | Objetivo | Por que importa |
|---|---|---|
| O1 | Garantir a confiabilidade da gestão de alunos (cadastro, busca, edição, inativação). | A base de alunos sustenta a emissão de recibos. |
| O2 | Garantir a **integridade numérica e documental** dos recibos: número único e sem reuso, valor exato em centavos, cancelamento sem perda de histórico. | Recibos são registros de caráter documental (RNF01, RNF02). |
| O3 | Evitar regressões críticas conforme o código cresce. | Cada issue altera código que já funciona. |
| O4 | Verificar que erros chegam ao usuário de forma clara e sem vazar detalhes internos. | RNF05. |
| O5 | Confirmar que o recibo imprime corretamente em A4. | RF10, RNF04. |
| O6 | Manter a estratégia **simples e executável** por uma pessoa. | Burocracia excessiva trava o ritmo diário. |

Fora do escopo desta estratégia no MVP: testes de carga, testes de segurança avançados (pentest), testes automatizados de interface e testes em múltiplos navegadores além dos citados na seção 6.

---

## 2. Princípios e pirâmide de testes

Princípios:

1. **Testar regras onde elas vivem.** Regras de negócio no `controller`, SQL e transações no `dao`, status HTTP no `http`, formatação em `format.js`.
2. **Banco real, nunca simulado, nos testes de DAO.** O SQLite temporário é leve o bastante para que não se justifique usar mocks de JDBC. Mocks de banco escondem justamente os erros que importam (FK, `UNIQUE`, `CHECK`, gatilhos).
3. **Cada bug vira um teste.** Todo defeito corrigido ganha um cenário automatizado ou entra no plano manual, para não voltar.
4. **Testes independentes e repetíveis.** Cada teste cria o próprio banco e não depende da ordem de execução.
5. **Falha rápida.** Os testes automatizados rodam em segundos (`mvn -B verify`) e bloqueiam o merge quando falham.

Pirâmide adotada no MVP:

```text
                 /\
                /  \     Validação manual E2E (roteiro da seção 6)
               /----\    ~poucos cenários, alto valor, executados antes da release
              /      \
             /--------\  Integração: DAO + SQLite temporário, Controller + DAO,
            /          \ Handlers HTTP + servidor local
           /------------\
          /              \  Unitários: regras do controller, validações, conversões
         /----------------\ (rápidos, numerosos, sem I/O)
```

| Nível | Ferramenta | Automatizado? | Executado |
|---|---|---|---|
| Unitário (back-end) | JUnit 5 | Sim | A cada `mvn -B verify` e no CI |
| Integração (back-end) | JUnit 5 + SQLite temporário + `HttpServer` em porta efêmera | Sim | A cada `mvn -B verify` e no CI |
| Unitário (front-end: `format.js`) | Console do navegador / página de teste manual | Manual no MVP | Ao alterar `format.js` |
| Validação manual E2E | Navegador + roteiro deste documento | Manual | Antes de fechar a fase M3 e a cada mudança relevante |

---

## 3. Camadas testadas

### 3.1 Domínio, modelos e regras de negócio (`model` e `controller`)

| Aspecto | O que verificar |
|---|---|
| **Validação de aluno** | Nome obrigatório (trim, 1 a 120 caracteres), e-mail com formato válido, CPF opcional com 11 dígitos, texto vazio convertido em `null`. |
| **Valores em centavos** | `valorCentavos` é `long`, deve ser maior que zero e no máximo 99.999.999.999. Nenhum `double`/`float` em dinheiro. |
| **Regras de emissão** | Aluno deve existir (senão "não encontrado") e estar ativo (senão conflito). Referência obrigatória. Data padrão igual à data atual. Nome do aluno copiado para o recibo. |
| **Estados do recibo** | `EMITIDO` é o estado inicial. Só `EMITIDO` pode virar `CANCELADO`. `CANCELADO` não volta a `EMITIDO`. |
| **Cancelamento lógico** | Motivo obrigatório. Recibo inexistente gera "não encontrado". Recibo já cancelado gera conflito. |
| **Enum `StatusRecibo`** | `valueOf` de valor desconhecido gera `IllegalStateException` no mapeamento, nunca um padrão silencioso. |

Abordagem: **testes unitários** nos `controller`, com DAOs substituídos por implementações falsas simples (ou por um DAO sobre banco temporário quando isso for mais simples). Os `model` são POJOs e só têm teste quando houver lógica própria.

### 3.2 Acesso a dados e persistência (`dao`, `config` e SQLite)

| Aspecto | O que verificar |
|---|---|
| **CRUD de aluno** | `inserir` devolve `id` maior que 0. `buscarPorId` inexistente devolve `null`. `atualizar` e `definirAtivo` devolvem `false` para ID inexistente e atualizam `atualizado_em`. |
| **Listagem e filtros** | Sem filtros lista todos, ordenados por nome. Filtros por nome e por `ativo`, isolados e combinados. Resultado vazio devolve lista vazia, nunca `null`. |
| **Integridade referencial** | `PRAGMA foreign_keys = ON` ativo em toda conexão. Inserir recibo com `aluno_id` inexistente é rejeitado. Excluir aluno com recibos é rejeitado (`ON DELETE RESTRICT`). |
| **Restrições do esquema** | `UNIQUE (numero)`, `UNIQUE (cpf)`, `CHECK` de status, de valor, de CPF e `ck_recibo_cancelamento` rejeitam dados inválidos. |
| **Numeração sequencial** | Três emissões seguidas geram 1, 2 e 3. Falha no `INSERT` faz `rollback` e **não consome número**. Após cancelar, o próximo número continua a sequência, sem reutilizar o cancelado. |
| **Transações** | `autoCommit` é restaurado ao final. Nenhuma conexão fica aberta após o uso. |
| **Cancelamento lógico** | A linha continua existindo, com número, aluno e valor inalterados. Segundo cancelamento devolve `false`. |
| **Gatilhos de imutabilidade** | `DELETE` de recibo é abortado. `UPDATE` de `numero`, `aluno_id`, `aluno_nome`, `valor_centavos`, `referencia`, `data_emissao` ou `criado_em` é abortado. Reverter `CANCELADO` para `EMITIDO` é abortado. |
| **Conversões JDBC** | `INTEGER` nulo tratado com `wasNull()`. `ativo` como `0`/`1`. `LocalDate` e `LocalDateTime` em ISO-8601 (com segundos sempre presentes). |
| **Resumo (RF12)** | Soma e contagem só consideram `EMITIDO`. Sem recibos devolve zeros. |
| **Criação do banco** | Na primeira execução, `Conexao` cria o arquivo e aplica o `schema.sql`. |

Abordagem: **testes de integração** com um arquivo SQLite temporário por teste.

### 3.3 API HTTP, handlers e JSON (`http`)

| Aspecto | O que verificar |
|---|---|
| **Rotas e métodos** | Todas as rotas de `docs/architecture/api-contract.md` respondem. Rota inexistente gera 404. Método não permitido gera 405, incluindo `DELETE /api/recibos/{id}`. |
| **Status HTTP** | 200 em leitura e atualização, 201 em criação, 400 em entrada inválida, 404 em inexistente, 405, 409 em conflito de regra e 500 em falha interna. |
| **JSON** | Corpo malformado gera 400. Datas serializadas como `yyyy-MM-dd` e `yyyy-MM-dd'T'HH:mm:ss`. Campo `valorCentavos` numérico inteiro. Cabeçalho `Content-Type: application/json; charset=utf-8`. Acentos preservados (UTF-8). |
| **Formato de erro** | Todo erro tem o corpo `{"erro": "mensagem"}`. |
| **Erro 500** | Mensagem genérica ao cliente, sem stack trace nem SQL. O detalhe aparece só no log do servidor. |
| **CORS** | `OPTIONS` (preflight) responde 204 com os cabeçalhos `Access-Control-Allow-*`. Respostas normais trazem `Access-Control-Allow-Origin`. |
| **Separação de camadas** | O handler só traduz HTTP e delega ao `controller`. |

Abordagem: **testes de integração** subindo o `Servidor` em uma porta efêmera (porta `0` ou livre) sobre um banco temporário e chamando a API com `java.net.http.HttpClient`. Complementados por verificações com `curl` no roteiro manual.

### 3.4 Interface web (HTML, CSS, JavaScript e impressão A4)

| Aspecto | O que verificar |
|---|---|
| **Integração via `fetch`** | Todas as chamadas passam por `api.js`. O erro `{"erro": ...}` é exibido na tela. |
| **Feedback** | Mensagem de sucesso após salvar, de erro após falha, estado de carregamento, estado vazio ("nenhum aluno encontrado") e mensagem amigável com o back-end desligado. |
| **Formatação** | `formatarCentavos(123456)` devolve `R$ 1.234,56`. `paraCentavos("1.234,56")` devolve `123456`. `paraCentavos("0,5")` devolve `50`. Entradas vazias, negativas ou com mais de 2 casas decimais são rejeitadas. |
| **Recibo formatado** | Número com zeros à esquerda (`000123`), valor em `R$`, nome do aluno, referência, data em `dd/MM/yyyy` e espaço de assinatura. Recibo cancelado mostra a marca "CANCELADO", o motivo e a data. |
| **Impressão A4** | Na pré-visualização aparece apenas o recibo (sem menu e botões), em uma única página A4, com margens adequadas. Recibo cancelado imprime com a marca. |
| **Segurança de DOM** | Dados digitados são exibidos como texto, nunca interpretados como HTML (uso de `textContent`). |
| **Confirmações** | Inativar aluno e cancelar recibo pedem confirmação. Não existe botão para excluir recibo. |
| **Navegadores** | Chrome e Edge (versões atuais) como alvo principal. Firefox como verificação complementar. |

Abordagem: **validação manual** (seção 6). Funções puras de `format.js` podem ser verificadas no console do navegador com os exemplos acima.

---

## 4. Testes unitários

### 4.1 Escopo

Testes unitários verificam **uma unidade isolada**, sem banco e sem rede:

- Regras dos `controller` (validações, estados, decisões).
- Validadores auxiliares (e-mail, CPF, normalização de texto).
- Conversões e formatações puras (`format.js`, adaptadores de data do `JsonUtil`).

### 4.2 Organização

| Item | Convenção |
|---|---|
| Local | `backend/src/test/java/br/com/recibos/controller/` (espelha o pacote testado) |
| Nome da classe | `<Classe>Test` (por exemplo, `ReciboControllerTest`) |
| Nome do método | Descreve cenário e resultado, por exemplo `emitir_alunoInativo_lancaConflito` |
| Estrutura | Preparar (Arrange), executar (Act), verificar (Assert) |
| Isolamento | DAOs substituídos por implementações falsas simples (classes de teste) quando o objetivo é só a regra |
| Dados | Construídos no próprio teste, sem arquivos compartilhados |

### 4.3 Cenários mínimos de `controller`

| ID | Cenário | Resultado esperado |
|---|---|---|
| U-01 | Cadastrar aluno com nome vazio ou só com espaços | `ValidacaoException` |
| U-02 | Cadastrar aluno com nome de 121 caracteres | `ValidacaoException` |
| U-03 | Cadastrar aluno com e-mail inválido | `ValidacaoException` |
| U-04 | Cadastrar aluno com CPF de 10 dígitos ou com letras | `ValidacaoException` |
| U-05 | Cadastrar aluno válido, só com nome | Aluno criado, ativo, campos opcionais `null` |
| U-06 | Texto opcional vazio (`""`) | Convertido em `null` |
| U-07 | Atualizar ou inativar ID inexistente | `NaoEncontradoException` |
| U-08 | Emitir recibo com valor 0 ou negativo | `ValidacaoException` |
| U-09 | Emitir recibo com valor acima do máximo | `ValidacaoException` |
| U-10 | Emitir recibo com referência vazia | `ValidacaoException` |
| U-11 | Emitir recibo para aluno inexistente | `NaoEncontradoException` |
| U-12 | Emitir recibo para aluno inativo | `ConflitoException` |
| U-13 | Emitir recibo sem data | Data de emissão igual à data atual |
| U-14 | Emitir recibo válido | Recibo com `alunoNome` copiado do aluno e status `EMITIDO` |
| U-15 | Cancelar recibo com motivo vazio | `ValidacaoException` |
| U-16 | Cancelar recibo inexistente | `NaoEncontradoException` |
| U-17 | Cancelar recibo já cancelado | `ConflitoException` |
| U-18 | Cancelar recibo `EMITIDO` com motivo | Cancelamento solicitado ao DAO |

### 4.4 Cenários de conversão e formatação

| ID | Entrada | Resultado esperado |
|---|---|---|
| U-20 | `paraCentavos("1.234,56")` | `123456` |
| U-21 | `paraCentavos("10")` | `1000` |
| U-22 | `paraCentavos("0,5")` | `50` |
| U-23 | `paraCentavos("150,50")` | `15050` |
| U-24 | `paraCentavos("")`, `"-5"`, `"1,234"`, `"abc"` | Rejeitado (erro de validação) |
| U-25 | `formatarCentavos(123456)` | `R$ 1.234,56` |
| U-26 | `formatarCentavos(5)` | `R$ 0,05` |
| U-27 | Serialização de `LocalDateTime` sem segundos (`10:30:00`) | `yyyy-MM-dd'T'10:30:00`, com os segundos presentes |

---

## 5. Testes de integração

### 5.1 Escopo

Testes de integração verificam **a colaboração entre componentes reais**:

- `dao` + SQLite temporário (esquema real aplicado).
- `controller` + `dao` + SQLite temporário.
- Servidor HTTP + handlers + `controller` + `dao` + SQLite temporário.

### 5.2 Organização e ambiente

| Item | Convenção |
|---|---|
| Local | `backend/src/test/java/br/com/recibos/dao/` e `.../http/` |
| Banco | Arquivo SQLite temporário por teste (`@TempDir` do JUnit 5), com o `database/schema.sql` real aplicado |
| Conexão | Sempre via `Conexao`, para garantir `PRAGMA foreign_keys = ON` |
| Servidor | `Servidor` em porta livre, iniciado em `@BeforeEach` e parado em `@AfterEach` |
| Cliente | `java.net.http.HttpClient` |
| Limpeza | O diretório temporário é removido automaticamente ao fim do teste |
| Independência | Nenhum teste depende do resultado de outro |

### 5.3 Cenários mínimos de `dao` e persistência

| ID | Cenário | Resultado esperado |
|---|---|---|
| I-01 | `Conexao` em banco inexistente | Arquivo criado com as tabelas e os índices |
| I-02 | Toda conexão obtida | `PRAGMA foreign_keys` retorna `1` |
| I-03 | Inserir aluno e buscar por ID | Dados idênticos, `id` maior que 0 |
| I-04 | Buscar ID inexistente | `null`, sem exceção |
| I-05 | Listar sem filtros, com nome e com `ativo` | Resultados e ordem conforme o filtro |
| I-06 | Listar sem resultados | Lista vazia (não `null`) |
| I-07 | Inativar e reativar | Linha preservada, `ativo` alterado, `atualizado_em` muda |
| I-08 | CPF duplicado | Violação de `UNIQUE` |
| I-09 | Inserir recibo com `aluno_id` inexistente | Violação de FK |
| I-10 | Excluir aluno que possui recibo | Violação de FK (`RESTRICT`) |
| I-11 | Inserir recibo com status inválido, valor 0 ou valor acima do máximo | Violação de `CHECK` |
| I-12 | Emitir 3 recibos em sequência | Números 1, 2 e 3 |
| I-13 | Emissão que falha no `INSERT` | `rollback` e número não consumido (próxima emissão usa o mesmo número) |
| I-14 | Emitir, cancelar o recibo 2 e emitir de novo | Novo recibo recebe o número 4, e o 2 continua existindo |
| I-15 | Colisão de `UNIQUE (numero)` simulada | Transação repetida e emissão concluída (até 3 tentativas) |
| I-16 | Cancelar recibo `EMITIDO` | `true`. Status, motivo e data gravados. Número, aluno e valor inalterados |
| I-17 | Cancelar o mesmo recibo duas vezes | Segunda chamada devolve `false` |
| I-18 | `DELETE FROM recibo` direto no banco | Abortado pelo gatilho |
| I-19 | `UPDATE` de `valor_centavos` (ou outro campo imutável) | Abortado pelo gatilho |
| I-20 | Reverter `CANCELADO` para `EMITIDO` | Abortado pelo gatilho |
| I-21 | `CANCELADO` sem motivo ou sem `cancelado_em` | Violação de `ck_recibo_cancelamento` |
| I-22 | Editar o nome do aluno após emitir recibo | `aluno_nome` do recibo permanece o original |
| I-23 | Listar recibos por aluno e por status | Filtros isolados e combinados, ordenação por número decrescente |
| I-24 | Resumo com recibos `EMITIDO` e `CANCELADO` | Soma e contagem só dos emitidos. Cancelados contados à parte |
| I-25 | Resumo sem recibos | Zeros |
| I-26 | Valor com `INTEGER` nulo em coluna opcional | Mapeado como `null` (`wasNull()`) |

### 5.4 Cenários mínimos da API HTTP

| ID | Requisição | Resultado esperado |
|---|---|---|
| H-01 | `GET /api/health` | 200 e `{"status":"ok"}` |
| H-02 | `GET /api/inexistente` | 404 e `{"erro": ...}` |
| H-03 | `POST /api/alunos` com JSON válido | 201 e aluno com `id` |
| H-04 | `POST /api/alunos` com JSON malformado | 400 |
| H-05 | `POST /api/alunos` com nome vazio | 400 e mensagem clara |
| H-06 | `GET /api/alunos/99999` | 404 |
| H-07 | `PUT /api/alunos/{id}` válido | 200 e dados atualizados |
| H-08 | `PATCH /api/alunos/{id}/inativar` e `/reativar` | 200 e status alterado |
| H-09 | `GET /api/alunos?nome=ana&ativo=true` | 200 e lista filtrada |
| H-10 | `POST /api/recibos` válido | 201, `numero` sequencial, `alunoNome` e `valorCentavos` corretos |
| H-11 | `POST /api/recibos` para aluno inativo | 409 |
| H-12 | `POST /api/recibos` com valor 0 | 400 |
| H-13 | `GET /api/recibos?alunoId=&status=` | 200, com valor de cada recibo na lista |
| H-14 | `GET /api/recibos/{id}` inexistente | 404 |
| H-15 | `POST /api/recibos/{id}/cancelar` com motivo | 200, status `CANCELADO` |
| H-16 | `POST /api/recibos/{id}/cancelar` sem motivo | 400 |
| H-17 | Cancelar recibo já cancelado | 409 |
| H-18 | `DELETE /api/recibos/{id}` | 405 |
| H-19 | `OPTIONS /api/recibos` | 204 com cabeçalhos `Access-Control-Allow-*` |
| H-20 | Falha forçada de banco (por exemplo, banco indisponível) | 500, mensagem genérica, sem stack trace ou SQL no corpo |
| H-21 | Nome com acentos (`José Ângela`) em ida e volta | Texto preservado em UTF-8 |
| H-22 | `GET /api/recibos/resumo` | 200 e contagens e total corretos |

### 5.5 Critérios de execução dos testes automatizados

- Comando: `mvn -B verify` dentro de `backend/` (ou `./mvnw -B verify`).
- O mesmo comando roda no CI (`.github/workflows/ci.yml`) a cada push e pull request.
- **Nenhum teste pode ser ignorado** (`@Disabled`) sem uma issue aberta que justifique.
- Testes instáveis (que falham às vezes) são tratados como bug e corrigidos, nunca repetidos até passar.

---

## 6. Validação manual ponta a ponta

### 6.1 Preparação do ambiente

1. JDK 17 instalado. Em `backend/`, rodar `mvn exec:java` (ou `./mvnw exec:java`).
2. Banco novo: apagar o arquivo `.db` configurado em `DB_PATH` (ou usar um caminho novo). Opcionalmente aplicar o `seed.sql` para os cenários que o exigem.
3. Abrir `frontend/index.html` no navegador (Chrome ou Edge atual).
4. Abrir as ferramentas de desenvolvimento (F12), abas **Console** e **Network**, e manter o Console sem erros durante todo o roteiro.

### 6.2 Roteiro de aceitação

Legenda de status: `Pendente`, `Passou`, `Falhou`. Preencher a coluna **Evidência** com a data, o navegador e, quando útil, o nome do arquivo de captura de tela em `docs/assets/screenshots/`.

#### Bloco A: Alunos

| ID | RF | Passos | Resultado esperado | Status | Evidência |
|---|---|---|---|---|---|
| E-01 | RF01 | Em "Novo aluno", preencher apenas o nome `Maria Souza` e salvar | Aluno criado e ativo. Volta para a listagem e o aluno aparece | Pendente | |
| E-02 | RF01 | Cadastrar aluno com todos os campos (CPF de 11 dígitos, e-mail, telefone e nascimento) | Aluno salvo com todos os dados | Pendente | |
| E-03 | RF01 | Tentar salvar com nome vazio | Bloqueio na tela e/ou mensagem de erro clara. Nada gravado | Pendente | |
| E-04 | RF01 | Cadastrar outro aluno com o mesmo CPF | Mensagem de conflito. Segundo aluno não é criado | Pendente | |
| E-05 | RF02 | Na listagem, buscar por parte do nome (`mar`) | Apenas alunos que contêm o termo, sem diferenciar maiúsculas | Pendente | |
| E-06 | RF02 | Alternar o filtro Ativos, Inativos e Todos | Lista reflete o filtro. Busca e filtro combinam | Pendente | |
| E-07 | RF02 | Buscar um termo inexistente | Mensagem "nenhum aluno encontrado" (sem erro) | Pendente | |
| E-08 | RF03 | Abrir um aluno pela lista (edição) | Dados carregados corretamente | Pendente | |
| E-09 | RF03 | Abrir `aluno-form.html?id=99999` | Mensagem de aluno não encontrado (sem tela quebrada) | Pendente | |
| E-10 | RF04 | Editar o nome do aluno e salvar | Lista mostra o novo nome | Pendente | |
| E-11 | RF05 | Inativar um aluno e confirmar | Pede confirmação. Status muda para inativo na tela e no banco | Pendente | |
| E-12 | RF05 | Em "Novo recibo", conferir a lista de alunos | Aluno inativo **não** aparece | Pendente | |
| E-13 | RF05 | Reativar o aluno | Aluno volta a ficar ativo e aparece na emissão | Pendente | |

#### Bloco B: Emissão e consulta de recibos

| ID | RF | Passos | Resultado esperado | Status | Evidência |
|---|---|---|---|---|---|
| E-20 | RF06, RF07 | Emitir recibo: aluno ativo, valor `150,50`, referência `Mensalidade 12/2026` | Recibo criado, número 1, valor `R$ 150,50`. Redireciona para a visualização | Pendente | |
| E-21 | RF07 | Emitir um segundo recibo | Número 2 | Pendente | |
| E-22 | RF06 | Na aba Network, conferir o corpo do `POST` | `valorCentavos` é `15050` (inteiro) | Pendente | |
| E-23 | RF06 | Emitir com valor `0`, `-10`, vazio e `1,234` | Todos bloqueados com mensagem clara | Pendente | |
| E-24 | RF06 | Emitir sem referência | Bloqueado com mensagem clara | Pendente | |
| E-25 | RF06 | Emitir com data omitida | Data de emissão é a data de hoje | Pendente | |
| E-26 | RF08 | Abrir a lista de recibos | Colunas: número, data, aluno, referência, valor e status. Ordem decrescente por número | Pendente | |
| E-27 | RF08 | Filtrar por aluno e por status | Filtros funcionam, isolados e combinados | Pendente | |
| E-28 | RF12 | Conferir o resumo (quantidade e total) | Total confere com a soma manual dos recibos `EMITIDO` | Pendente | |
| E-29 | RF09 | Abrir um recibo | Título "RECIBO Nº 000001", aluno, valor `R$`, referência, data `dd/MM/yyyy` e assinatura | Pendente | |
| E-30 | RF09 | Abrir `recibo.html?id=99999` | Mensagem "recibo não encontrado" | Pendente | |
| E-31 | RF04 | Editar o nome do aluno depois de emitir um recibo e reabrir o recibo | O recibo mantém o nome original | Pendente | |

#### Bloco C: Impressão A4

| ID | RF | Passos | Resultado esperado | Status | Evidência |
|---|---|---|---|---|---|
| E-40 | RF10 | Na visualização do recibo, clicar em "Imprimir" | Abre a pré-visualização de impressão | Pendente | |
| E-41 | RF10 | Na pré-visualização, conferir o conteúdo | Apenas o recibo: sem menu, botões e elementos de navegação | Pendente | |
| E-42 | RF10 | Conferir o papel e as páginas | A4, em **1 página**, margens adequadas, texto legível, fundo branco | Pendente | |
| E-43 | RF10 | Salvar como PDF e abrir | Layout idêntico ao da pré-visualização | Pendente | |
| E-44 | RF10 | Imprimir um recibo cancelado (após o bloco D) | Marca "CANCELADO" visível na impressão | Pendente | |

#### Bloco D: Cancelamento lógico e histórico

| ID | RF | Passos | Resultado esperado | Status | Evidência |
|---|---|---|---|---|---|
| E-50 | RF11 | No recibo nº 2, clicar em Cancelar e deixar o motivo vazio | Bloqueado. Motivo é obrigatório | Pendente | |
| E-51 | RF11 | Cancelar o recibo nº 2 com motivo `Valor digitado incorretamente` | Pede confirmação. Status muda para `CANCELADO` | Pendente | |
| E-52 | RF11 | Reabrir o recibo nº 2 | Marca "CANCELADO", motivo e data. Número, aluno e valor inalterados | Pendente | |
| E-53 | RF08 | Voltar à lista de recibos | O recibo nº 2 **continua listado**, com badge de cancelado e valor original | Pendente | |
| E-54 | RF12 | Conferir o resumo | O total **não** inclui o recibo cancelado. A contagem de cancelados é 1 | Pendente | |
| E-55 | RF07 | Emitir um novo recibo | Recebe o número 3 (o número 2 **não** é reutilizado) | Pendente | |
| E-56 | RF11 | Tentar cancelar o recibo nº 2 de novo | Botão ausente ou erro de conflito. Estado não muda | Pendente | |
| E-57 | RF11 | Procurar qualquer opção de excluir recibo na interface | Não existe | Pendente | |

#### Bloco E: Falhas e erros

| ID | RF/RNF | Passos | Resultado esperado | Status | Evidência |
|---|---|---|---|---|---|
| E-60 | RNF05 | Parar o back-end e tentar listar alunos ou emitir recibo | Mensagem amigável (por exemplo, "Servidor indisponível"). Sem tela quebrada | Pendente | |
| E-61 | RNF05 | Religar o back-end e repetir a operação | Funciona normalmente | Pendente | |
| E-62 | RNF05 | `curl -i -X DELETE localhost:8080/api/recibos/1` | 405 com `{"erro": ...}`. Recibo continua existindo | Pendente | |
| E-63 | RNF05 | `curl -i -X POST localhost:8080/api/alunos -d '{'` | 400 com `{"erro": ...}` | Pendente | |
| E-64 | RNF05 | Provocar erro interno (por exemplo, apontar `DB_PATH` para um caminho inválido) | 500 com mensagem genérica. Sem stack trace ou SQL no navegador. Detalhe só no log | Pendente | |
| E-65 | RNF05 | Conferir o Console do navegador em todo o roteiro | Sem erros JavaScript não tratados | Pendente | |

#### Bloco F: Persistência

| ID | RNF | Passos | Resultado esperado | Status | Evidência |
|---|---|---|---|---|---|
| E-70 | RNF01 | Reiniciar o back-end e reabrir a lista de alunos e recibos | Todos os dados continuam presentes | Pendente | |
| E-71 | RNF03 | Apagar o `.db`, iniciar o back-end | Banco recriado com o esquema, vazio | Pendente | |

---

## 7. Casos de borda e de segurança

| ID | Camada | Caso | Resultado esperado |
|---|---|---|---|
| B-01 | `dao` | Buscar aluno ou recibo com ID inexistente | `null`, sem exceção (API responde 404) |
| B-02 | `controller` | Campos obrigatórios ausentes (nome, valor, referência, motivo) | `ValidacaoException` (API responde 400) |
| B-03 | `controller` | Valor 0, negativo, com mais de 2 casas decimais ou acima do máximo | Rejeitado em front-end e back-end |
| B-04 | `controller` | Emitir para aluno inativo | `ConflitoException` (409) |
| B-05 | `controller` | Cancelar recibo já cancelado | `ConflitoException` (409) |
| B-06 | `dao` | Violação de `UNIQUE (numero)` por concorrência | Transação repetida (até 3 tentativas) |
| B-07 | `dao` | Falha de SQL ou de conexão | `SQLException` propagada. API responde 500 genérico |
| B-08 | `config` | `PRAGMA foreign_keys` desligado por esquecimento | Teste I-02 falha, impedindo o merge |
| B-09 | `http` | Corpo vazio em rota que exige JSON | 400 |
| B-10 | `http` | Parâmetro numérico inválido (`/api/alunos/abc`, `?ativo=talvez`) | 400 ou 404, nunca 500 |
| B-11 | `http` | Corpo grande ou com caracteres especiais e emojis | Tratado em UTF-8 sem erro |
| B-12 | Segurança | **SQL injection:** nome de aluno `x'); DROP TABLE aluno;--` | Gravado como texto literal. Tabela intacta (`PreparedStatement`) |
| B-13 | Segurança | **XSS:** nome de aluno `<b>teste</b><img src=x onerror=alert(1)>` | Exibido como texto literal nas telas e na impressão, sem executar script |
| B-14 | Interface | Duplo clique em "Emitir" | Apenas um recibo criado (botão desabilitado durante o envio) |
| B-15 | Interface | Recarregar a página de recibo (F5) | Mesma tela, mesmo recibo |
| B-16 | Interface | Nomes muito longos (120 caracteres) em tabela e recibo | Layout não quebra nem sai da folha A4 |
| B-17 | Impressão | Referência longa (200 caracteres) no recibo | Quebra de linha correta, mantém 1 página A4 |

---

## 8. Matriz de rastreabilidade

Relaciona cada requisito aos testes que o verificam.

| Requisito | Unitário | Integração | Manual |
|---|---|---|---|
| RF01 Cadastrar aluno | U-01 a U-06 | I-03, I-08, H-03 a H-05 | E-01 a E-04 |
| RF02 Listar, buscar e filtrar | n/a | I-05, I-06, H-09 | E-05 a E-07 |
| RF03 Consultar aluno | U-07 | I-04, H-06 | E-08, E-09 |
| RF04 Editar aluno | U-07 | I-07, I-22, H-07 | E-10, E-31 |
| RF05 Inativar e reativar | U-07 | I-07, H-08 | E-11 a E-13 |
| RF06 Emitir recibo | U-08 a U-14 | I-09, I-11, H-10 a H-12 | E-20, E-22 a E-25 |
| RF07 Numeração sequencial | n/a | I-12 a I-15 | E-20, E-21, E-55 |
| RF08 Listar recibos | n/a | I-23, H-13 | E-26, E-27, E-53 |
| RF09 Consultar recibo | n/a | H-14 | E-29, E-30 |
| RF10 Imprimir em A4 | n/a | n/a | E-40 a E-44 |
| RF11 Cancelar recibo | U-15 a U-18 | I-16 a I-21, H-15 a H-18 | E-50 a E-57 |
| RF12 Resumo e total | n/a | I-24, I-25, H-22 | E-28, E-54 |
| RNF01 Integridade | n/a | I-02, I-09, I-10, I-18 a I-21 | E-62, E-70 |
| RNF02 Precisão monetária | U-20 a U-26 | I-11 | E-22, E-23 |
| RNF03 Portabilidade | n/a | I-01 | E-71 |
| RNF04 Usabilidade e impressão | n/a | n/a | E-40 a E-43, B-16, B-17 |
| RNF05 Erros e validação | U-01 a U-18 | H-02, H-04, H-16, H-20 | E-60 a E-65 |
| RNF06 Desempenho | n/a | (verificação pontual na M3) | E-26 com seed volumoso |
| RNF07 Manutenibilidade | Todos | Todos | Revisão de código |

---

## 9. Critérios de qualidade e pronto para avançar

### 9.1 Definição de pronto de uma issue (`Done`)

Uma issue só é movida para `Done` quando:

- [ ] Todos os critérios de aceite da issue estão marcados.
- [ ] O código compila e `mvn -B verify` passa localmente (issues de back-end).
- [ ] Existem testes automatizados para o que foi criado ou alterado no back-end (DAO, controller e/ou handler), cobrindo o caminho feliz e pelo menos um caso de erro.
- [ ] Para issues de front-end: os cenários manuais correspondentes (seção 6) foram executados, com status e evidência preenchidos.
- [ ] O Console do navegador não mostra erros.
- [ ] SQL apenas com `PreparedStatement`. Nenhum `DELETE FROM recibo`. Nenhum `double` ou `float` em dinheiro.
- [ ] A documentação em `docs/` foi atualizada, se houve mudança de requisito, contrato ou decisão.
- [ ] Commit ou pull request com `Closes #N` e CI verde.

### 9.2 Condições mínimas para mesclar um pull request (M1 em diante)

- CI verde (`ci.yml` e `quality-gates.yml`: build, testes e Checkstyle).
- Checklist do `pull_request_template.md` preenchido.
- Diff revisado pelo próprio autor antes do merge.
- Pull requests do Dependabot só são mesclados com o CI verde.

### 9.3 Critérios de saída do `MVP v1.0` (release `v1.0.0`)

| Critério | Meta |
|---|---|
| Testes automatizados | 100% dos testes passando, nenhum `@Disabled` sem issue |
| Cenários manuais prioritários (`P1`) | 100% com status `Passou` e evidência registrada |
| Casos de borda da seção 7 | Todos executados. Falhas viraram issues `[Bug]` |
| Bugs `type: bug` de prioridade `P1 - High` | Nenhum aberto |
| Cobertura dos requisitos | Todos os RF e RNF com pelo menos um teste na matriz da seção 8 |
| Impressão A4 | Recibo emitido e recibo cancelado conferidos em PDF e, se possível, em papel |
| Documentação | `README.md` permite que outra pessoa execute o sistema seguindo apenas o texto |

Meta de cobertura: sem percentual numérico obrigatório no MVP. A referência é **toda regra de negócio e todo método de DAO ter ao menos um teste de caminho feliz e um de erro**. Um percentual de cobertura (por exemplo, com JaCoCo) pode ser adotado depois.

### 9.4 Tratamento de falhas encontradas

1. Registrar um `[Bug]` com passos para reproduzir, resultado esperado e obtido (template `bug.yml`).
2. Corrigir e criar o teste que reproduz o defeito (automatizado, quando possível, ou cenário novo no roteiro manual).
3. Reexecutar o cenário e atualizar status e evidência.

---

## 10. Evolução após o MVP v1.0

| Evolução | Quando | Observação |
|---|---|---|
| Medição de cobertura (JaCoCo) com limite mínimo no CI | Após a `v1.0.0` | Definir um piso realista (por exemplo, 70% em `controller` e `dao`) e elevar aos poucos |
| Testes automatizados de interface (Playwright) | Quando o front-end crescer ou regressões visuais se repetirem | Cobrir o fluxo emitir, visualizar, imprimir e cancelar |
| Testes de `format.js` automatizados (por exemplo, `node:test`) | Se a lógica de formatação crescer | Evita adicionar bundler ao front-end |
| Verificação de impressão em PDF automatizada | Se houver mudanças frequentes em `print.css` | Comparação visual de PDF gerado |
| Teste de carga leve (1.000 alunos e 5.000 recibos) | Na validação do RNF06 ou se a lentidão for percebida | Usar o `seed` ampliado e medir os tempos da seção 5 dos requisitos |
| Testes de migração de esquema | Quando existirem dados reais e migrações versionadas | Exige nova ADR de estratégia de migração |
| Testes de segurança adicionais | Se o sistema sair do uso local | Autenticação, autorização e proteção da API |
| Matriz de navegadores ampliada | Se houver usuários em outros navegadores | Safari e navegadores móveis |
| Testes de contrato da API | Se surgir um segundo cliente da API | Validar `docs/architecture/api-contract.md` automaticamente |

---

## 11. Documentos relacionados

- Requisitos, RF, RNF e modelo de dados: `docs/requirements/software-requirements.md`.
- Arquitetura, camadas e fluxo de requisição: `docs/architecture/architecture.md`.
- Contrato da API (rotas, JSON e status): `docs/architecture/api-contract.md` (a criar).
- Decisões técnicas: `docs/decisions/` (ADR-001 a ADR-004 criadas; ADR-005 e ADR-006 na fase M1).
- Fluxo de contribuição e definição de `Done`: `docs/contributing/workflow.md` (a criar).