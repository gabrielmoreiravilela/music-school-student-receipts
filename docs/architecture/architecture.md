# Arquitetura

> **Projeto:** Music School Student Receipts
> **Versão do documento:** 1.0
> **Milestone:** `MVP v1.0`
> **Última atualização:** 2026-12-02

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Arquitetura em camadas](#2-arquitetura-em-camadas)
3. [Fluxo completo de uma requisição](#3-fluxo-completo-de-uma-requisição)
4. [Estrutura de pastas do repositório](#4-estrutura-de-pastas-do-repositório)
5. [Configuração e execução](#5-configuração-e-execução)
6. [Regras de dependência entre camadas](#6-regras-de-dependência-entre-camadas)
7. [Documentos relacionados](#7-documentos-relacionados)

---

## 1. Visão geral

O sistema é um **monorepo** com três partes independentes que se comunicam por contratos explícitos:

| Parte | Tecnologia | Comunicação |
|---|---|---|
| Front-end | HTML5, CSS3 e JavaScript puro | Fala com o back-end por HTTP/JSON (`fetch`) |
| Back-end | Java 17, Maven, JDBC, `HttpServer` do JDK e Gson | Expõe uma API REST em JSON e acessa o banco por JDBC |
| Banco de dados | SQLite (arquivo local) | Acessado apenas pela camada `dao` |

Visão de alto nível:

```text
+----------------------+        HTTP / JSON         +---------------------------------------+
|  Navegador           |  ------------------------>  |  Back-end Java (processo único)       |
|  HTML + CSS + JS     |  <------------------------  |  http -> controller -> dao -> JDBC    |
|  (fetch)             |     localhost:8080/api      |                                       |
+----------------------+                             +-------------------+-------------------+
                                                                         |
                                                                         | JDBC (sqlite-jdbc)
                                                                         v
                                                              +----------------------+
                                                              |  SQLite (arquivo .db) |
                                                              |  tabelas aluno/recibo |
                                                              +----------------------+
```

Princípios que guiam a arquitetura:

- **Separação de responsabilidades:** cada camada faz uma coisa e só conhece a camada imediatamente abaixo.
- **SQL em um único lugar:** somente as classes `dao` escrevem SQL, sempre com `PreparedStatement`.
- **Regras de negócio em um único lugar:** somente os `controller` validam e decidem.
- **Dinheiro em centavos:** o back-end só trafega inteiros (`long`). A formatação `R$` é exclusiva do front-end.
- **Recibo nunca é apagado:** a API não expõe exclusão e o código não contém `DELETE FROM recibo`.
- **Simplicidade:** sem frameworks, para que o fluxo requisição -> resposta fique visível no código.

---

## 2. Arquitetura em camadas

### 2.1 Diagrama das camadas

```text
+===========================================================================+
| CAMADA 1 - APRESENTAÇÃO (frontend/)                                       |
|   HTML5 (estrutura)  |  CSS3 (estilo + @media print)  |  JS (fetch/DOM)   |
+===========================================================================+
                    |  HTTP/JSON (contrato: api-contract.md)  ^
                    v                                         |
+===========================================================================+
| CAMADA 2 - HTTP / API (br.com.recibos.http)                               |
|   Servidor, Roteador, Handlers, JsonUtil, CORS, mapeamento de erros       |
+===========================================================================+
                    |  chamadas Java (tipos do model)         ^
                    v                                         |
+===========================================================================+
| CAMADA 3 - NEGÓCIO (br.com.recibos.controller)                            |
|   Validações, regras de negócio, exceções de domínio                      |
+===========================================================================+
                    |  chamadas Java (tipos do model)         ^
                    v                                         |
+===========================================================================+
| CAMADA 4 - ACESSO A DADOS (br.com.recibos.dao + config.Conexao)           |
|   SQL, PreparedStatement, transações, mapeamento ResultSet <-> model      |
+===========================================================================+
                    |  JDBC                                   ^
                    v                                         |
+===========================================================================+
| CAMADA 5 - PERSISTÊNCIA (database/ + arquivo .db)                         |
|   SQLite: tabelas, PK/FK, UNIQUE, CHECK, índices, gatilhos                |
+===========================================================================+

        br.com.recibos.model (Aluno, Recibo, StatusRecibo) é transversal:
        é usado por http, controller e dao, e não depende de nenhuma delas.
```

### 2.2 Camada 1: Apresentação (`frontend/`)

| Item | Definição |
|---|---|
| **Tecnologia** | HTML5, CSS3 e JavaScript puro, sem etapa de build. |
| **Responsabilidades** | Renderizar telas, capturar entradas, validação de conveniência (HTML5 `required`, formato de valor), chamar a API com `fetch`, exibir sucesso e erro, formatar valores (`R$`) e datas (`dd/MM/yyyy`), gerar o layout de impressão A4 (`@media print`, `window.print()`). |
| **Arquivos-chave** | `js/api.js` (único ponto que usa `fetch`), `js/format.js` (único ponto de conversão centavos <-> reais), `css/print.css`. |
| **Pode conhecer** | O contrato da API (`docs/architecture/api-contract.md`). |
| **Não pode** | Conhecer SQL, nomes de tabelas ou detalhes do banco. Calcular número de recibo. Decidir regras de negócio como a de aluno ativo (apenas refletir o que a API responde). Tratar dinheiro como `float` ao enviar (sempre inteiro em centavos). |

A validação no front-end existe para melhorar a experiência. A **validação definitiva é sempre a do back-end** (RNF05).

### 2.3 Camada 2: HTTP / API (`br.com.recibos.http`)

| Item | Definição |
|---|---|
| **Tecnologia** | `com.sun.net.httpserver.HttpServer` do JDK e Gson. |
| **Responsabilidades** | Subir o servidor na porta configurada, rotear por método e caminho, extrair parâmetros (`{id}`, query string), ler o corpo JSON e convertê-lo em objetos, chamar o `controller`, serializar a resposta em JSON, definir o status HTTP, aplicar CORS e responder ao preflight `OPTIONS`, traduzir exceções em respostas de erro padronizadas. |
| **Classes** | `Servidor`, `Roteador`, `AlunoHandler`, `ReciboHandler`, `JsonUtil`, `ErroResposta`, `CorsFilter`. |
| **Pode conhecer** | `controller` e `model`. |
| **Não pode** | Conter regras de negócio, escrever SQL, abrir `Connection` ou acessar `dao` diretamente. Expor stack trace ao cliente. |

Mapeamento de exceções para status HTTP (formato do corpo: `{"erro": "mensagem"}`):

| Exceção / situação | Status HTTP |
|---|---|
| Sucesso de leitura ou atualização | `200 OK` |
| Sucesso de criação (cadastro, emissão) | `201 Created` |
| `ValidacaoException`, JSON inválido, parâmetro inválido | `400 Bad Request` |
| `NaoEncontradoException`, rota inexistente | `404 Not Found` |
| Método não permitido (por exemplo, `DELETE /api/recibos/{id}`) | `405 Method Not Allowed` |
| `ConflitoException` (aluno inativo, recibo já cancelado, CPF duplicado) | `409 Conflict` |
| `SQLException` e qualquer exceção inesperada | `500 Internal Server Error`, com mensagem genérica. O detalhe vai apenas para o log. |

### 2.4 Camada 3: Negócio (`br.com.recibos.controller`)

| Item | Definição |
|---|---|
| **Responsabilidades** | Validar dados (nome, e-mail, CPF, valor, referência, motivo), aplicar regras (emitir só para aluno **ativo**, cancelar só recibo `EMITIDO`, data padrão = hoje, copiar o nome do aluno para o recibo), orquestrar chamadas aos DAOs e lançar exceções de domínio. |
| **Classes** | `AlunoController`, `ReciboController`, `ValidacaoException`, `NaoEncontradoException`, `ConflitoException`. |
| **Pode conhecer** | `dao` e `model`. |
| **Não pode** | Conhecer HTTP (`HttpExchange`, status, cabeçalhos, JSON). Escrever SQL. Abrir ou fechar `Connection`. |

Convenção: o `dao` devolve `null` quando um registro não existe. O `controller` converte esse `null` em `NaoEncontradoException`. Assim a API responde 404 e o `dao` permanece simples.

### 2.5 Camada 4: Acesso a dados (`br.com.recibos.dao` e `config.Conexao`)

| Item | Definição |
|---|---|
| **Tecnologia** | JDBC (`sqlite-jdbc`). |
| **Responsabilidades** | Executar todo o SQL com `PreparedStatement` (sem concatenar valores), mapear `ResultSet` <-> `model`, controlar transações, gerar o número sequencial do recibo, realizar o cancelamento lógico, devolver `null` para "não encontrado" e lista vazia para "sem resultados". |
| **Classes** | `AlunoDAO`, `ReciboDAO` e `Conexao` (fábrica de `Connection`). |
| **Pode conhecer** | `model` e o JDBC. |
| **Não pode** | Conter regras de negócio (por exemplo, decidir se o aluno pode receber recibo), conhecer HTTP ou JSON, lançar exceções de domínio. Manter `Connection` aberta fora do método que a abriu. |

Regras de implementação:

- Cada método abre uma `Connection` com `try-with-resources` e a fecha ao terminar (não há conexão compartilhada).
- `Conexao` executa `PRAGMA foreign_keys=ON` em **toda** conexão, porque o SQLite o mantém desligado por padrão.
- Operações com mais de uma instrução (a emissão: ler `MAX(numero)` e fazer `INSERT`) usam `setAutoCommit(false)`, `commit` e `rollback`, restaurando o `autoCommit` ao final.
- O DAO propaga `SQLException`. Ela só é tratada na camada HTTP.

### 2.5.1 Modelo (`br.com.recibos.model`)

| Item | Definição |
|---|---|
| **Classes** | `Aluno`, `Recibo`, `StatusRecibo` (enum). |
| **Responsabilidades** | Representar os dados do domínio como POJOs (atributos, getters, setters, `toString()`). |
| **Não pode** | Conter SQL, regras de negócio ou dependência de outras camadas. |

O mapeamento coluna <-> atributo está em `docs/requirements/software-requirements.md` (seção 7).

### 2.6 Camada 5: Persistência (`database/` e arquivo `.db`)

| Item | Definição |
|---|---|
| **Tecnologia** | SQLite, em um arquivo local (por padrão `data/recibos.db`, configurável por `DB_PATH`). |
| **Responsabilidades** | Garantir a **integridade dos dados** independentemente da aplicação: PK, FK (`ON DELETE RESTRICT`), `UNIQUE (numero)`, `CHECK` de domínio e de status, índices e gatilhos que impedem `DELETE` de recibo, alteração de campos imutáveis e reversão de cancelamento. |
| **Arquivos** | `database/schema.sql` (DDL) e `database/seed.sql` (dados de demonstração). |
| **Criação** | `Conexao` aplica `schema.sql` na primeira execução, quando o arquivo `.db` ainda não existe. |

O arquivo `.db` **não é versionado** (`*.db` no `.gitignore`).

### 2.7 Resumo das fronteiras

| O que | Onde vive | Onde **não** pode aparecer |
|---|---|---|
| SQL | `dao` (e `database/*.sql`) | `controller`, `http`, `frontend` |
| Regras de negócio | `controller` | `dao`, `http`, `frontend` |
| `HttpExchange`, status HTTP, JSON | `http` | `controller`, `dao`, `model` |
| `Connection`, `ResultSet`, `SQLException` | `dao` e `config` (a `SQLException` também é capturada no `http`) | `controller`, `model` |
| `fetch` e DOM | `frontend/js` | back-end |
| Formatação `R$` e `dd/MM/yyyy` | `frontend/js/format.js` | back-end, banco |
| Número do recibo | `ReciboDAO` (transação) | `frontend`, `controller` |

---

## 3. Fluxo completo de uma requisição

### 3.1 Diagrama de sequência (caso de sucesso: emitir recibo)

```mermaid
sequenceDiagram
    autonumber
    actor U as Secretaria
    participant F as Front-end (recibo-novo.js / api.js)
    participant H as http (Servidor, Roteador, ReciboHandler, JsonUtil)
    participant C as ReciboController
    participant A as AlunoDAO
    participant R as ReciboDAO
    participant DB as SQLite

    U->>F: Preenche aluno, valor "150,50", referência e clica em Emitir
    F->>F: paraCentavos("150,50") = 15050 e valida campos
    F->>H: POST /api/recibos (JSON: alunoId, valorCentavos, referencia, dataEmissao)
    H->>H: CorsFilter, Roteador escolhe ReciboHandler.POST
    H->>H: JsonUtil converte o corpo em objeto (400 se JSON inválido)
    H->>C: emitir(alunoId, valorCentavos, referencia, dataEmissao)
    C->>A: buscarPorId(alunoId)
    A->>DB: SELECT ... FROM aluno WHERE id = ?
    DB-->>A: linha (ou nenhuma)
    A-->>C: Aluno (ou null)
    C->>C: valida (aluno existe e está ativo, valor > 0, referência, data padrão = hoje)
    C->>R: emitir(Recibo com alunoNome copiado)
    R->>DB: BEGIN
    R->>DB: SELECT COALESCE(MAX(numero),0)+1 FROM recibo
    R->>DB: INSERT INTO recibo (...) VALUES (?, ...)
    R->>DB: COMMIT
    DB-->>R: id gerado
    R-->>C: Recibo (id e numero preenchidos)
    C-->>H: Recibo
    H->>H: JsonUtil serializa, status 201, Content-Type application/json
    H-->>F: 201 Created + JSON do recibo
    F->>F: redireciona para recibo.html?id=...
    F->>H: GET /api/recibos/{id}
    H-->>F: 200 OK + JSON
    F-->>U: Exibe o recibo formatado e o botão Imprimir
```

### 3.2 Passo a passo

**Etapa 1: interação no front-end**

1. A secretaria preenche o formulário e confirma.
2. O JavaScript valida (campos obrigatórios, formato do valor) e converte o valor digitado em reais para centavos (`paraCentavos`).
3. `api.js` chama `fetch('http://localhost:8080/api/recibos', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(...) })`.
4. Como a página é servida de origem diferente da API (arquivo local ou outra porta), o navegador pode enviar antes uma requisição de **preflight** `OPTIONS`.

**Etapa 2: camada HTTP**

5. O `HttpServer` recebe a conexão e entrega a requisição a uma thread do executor.
6. O `CorsFilter` responde ao `OPTIONS` (204) e adiciona `Access-Control-Allow-Origin/Methods/Headers` às respostas.
7. O `Roteador` compara método e caminho com a tabela de rotas, extrai `{id}` quando houver e escolhe o handler. Caminho desconhecido gera 404 e método não suportado gera 405.
8. O handler lê o corpo (UTF-8) e o `JsonUtil` converte o JSON para um objeto. JSON malformado gera `400`.

**Etapa 3: negócio**

9. O handler chama o método do `controller`, passando tipos Java simples ou objetos do `model`.
10. O `controller` valida a entrada e aplica as regras. Ele consulta o aluno pelo `AlunoDAO` e verifica se existe e se está ativo. Ele define a data padrão e copia o nome do aluno para o recibo.
11. Se uma regra falhar, o `controller` lança `ValidacaoException` (400), `NaoEncontradoException` (404) ou `ConflitoException` (409) **antes** de qualquer escrita.

**Etapa 4: acesso a dados**

12. O `ReciboDAO.emitir` abre uma `Connection` (`Conexao.obter()`, com FK ativa) e desliga o `autoCommit`.
13. Na mesma transação: lê `MAX(numero) + 1` e faz o `INSERT` com status `EMITIDO`.
14. Em caso de sucesso, faz `commit` e recupera o `id` gerado. Em caso de falha, faz `rollback` e **nenhum número é consumido**. Se o `UNIQUE (numero)` for violado por concorrência, repete a transação (até 3 tentativas).
15. O DAO fecha a conexão (`try-with-resources`) e devolve o `Recibo` com `id` e `numero`.

**Etapa 5: persistência**

16. O SQLite aplica as restrições (FK, `UNIQUE`, `CHECK` de valor e status) e grava no arquivo.

**Etapa 6: resposta**

17. O `Recibo` sobe pelas camadas até o handler, que o serializa com `JsonUtil` e responde `201 Created` com `Content-Type: application/json; charset=utf-8`.
18. O front-end recebe a resposta, lê o JSON e redireciona para `recibo.html?id=...`. A tela busca o recibo (`GET /api/recibos/{id}`) e o renderiza com `formatarCentavos`, número com zeros à esquerda e o botão **Imprimir** (`window.print()`).

### 3.3 Fluxo de erro

```text
Falha em qualquer etapa
        |
        +--> Validação/regra no controller --> ValidacaoException/NaoEncontrada/Conflito
        |                                               |
        +--> SQLException no dao ----------------------+--> sobe até o handler
        |                                               |
        +--> JSON inválido / rota inexistente ----------+
                                                        v
                                 Handler mapeia para status + {"erro": "mensagem"}
                                                        |
                                                        v
                         api.js: !res.ok --> lança Error(erro da API)
                                                        |
                                                        v
                         Tela exibe a mensagem ao usuário (sem stack trace)
```

| Situação | Origem | Resposta |
|---|---|---|
| Valor 0 ou negativo, referência vazia, JSON malformado | `controller` / `http` | `400` + `{"erro": "..."}` |
| Aluno ou recibo inexistente, rota desconhecida | `controller` / `http` | `404` + `{"erro": "..."}` |
| `DELETE /api/recibos/{id}` | `Roteador` | `405` + `{"erro": "..."}` |
| Emitir para aluno inativo, cancelar recibo já cancelado, CPF repetido | `controller` | `409` + `{"erro": "..."}` |
| Falha de SQL, disco ou conexão | `dao` -> `http` | `500` + mensagem genérica (detalhe só no log) |
| Back-end desligado | rede | `fetch` rejeita. O `api.js` exibe "Servidor indisponível". |

### 3.4 Fluxo de leitura simples (consultar recibo)

```text
fetch GET /api/recibos/42
   -> Roteador (ReciboHandler.GET com id=42)
   -> ReciboController.buscar(42)
   -> ReciboDAO.buscarPorId(42)          -- SELECT ... WHERE id = ?
   -> Recibo ou null
   -> controller: null vira NaoEncontradoException
   -> handler: 200 + JSON   |   404 + {"erro": "Recibo não encontrado"}
```

### 3.5 Fluxo de cancelamento lógico

```text
fetch POST /api/recibos/42/cancelar   body: {"motivo": "Valor digitado incorretamente"}
   -> ReciboHandler
   -> ReciboController.cancelar(42, motivo)
        - motivo vazio                       -> ValidacaoException (400)
        - recibo inexistente                 -> NaoEncontradoException (404)
        - recibo já CANCELADO                -> ConflitoException (409)
   -> ReciboDAO.cancelar(42, motivo)
        UPDATE recibo
           SET status='CANCELADO', motivo_cancelamento=?, cancelado_em=?
         WHERE id=? AND status='EMITIDO'     -- a linha NÃO é apagada
   -> 200 + recibo atualizado (número, valor e aluno inalterados)
```

---

## 4. Estrutura de pastas do repositório

### 4.1 Árvore

```text
music-school-student-receipts/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── config.yml
│   │   ├── task.yml
│   │   ├── feature.yml
│   │   ├── bug.yml
│   │   └── docs.yml
│   ├── workflows/
│   │   ├── ci.yml
│   │   └── quality-gates.yml
│   ├── dependabot.yml
│   └── pull_request_template.md
├── .vscode/
│   ├── settings.json
│   ├── extensions.json
│   └── launch.json
├── backend/
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── config/
│   │   └── checkstyle.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   └── src/
│       ├── main/java/br/com/recibos/
│       │   ├── Main.java
│       │   ├── config/        Conexao.java
│       │   ├── model/         Aluno.java, Recibo.java, StatusRecibo.java
│       │   ├── dao/           AlunoDAO.java, ReciboDAO.java
│       │   ├── controller/    AlunoController.java, ReciboController.java,
│       │   │                  ValidacaoException.java, NaoEncontradoException.java,
│       │   │                  ConflitoException.java
│       │   └── http/          Servidor.java, Roteador.java, CorsFilter.java,
│       │                      AlunoHandler.java, ReciboHandler.java,
│       │                      JsonUtil.java, ErroResposta.java
│       └── test/java/br/com/recibos/
│           ├── config/        ConexaoTest.java
│           ├── dao/           AlunoDAOTest.java, ReciboDAOTest.java
│           └── controller/    AlunoControllerTest.java, ReciboControllerTest.java
├── database/
│   ├── schema.sql
│   └── seed.sql
├── docs/
│   ├── architecture/
│   │   ├── architecture.md
│   │   └── api-contract.md
│   ├── contributing/
│   │   └── workflow.md
│   ├── decisions/
│   │   ├── ADR-001-monorepo.md
│   │   ├── ADR-002-frontend-html-css-js.md
│   │   ├── ADR-003-backend-java-jdbc.md
│   │   ├── ADR-004-database-sqlite.md
│   │   ├── ADR-005-receipt-numbering-and-cancellation.md
│   │   └── ADR-006-money-in-cents.md
│   ├── requirements/
│   │   └── software-requirements.md
│   ├── testing/
│   │   └── test-strategy.md
│   └── assets/screenshots/
├── frontend/
│   ├── css/
│   │   ├── style.css
│   │   └── print.css
│   ├── js/
│   │   ├── api.js
│   │   ├── format.js
│   │   ├── alunos.js
│   │   ├── aluno-form.js
│   │   ├── recibo-novo.js
│   │   ├── recibos.js
│   │   └── recibo-view.js
│   ├── index.html
│   ├── alunos.html
│   ├── aluno-form.html
│   ├── recibo-novo.html
│   ├── recibos.html
│   └── recibo.html
├── .editorconfig
├── .env.example
├── .gitattributes
├── .gitignore
├── CHANGELOG.md
└── README.md
```

Alguns arquivos ainda não existem. Eles são criados nas issues indicadas no plano e este documento descreve o estado-alvo do `MVP v1.0`.

### 4.2 Papel de cada pasta e arquivo

#### Raiz

| Item | Papel |
|---|---|
| `README.md` | Porta de entrada: objetivo, stack, como rodar e links para `docs/`. |
| `CHANGELOG.md` | Histórico de versões (criado na release `v1.0.0`). |
| `.gitignore` | Exclui `target/`, `*.db`, `.env`, arquivos de IDE e temporários. |
| `.gitattributes` | Normaliza quebras de linha (LF) e marca arquivos binários. |
| `.editorconfig` | Padroniza charset, indentação e fim de linha entre editores. |
| `.env.example` | Documenta as variáveis de ambiente (`SERVER_PORT`, `DB_PATH`, `SCHEMA_PATH`, `CORS_ALLOWED_ORIGIN`). O `.env` real não é versionado. |

#### `.github/`

| Item | Papel |
|---|---|
| `ISSUE_TEMPLATE/` | Formulários de issue (Task, Feature, Bug, Docs). |
| `pull_request_template.md` | Modelo e checklist dos pull requests. |
| `workflows/ci.yml` | Pipeline de integração contínua: compila e executa os testes (`mvn -B verify`). |
| `workflows/quality-gates.yml` | Verificações de qualidade (Checkstyle e testes). |
| `dependabot.yml` | Atualização automática de dependências (`maven` e `github-actions`). |

#### `.vscode/`

| Item | Papel |
|---|---|
| `settings.json`, `extensions.json` | Configurações e extensões recomendadas do editor. |
| `launch.json` | Configuração de execução do back-end, injetando as variáveis de ambiente. |

#### `backend/`

| Item | Papel |
|---|---|
| `pom.xml` | Build Maven: Java 17, `sqlite-jdbc`, `gson`, JUnit, Checkstyle e plugin de execução. |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven Wrapper: executa o build sem instalar o Maven. |
| `config/checkstyle.xml` | Regras de estilo de código. |
| `src/main/java/br/com/recibos/Main.java` | Ponto de entrada: lê a configuração, inicializa a `Conexao` e sobe o `Servidor`. |
| `config/` (pacote) | `Conexao`: fábrica de `Connection`, `PRAGMA foreign_keys=ON` e criação do banco na primeira execução. |
| `model/` | POJOs do domínio: `Aluno`, `Recibo` e o enum `StatusRecibo`. |
| `dao/` | Acesso a dados: único local com SQL e `PreparedStatement`. |
| `controller/` | Regras de negócio, validações e exceções de domínio. |
| `http/` | Servidor, roteador, handlers, JSON, CORS e mapeamento de erros. |
| `src/test/java/...` | Testes automatizados (JUnit 5). Os testes de DAO usam um arquivo SQLite temporário. |

Não confundir `backend/config/` (arquivos de configuração, como o Checkstyle) com o pacote Java `br.com.recibos.config` (código).

#### `frontend/`

| Item | Papel |
|---|---|
| `*.html` | Telas: início, lista e formulário de alunos, emissão, lista e visualização de recibos. |
| `css/style.css` | Estilo geral e layout responsivo. |
| `css/print.css` | `@media print`: oculta menu e botões, `@page` A4, margens do recibo. |
| `js/api.js` | Cliente HTTP único (`fetch`, base da API, tratamento de erro). |
| `js/format.js` | Formatação e conversão: centavos <-> `R$ 1.234,56` e datas. |
| `js/alunos.js`, `aluno-form.js` | Lógica das telas de aluno. |
| `js/recibo-novo.js`, `recibos.js`, `recibo-view.js` | Lógica das telas de recibo (emissão, lista, visualização e impressão). |

#### `database/`

| Item | Papel |
|---|---|
| `schema.sql` | DDL: tabelas `aluno` e `recibo`, restrições, índices e gatilhos. Fonte da verdade do esquema. |
| `seed.sql` | Dados de demonstração (alunos e recibos, incluindo um cancelado). |

#### `docs/`

| Item | Papel |
|---|---|
| `requirements/software-requirements.md` | Objetivo, escopo, RF, RNF e modelo de dados. |
| `architecture/architecture.md` | Este documento. |
| `architecture/api-contract.md` | Contrato da API: rotas, JSON, status e erros. |
| `decisions/ADR-*.md` | Registros curtos das decisões técnicas relevantes. |
| `testing/test-strategy.md` | Plano de testes manuais e casos de borda. |
| `contributing/workflow.md` | Branches, commits, rotina diária e definição de `Done`. |
| `assets/screenshots/` | Imagens usadas no README e nas evidências de teste. |

---

## 5. Configuração e execução

| Variável | Uso | Padrão sugerido |
|---|---|---|
| `SERVER_PORT` | Porta do `HttpServer` | `8080` |
| `DB_PATH` | Caminho do arquivo SQLite | `data/recibos.db` |
| `SCHEMA_PATH` | Caminho do `schema.sql` aplicado na primeira execução | `../database/schema.sql` |
| `CORS_ALLOWED_ORIGIN` | Origem permitida pelo CORS | `*` (desenvolvimento local) |

O Java não lê arquivos `.env` sozinho. O `Main`/`Servidor`/`Conexao` leem as variáveis com `System.getenv` e usam os valores padrão quando ausentes. O `launch.json` injeta as variáveis ao executar pelo VS Code.

Execução local:

1. Back-end: `mvn exec:java` (ou o Maven Wrapper) em `backend/`. Na primeira vez o banco é criado.
2. Front-end: abrir `frontend/index.html` no navegador (ou servir a pasta com um servidor estático).
3. O front-end usa `http://localhost:8080/api` como base da API, definida em `js/api.js`.

---

## 6. Regras de dependência entre camadas

Quem pode usar quem (`->` significa "pode depender de"):

```text
frontend  -> (HTTP/JSON) -> http
http      -> controller, model
controller-> dao, model
dao       -> model, config (Conexao)
config    -> (nenhuma camada de negócio)
model     -> (nenhuma)
```

Proibições, verificáveis por revisão de código e `grep`:

| Verificação | Resultado esperado |
|---|---|
| `import java.sql` fora de `dao`, `config` e `http` (apenas para capturar `SQLException`) | Nenhuma ocorrência em `controller` e `model` |
| `import com.sun.net.httpserver` fora de `http` | Nenhuma ocorrência |
| `DELETE FROM recibo` em todo o projeto | Nenhuma ocorrência |
| SQL montado por concatenação de `String` | Nenhuma ocorrência |
| `double` ou `float` representando dinheiro | Nenhuma ocorrência |
| Rota `DELETE` para recibos | Nenhuma (a API responde 405) |

Quando uma regra nova surgir, a pergunta de decisão é: "isto é sobre HTTP, sobre uma regra do negócio, sobre SQL ou sobre apresentação?". A resposta indica a camada.

---

## 7. Documentos relacionados

- Requisitos, escopo e modelo de dados: `docs/requirements/software-requirements.md`.
- Contrato da API (rotas e JSON): `docs/architecture/api-contract.md` (a criar).
- Decisões técnicas: `docs/decisions/` (ADRs a criar).
- Estratégia de testes: `docs/testing/test-strategy.md` (a criar).
- Fluxo de contribuição: `docs/contributing/workflow.md` (a criar).
- Rascunho das telas no Figma: link a ser adicionado nesta seção na issue de wireframes.