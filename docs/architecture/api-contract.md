# Contrato da API

> **Projeto:** Music School Student Receipts
> **Versão do documento:** 1.0
> **Milestone:** `MVP v1.0`
> **Última atualização:** 2026-12-04

Este documento é a fonte da verdade do contrato entre o front-end (`frontend/js/api.js`) e o back-end
(`br.com.recibos.http`). Handlers, testes de API (`H-01` a `H-22` em `docs/testing/test-strategy.md`) e telas
devem seguir exatamente o que está aqui. Mudanças na API atualizam este arquivo no mesmo pull request.

## Sumário

1. [Visão geral](#1-visão-geral)
2. [Convenções de dados](#2-convenções-de-dados)
3. [Erros e códigos HTTP](#3-erros-e-códigos-http)
4. [Recursos](#4-recursos)
5. [Resumo das rotas](#5-resumo-das-rotas)
6. [Endpoints de sistema](#6-endpoints-de-sistema)
7. [Endpoints de alunos](#7-endpoints-de-alunos)
8. [Endpoints de recibos](#8-endpoints-de-recibos)
9. [Regras de negócio refletidas na API](#9-regras-de-negócio-refletidas-na-api)
10. [Exemplo de fluxo completo](#10-exemplo-de-fluxo-completo)
11. [Rastreabilidade](#11-rastreabilidade)
12. [Documentos relacionados](#12-documentos-relacionados)

---

## 1. Visão geral

| Item | Definição |
|---|---|
| **Estilo** | API REST em JSON, sem estado, sobre HTTP |
| **URL base** | `http://localhost:{SERVER_PORT}/api` (padrão: `http://localhost:8080/api`) |
| **Porta** | Configurável pela variável de ambiente `SERVER_PORT` (padrão `8080`) |
| **Formato** | Requisições com corpo e todas as respostas usam `application/json; charset=utf-8` |
| **Codificação** | UTF-8 em corpos de requisição e resposta (acentos preservados) |
| **Autenticação** | Nenhuma no `MVP v1.0` (uso local) |
| **Versionamento** | Sem prefixo de versão no `MVP v1.0` |
| **Exclusão de recibos** | **Não existe.** Nenhuma rota `DELETE` é exposta (ver seção 3) |

### 1.1 Cabeçalhos

| Sentido | Cabeçalho | Valor |
|---|---|---|
| Requisição com corpo (`POST`, `PUT`, `PATCH` com corpo) | `Content-Type` | `application/json` |
| Resposta | `Content-Type` | `application/json; charset=utf-8` |
| Resposta de criação (`201`) | `Location` | Caminho do recurso criado, por exemplo `/api/alunos/12` |
| Resposta `405` | `Allow` | Métodos aceitos pela rota, por exemplo `Allow: GET, POST, OPTIONS` |

### 1.2 CORS

O front-end pode ser aberto por `file://` ou servido em outra porta, então o navegador trata as chamadas como
requisições de origem cruzada. O back-end responde assim (implementação em `http.CorsFilter`):

| Cabeçalho de resposta | Valor |
|---|---|
| `Access-Control-Allow-Origin` | Valor de `CORS_ALLOWED_ORIGIN` (padrão `*`, apenas para desenvolvimento local) |
| `Access-Control-Allow-Methods` | `GET, POST, PUT, PATCH, OPTIONS` (`DELETE` **não** é permitido) |
| `Access-Control-Allow-Headers` | `Content-Type` |
| `Access-Control-Max-Age` | `86400` (apenas na resposta de preflight) |

Requisições de preflight `OPTIONS` em qualquer rota existente respondem `204 No Content` **sem corpo**, com os
cabeçalhos acima. Todas as demais respostas, inclusive as de erro, também levam `Access-Control-Allow-Origin`.

---

## 2. Convenções de dados

| Tipo | Representação no JSON | Exemplo | Observação |
|---|---|---|---|
| Identificador (`id`, `alunoId`) | Número inteiro positivo | `12` | Gerado pelo banco |
| Número do recibo (`numero`) | Número inteiro positivo | `123` | O zero à esquerda (`000123`) é formatação da tela |
| Dinheiro (`valorCentavos`, `totalEmitidoCentavos`) | **Número inteiro em centavos** | `15050` (R$ 150,50) | Nunca decimal, nunca texto. A formatação `R$` é do front-end |
| Data | Texto `yyyy-MM-dd` | `"2026-12-04"` | |
| Data e hora | Texto `yyyy-MM-dd'T'HH:mm:ss`, fuso local, sempre com segundos | `"2026-12-04T10:30:00"` | |
| Booleano | `true` ou `false` | `true` | |
| Enumeração (`status`) | Texto em maiúsculas | `"EMITIDO"`, `"CANCELADO"` | |
| Ausência de valor | `null` **explícito** | `"cpf": null` | Campos opcionais sem valor **são enviados** como `null` nas respostas (o back-end serializa `null`) |

Regras gerais de entrada:

- Campos de texto são aceitos com espaços nas extremidades e **normalizados com `trim`** pelo back-end.
- Texto opcional vazio (`""` ou só espaços) é tratado como `null`.
- Campos desconhecidos no corpo da requisição são **ignorados**.
- Campos controlados pelo servidor (`id`, `ativo` na criação, `criadoEm`, `atualizadoEm`, `numero`, `alunoNome`, `status`,
  `motivoCancelamento`, `canceladoEm`) enviados pelo cliente são **ignorados**.
- Parâmetros de consulta (`?nome=`, `?ativo=`) desconhecidos são ignorados.

---

## 3. Erros e códigos HTTP

### 3.1 Formato padrão de erro

**Toda** resposta de erro (status `4xx` e `5xx`, exceto o `204` do preflight) tem este corpo:

```json
{
  "erro": "Mensagem em português, clara e sem detalhes internos."
}
```

- O campo é sempre `erro` (texto). Não há outros campos.
- A mensagem é própria para exibição ao usuário. O front-end (`api.js`) lê `erro` quando `!res.ok`.
- Erros `500` usam mensagem **genérica**. Stack trace, SQL e nomes internos **nunca** vão para o cliente. O detalhe
  fica apenas no log do servidor.

### 3.2 Códigos HTTP usados

| Código | Nome | Quando ocorre | Exemplo de mensagem (`erro`) |
|---|---|---|---|
| `200` | OK | Leitura, atualização, inativação, reativação e cancelamento concluídos | (sem erro) |
| `201` | Created | Aluno cadastrado ou recibo emitido | (sem erro) |
| `204` | No Content | Somente em respostas de preflight `OPTIONS` (CORS) | (sem corpo) |
| `400` | Bad Request | Corpo ausente ou JSON malformado, campo obrigatório ausente ou inválido, valor fora do limite, parâmetro de consulta ou identificador inválido | `"O nome do aluno é obrigatório."` |
| `404` | Not Found | Aluno ou recibo inexistente, ou **rota** inexistente | `"Aluno não encontrado."` |
| `405` | Method Not Allowed | Rota existe, mas o método HTTP não é aceito, por exemplo `DELETE /api/recibos/{id}` | `"Método DELETE não permitido para este recurso."` |
| `409` | Conflict | Operação válida, mas que viola uma regra de negócio ou de integridade: CPF já cadastrado, emissão para aluno inativo, cancelamento de recibo já cancelado | `"Recibos só podem ser emitidos para alunos ativos."` |
| `500` | Internal Server Error | Falha inesperada: erro de SQL, de conexão ou de disco | `"Erro interno do servidor. Tente novamente."` |

### 3.3 Distinção entre `400`, `404` e `409`

| Situação | Código |
|---|---|
| A **requisição em si** está errada (formato, tipo, faltou campo, valor inválido) | `400` |
| O **recurso referenciado não existe** (aluno ou recibo com aquele `id`) | `404` |
| A requisição está correta e o recurso existe, mas o **estado atual** do sistema não permite a operação | `409` |

### 3.4 Ordem de verificação

Para que o mesmo problema sempre gere o mesmo código, o back-end verifica nesta ordem e para na primeira falha:

1. Rota existe? Senão, `404`.
2. Método permitido para a rota? Senão, `405`.
3. Identificador de caminho e parâmetros de consulta válidos? Senão, `400`.
4. Corpo presente e JSON válido (quando a rota exige corpo)? Senão, `400`.
5. Campos obrigatórios e formatos válidos? Senão, `400`.
6. Recurso referenciado existe? Senão, `404`.
7. Regra de negócio e integridade? Senão, `409`.
8. Falha inesperada em qualquer etapa: `500`.

### 3.5 Mensagens de validação (referência)

| Regra | Código | Mensagem |
|---|---|---|
| Nome ausente ou em branco | `400` | `"O nome do aluno é obrigatório."` |
| Nome com mais de 120 caracteres | `400` | `"O nome do aluno deve ter no máximo 120 caracteres."` |
| E-mail em formato inválido | `400` | `"E-mail em formato inválido."` |
| CPF fora do padrão (11 dígitos numéricos) | `400` | `"O CPF deve conter exatamente 11 dígitos numéricos."` |
| Data de nascimento inválida | `400` | `"Data de nascimento inválida. Use o formato yyyy-MM-dd."` |
| CPF já cadastrado | `409` | `"Já existe um aluno cadastrado com este CPF."` |
| `alunoId` ausente ou inválido | `400` | `"O aluno é obrigatório."` |
| Valor menor ou igual a zero | `400` | `"O valor deve ser maior que zero."` |
| Valor acima do máximo (99.999.999.999 centavos) | `400` | `"O valor excede o máximo permitido."` |
| Referência ausente ou em branco | `400` | `"A referência é obrigatória."` |
| Referência com mais de 200 caracteres | `400` | `"A referência deve ter no máximo 200 caracteres."` |
| Data de emissão inválida | `400` | `"Data de emissão inválida. Use o formato yyyy-MM-dd."` |
| Aluno inexistente | `404` | `"Aluno não encontrado."` |
| Aluno inativo na emissão | `409` | `"Recibos só podem ser emitidos para alunos ativos."` |
| Recibo inexistente | `404` | `"Recibo não encontrado."` |
| Motivo do cancelamento ausente ou em branco | `400` | `"O motivo do cancelamento é obrigatório."` |
| Recibo já cancelado | `409` | `"Este recibo já está cancelado."` |
| Identificador de caminho não numérico ou menor que 1 | `400` | `"Identificador inválido."` |
| Corpo ausente ou JSON malformado | `400` | `"Corpo da requisição inválido. Envie um JSON válido."` |
| Parâmetro `ativo` diferente de `true`/`false` | `400` | `"Parâmetro 'ativo' inválido. Use true ou false."` |
| Parâmetro `status` diferente de `EMITIDO`/`CANCELADO` | `400` | `"Parâmetro 'status' inválido. Use EMITIDO ou CANCELADO."` |
| Parâmetro `alunoId` não numérico | `400` | `"Parâmetro 'alunoId' inválido."` |
| Rota inexistente | `404` | `"Rota não encontrada."` |

As mensagens acima são o texto de referência. Os testes devem verificar o **código HTTP** e a **presença** do campo
`erro`, e a mensagem exata apenas nos casos em que a tela depende dela.

---

## 4. Recursos

### 4.1 Aluno

| Campo | Tipo | Nulo? | Escrita pelo cliente | Descrição |
|---|---|---|---|---|
| `id` | inteiro | Não | Não | Identificador |
| `nome` | texto | Não | Sim (obrigatório) | 1 a 120 caracteres após `trim` |
| `cpf` | texto | Sim | Sim | Exatamente 11 dígitos numéricos, **sem pontuação**. Único entre alunos |
| `email` | texto | Sim | Sim | Formato de e-mail válido |
| `telefone` | texto | Sim | Sim | Texto livre (DDD, `+55`, espaços e hífen são aceitos) |
| `dataNascimento` | data | Sim | Sim | `yyyy-MM-dd` |
| `ativo` | booleano | Não | Não (use `inativar`/`reativar`) | Aluno novo nasce `true` |
| `criadoEm` | data e hora | Não | Não | Definido na criação |
| `atualizadoEm` | data e hora | Não | Não | Atualizado a cada edição, inativação ou reativação |

```json
{
  "id": 12,
  "nome": "Maria Souza",
  "cpf": "12345678901",
  "email": "maria@exemplo.com",
  "telefone": "(35) 99999-0000",
  "dataNascimento": "2010-05-20",
  "ativo": true,
  "criadoEm": "2026-12-04T09:00:00",
  "atualizadoEm": "2026-12-04T09:00:00"
}
```

### 4.2 Recibo

| Campo | Tipo | Nulo? | Escrita pelo cliente | Descrição |
|---|---|---|---|---|
| `id` | inteiro | Não | Não | Identificador técnico |
| `numero` | inteiro | Não | Não | Número sequencial único, gerado pelo servidor |
| `alunoId` | inteiro | Não | Sim, só na emissão | Aluno vinculado |
| `alunoNome` | texto | Não | Não | Nome do aluno **no momento da emissão** (não muda se o aluno for editado) |
| `valorCentavos` | inteiro | Não | Sim, só na emissão | De `1` a `99999999999` |
| `referencia` | texto | Não | Sim, só na emissão | 1 a 200 caracteres após `trim` |
| `dataEmissao` | data | Não | Sim (opcional), só na emissão | Padrão: data atual |
| `status` | texto | Não | Não | `EMITIDO` ou `CANCELADO` |
| `motivoCancelamento` | texto | Sim | Não (enviado em `/cancelar`) | `null` enquanto `EMITIDO` |
| `canceladoEm` | data e hora | Sim | Não | `null` enquanto `EMITIDO` |
| `criadoEm` | data e hora | Não | Não | Momento da emissão |

```json
{
  "id": 42,
  "numero": 1,
  "alunoId": 12,
  "alunoNome": "Maria Souza",
  "valorCentavos": 15050,
  "referencia": "Mensalidade 12/2026",
  "dataEmissao": "2026-12-04",
  "status": "EMITIDO",
  "motivoCancelamento": null,
  "canceladoEm": null,
  "criadoEm": "2026-12-04T10:30:00"
}
```

### 4.3 Resumo de recibos

| Campo | Tipo | Descrição |
|---|---|---|
| `quantidadeEmitidos` | inteiro | Quantidade de recibos com status `EMITIDO` |
| `totalEmitidoCentavos` | inteiro | Soma de `valorCentavos` dos recibos `EMITIDO` (cancelados **não** entram) |
| `quantidadeCancelados` | inteiro | Quantidade de recibos com status `CANCELADO` |

```json
{
  "quantidadeEmitidos": 2,
  "totalEmitidoCentavos": 30100,
  "quantidadeCancelados": 1
}
```

---

## 5. Resumo das rotas

| Método | Caminho | Descrição | Sucesso | Erros possíveis | RF |
|---|---|---|---|---|---|
| `GET` | `/api/health` | Verifica se a API está no ar | `200` | `405`, `500` | n/a |
| `GET` | `/api/alunos` | Lista alunos (busca por nome e filtro de status) | `200` | `400`, `405`, `500` | RF02 |
| `POST` | `/api/alunos` | Cadastra aluno | `201` | `400`, `409`, `500` | RF01 |
| `GET` | `/api/alunos/{id}` | Consulta aluno | `200` | `400`, `404`, `405`, `500` | RF03 |
| `PUT` | `/api/alunos/{id}` | Edita aluno | `200` | `400`, `404`, `409`, `500` | RF04 |
| `PATCH` | `/api/alunos/{id}/inativar` | Inativa aluno | `200` | `400`, `404`, `500` | RF05 |
| `PATCH` | `/api/alunos/{id}/reativar` | Reativa aluno | `200` | `400`, `404`, `500` | RF05 |
| `GET` | `/api/recibos` | Lista recibos (filtros por aluno e status) | `200` | `400`, `405`, `500` | RF08 |
| `POST` | `/api/recibos` | Emite recibo | `201` | `400`, `404`, `409`, `500` | RF06, RF07 |
| `GET` | `/api/recibos/resumo` | Resumo de quantidade e total | `200` | `400`, `405`, `500` | RF12 |
| `GET` | `/api/recibos/{id}` | Consulta recibo (dados para visualização e impressão) | `200` | `400`, `404`, `405`, `500` | RF09, RF10 |
| `POST` | `/api/recibos/{id}/cancelar` | Cancela recibo (lógico) | `200` | `400`, `404`, `409`, `500` | RF11 |

Observações:

- `OPTIONS` é aceito em todas as rotas acima (preflight CORS, `204`) e não aparece na tabela.
- **Não existem** rotas `DELETE` (nem para alunos, nem para recibos). Qualquer `DELETE` responde `405`.
- `PUT` e `PATCH` em `/api/recibos/{id}` também respondem `405`: recibos emitidos não são editáveis.
- `/api/recibos/resumo` é uma rota fixa e tem precedência sobre `/api/recibos/{id}`. `resumo` não é um identificador.

---

## 6. Endpoints de sistema

### 6.1 `GET /api/health`

Verifica se o servidor está respondendo. Não acessa o banco.

**Resposta `200 OK`**

```json
{
  "status": "ok"
}
```

---

## 7. Endpoints de alunos

### 7.1 `GET /api/alunos`: listar, buscar e filtrar (RF02)

**Parâmetros de consulta (todos opcionais)**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `nome` | texto | Busca **parcial** no nome, sem diferenciar maiúsculas de minúsculas (limitação: acentos conforme `ASCII`, ver requisitos 7.9) |
| `ativo` | `true` ou `false` | Filtra por status. **Ausente = todos** (ativos e inativos) |

Os filtros se combinam. O resultado é ordenado por `nome`.

**Exemplo:** `GET /api/alunos?nome=mar&ativo=true`

**Resposta `200 OK`**

```json
[
  {
    "id": 12,
    "nome": "Maria Souza",
    "cpf": "12345678901",
    "email": "maria@exemplo.com",
    "telefone": "(35) 99999-0000",
    "dataNascimento": "2010-05-20",
    "ativo": true,
    "criadoEm": "2026-12-04T09:00:00",
    "atualizadoEm": "2026-12-04T09:00:00"
  }
]
```

Sem resultados: `200 OK` com `[]` (nunca erro).

**Erros:** `400` (`ativo` inválido), `405`, `500`.

### 7.2 `POST /api/alunos`: cadastrar (RF01)

**Corpo da requisição**

| Campo | Obrigatório | Regra |
|---|---|---|
| `nome` | Sim | 1 a 120 caracteres após `trim` |
| `cpf` | Não | 11 dígitos numéricos, sem pontuação. Único |
| `email` | Não | Formato válido |
| `telefone` | Não | Texto livre |
| `dataNascimento` | Não | `yyyy-MM-dd` |

```json
{
  "nome": "Maria Souza",
  "cpf": "12345678901",
  "email": "maria@exemplo.com",
  "telefone": "(35) 99999-0000",
  "dataNascimento": "2010-05-20"
}
```

**Resposta `201 Created`**, cabeçalho `Location: /api/alunos/12`

```json
{
  "id": 12,
  "nome": "Maria Souza",
  "cpf": "12345678901",
  "email": "maria@exemplo.com",
  "telefone": "(35) 99999-0000",
  "dataNascimento": "2010-05-20",
  "ativo": true,
  "criadoEm": "2026-12-04T09:00:00",
  "atualizadoEm": "2026-12-04T09:00:00"
}
```

Corpo mínimo válido: `{"nome": "Maria Souza"}`. Os campos opcionais voltam como `null`.

**Erros**

| Código | Causa |
|---|---|
| `400` | Corpo ausente ou inválido, nome ausente, nome longo, e-mail ou CPF inválido, data inválida |
| `409` | CPF já cadastrado em outro aluno |
| `500` | Falha interna |

```json
{
  "erro": "O nome do aluno é obrigatório."
}
```

### 7.3 `GET /api/alunos/{id}`: consultar (RF03)

Retorna o aluno, ativo ou inativo.

**Exemplo:** `GET /api/alunos/12`

**Resposta `200 OK`:** objeto Aluno (seção 4.1).

**Erros**

| Código | Causa |
|---|---|
| `400` | `id` não numérico ou menor que 1 |
| `404` | Aluno inexistente |

```json
{
  "erro": "Aluno não encontrado."
}
```

### 7.4 `PUT /api/alunos/{id}`: editar (RF04)

**Substitui** os campos editáveis (`nome`, `cpf`, `email`, `telefone`, `dataNascimento`). Campos opcionais **omitidos**
ou vazios passam a `null`. O envio deve, portanto, ser do formulário completo. O campo `ativo` **não** é alterado
por esta rota.

```json
{
  "nome": "Maria de Souza",
  "cpf": "12345678901",
  "email": "maria.souza@exemplo.com",
  "telefone": "(35) 99999-0000",
  "dataNascimento": "2010-05-20"
}
```

**Resposta `200 OK`:** objeto Aluno atualizado, com `atualizadoEm` renovado e `criadoEm` inalterado.

Editar o aluno **não** altera `alunoNome` nos recibos já emitidos.

**Erros**

| Código | Causa |
|---|---|
| `400` | `id` inválido, corpo inválido, mesmas validações do cadastro |
| `404` | Aluno inexistente |
| `409` | CPF já usado por **outro** aluno |

### 7.5 `PATCH /api/alunos/{id}/inativar`: inativar (RF05)

Sem corpo. Define `ativo = false` e mantém a linha e todo o histórico de recibos. Operação **idempotente**: inativar
um aluno já inativo retorna `200` sem alterar o estado.

**Resposta `200 OK`:** objeto Aluno com `"ativo": false`.

**Erros:** `400` (`id` inválido), `404` (aluno inexistente).

### 7.6 `PATCH /api/alunos/{id}/reativar`: reativar (RF05)

Sem corpo. Define `ativo = true`. Idempotente.

**Resposta `200 OK`:** objeto Aluno com `"ativo": true`.

**Erros:** `400`, `404`.

> Não existe exclusão de aluno. `DELETE /api/alunos/{id}` responde `405`.

---

## 8. Endpoints de recibos

### 8.1 `POST /api/recibos`: emitir (RF06 e RF07)

**Corpo da requisição**

| Campo | Obrigatório | Regra |
|---|---|---|
| `alunoId` | Sim | Aluno existente e **ativo** |
| `valorCentavos` | Sim | Inteiro de `1` a `99999999999` |
| `referencia` | Sim | 1 a 200 caracteres após `trim` |
| `dataEmissao` | Não | `yyyy-MM-dd`. Se omitida, usa a data atual |

```json
{
  "alunoId": 12,
  "valorCentavos": 15050,
  "referencia": "Mensalidade 12/2026",
  "dataEmissao": "2026-12-04"
}
```

Corpo mínimo válido: `{"alunoId": 12, "valorCentavos": 15050, "referencia": "Mensalidade 12/2026"}`.

**Resposta `201 Created`**, cabeçalho `Location: /api/recibos/42`

```json
{
  "id": 42,
  "numero": 1,
  "alunoId": 12,
  "alunoNome": "Maria Souza",
  "valorCentavos": 15050,
  "referencia": "Mensalidade 12/2026",
  "dataEmissao": "2026-12-04",
  "status": "EMITIDO",
  "motivoCancelamento": null,
  "canceladoEm": null,
  "criadoEm": "2026-12-04T10:30:00"
}
```

**Comportamento**

- O `numero` é gerado pelo servidor (`maior número existente + 1`, na mesma transação do `INSERT`). O primeiro recibo é
  o número `1`. O cliente **não** informa o número.
- Números nunca são reutilizados nem renumerados, nem após cancelamento. Se a emissão falhar, nenhum número é consumido.
- `alunoNome` é copiado do aluno na emissão e não muda depois.
- `valorCentavos` deve ser um **inteiro JSON**. Valores como `150.5` ou `"15050"` retornam `400`.

**Erros**

| Código | Causa | Exemplo de `erro` |
|---|---|---|
| `400` | Corpo inválido, `alunoId` ausente, valor `<= 0` ou acima do máximo, valor não inteiro, referência ausente ou longa, data inválida | `"O valor deve ser maior que zero."` |
| `404` | Aluno inexistente | `"Aluno não encontrado."` |
| `409` | Aluno inativo | `"Recibos só podem ser emitidos para alunos ativos."` |
| `500` | Falha interna | `"Erro interno do servidor. Tente novamente."` |

### 8.2 `GET /api/recibos`: listar com valor e status (RF08)

**Parâmetros de consulta (todos opcionais)**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `alunoId` | inteiro | Apenas recibos desse aluno. Aluno inexistente resulta em lista vazia (`200`) |
| `status` | `EMITIDO` ou `CANCELADO` | Filtra por status. **Ausente = todos** |

Os filtros se combinam. Ordenação por `numero` **decrescente**. Recibos cancelados **permanecem na lista**, com o
valor original.

**Exemplo:** `GET /api/recibos?alunoId=12&status=EMITIDO`

**Resposta `200 OK`**

```json
[
  {
    "id": 43,
    "numero": 2,
    "alunoId": 12,
    "alunoNome": "Maria Souza",
    "valorCentavos": 15050,
    "referencia": "Mensalidade 01/2027",
    "dataEmissao": "2026-12-04",
    "status": "EMITIDO",
    "motivoCancelamento": null,
    "canceladoEm": null,
    "criadoEm": "2026-12-04T10:45:00"
  },
  {
    "id": 42,
    "numero": 1,
    "alunoId": 12,
    "alunoNome": "Maria Souza",
    "valorCentavos": 15050,
    "referencia": "Mensalidade 12/2026",
    "dataEmissao": "2026-12-04",
    "status": "EMITIDO",
    "motivoCancelamento": null,
    "canceladoEm": null,
    "criadoEm": "2026-12-04T10:30:00"
  }
]
```

Sem resultados: `200 OK` com `[]`.

**Erros:** `400` (`alunoId` ou `status` inválido), `405`, `500`.

### 8.3 `GET /api/recibos/resumo`: quantidade e total emitido (RF12)

**Parâmetros de consulta (opcionais)**

| Parâmetro | Tipo | Descrição |
|---|---|---|
| `alunoId` | inteiro | Restringe o resumo aos recibos desse aluno |

**Exemplo:** `GET /api/recibos/resumo?alunoId=12`

**Resposta `200 OK`**

```json
{
  "quantidadeEmitidos": 2,
  "totalEmitidoCentavos": 30100,
  "quantidadeCancelados": 1
}
```

- Recibos `CANCELADO` **não** entram em `totalEmitidoCentavos`.
- Sem recibos, retorna zeros (nunca erro): `{"quantidadeEmitidos": 0, "totalEmitidoCentavos": 0, "quantidadeCancelados": 0}`.
- O total é **informativo**. Não representa recebimento nem caixa.

**Erros:** `400` (`alunoId` inválido), `405`, `500`.

### 8.4 `GET /api/recibos/{id}`: consultar recibo (RF09 e RF10)

Retorna os dados usados na visualização formatada e na impressão A4.

**Exemplo:** `GET /api/recibos/42`

**Resposta `200 OK`:** objeto Recibo (seção 4.2).

**Exemplo de recibo cancelado**

```json
{
  "id": 44,
  "numero": 3,
  "alunoId": 12,
  "alunoNome": "Maria Souza",
  "valorCentavos": 9900,
  "referencia": "Material didático",
  "dataEmissao": "2026-12-04",
  "status": "CANCELADO",
  "motivoCancelamento": "Valor digitado incorretamente",
  "canceladoEm": "2026-12-04T11:10:00",
  "criadoEm": "2026-12-04T11:00:00"
}
```

**Erros**

| Código | Causa |
|---|---|
| `400` | `id` não numérico ou menor que 1 |
| `404` | Recibo inexistente (`"Recibo não encontrado."`) |
| `405` | Método diferente de `GET` e `OPTIONS` (por exemplo, `DELETE`) |

### 8.5 `POST /api/recibos/{id}/cancelar`: cancelar sem apagar (RF11)

**Corpo da requisição**

| Campo | Obrigatório | Regra |
|---|---|---|
| `motivo` | Sim | Texto não vazio após `trim` |

```json
{
  "motivo": "Valor digitado incorretamente"
}
```

**Resposta `200 OK`:** objeto Recibo com `"status": "CANCELADO"`, `motivoCancelamento` e `canceladoEm` preenchidos.
`numero`, `alunoId`, `alunoNome`, `valorCentavos`, `referencia`, `dataEmissao` e `criadoEm` permanecem **idênticos** aos da emissão.

```json
{
  "id": 44,
  "numero": 3,
  "alunoId": 12,
  "alunoNome": "Maria Souza",
  "valorCentavos": 9900,
  "referencia": "Material didático",
  "dataEmissao": "2026-12-04",
  "status": "CANCELADO",
  "motivoCancelamento": "Valor digitado incorretamente",
  "canceladoEm": "2026-12-04T11:10:00",
  "criadoEm": "2026-12-04T11:00:00"
}
```

**Erros**

| Código | Causa | Exemplo de `erro` |
|---|---|---|
| `400` | `id` inválido, corpo inválido, `motivo` ausente ou em branco | `"O motivo do cancelamento é obrigatório."` |
| `404` | Recibo inexistente | `"Recibo não encontrado."` |
| `409` | Recibo já cancelado | `"Este recibo já está cancelado."` |
| `500` | Falha interna | `"Erro interno do servidor. Tente novamente."` |

> O cancelamento é **irreversível**: não existe rota para reativar um recibo.

---

## 9. Regras de negócio refletidas na API

| # | Regra | Onde aparece |
|---|---|---|
| R1 | Recibos nunca são excluídos. Cancelar muda o status e mantém o registro. | Não há `DELETE`. Seção 8.5 |
| R2 | Número do recibo é sequencial, único, gerado pelo servidor e nunca reutilizado. | Seção 8.1 |
| R3 | Dinheiro trafega como inteiro em centavos. | Seção 2 |
| R4 | Só se emite recibo para aluno existente e **ativo**. | Seção 8.1 (`404` e `409`) |
| R5 | O recibo guarda o nome do aluno da emissão, imutável. | Seções 4.2 e 7.4 |
| R6 | Aluno não é excluído, apenas inativado. O histórico de recibos permanece. | Seções 7.5 e 7.6 |
| R7 | Só recibo `EMITIDO` pode ser cancelado, e o motivo é obrigatório. | Seção 8.5 |
| R8 | Recibos cancelados continuam nas listagens, mas não entram no total. | Seções 8.2 e 8.3 |
| R9 | Erros usam sempre `{"erro": "..."}`. `500` nunca expõe detalhes internos. | Seção 3 |
| R10 | Entradas de texto são normalizadas (`trim`), e texto opcional vazio vira `null`. | Seção 2 |

---

## 10. Exemplo de fluxo completo

Com a API em `http://localhost:8080`.

```bash
# 1. Verificar a API
curl -i http://localhost:8080/api/health

# 2. Cadastrar um aluno (201)
curl -i -X POST http://localhost:8080/api/alunos \
  -H "Content-Type: application/json" \
  -d '{"nome": "Maria Souza", "cpf": "12345678901"}'

# 3. Emitir um recibo de R$ 150,50 (201, numero = 1)
curl -i -X POST http://localhost:8080/api/recibos \
  -H "Content-Type: application/json" \
  -d '{"alunoId": 1, "valorCentavos": 15050, "referencia": "Mensalidade 12/2026"}'

# 4. Consultar o recibo e listar (200)
curl -i http://localhost:8080/api/recibos/1
curl -i "http://localhost:8080/api/recibos?alunoId=1&status=EMITIDO"

# 5. Cancelar o recibo sem apagá-lo (200)
curl -i -X POST http://localhost:8080/api/recibos/1/cancelar \
  -H "Content-Type: application/json" \
  -d '{"motivo": "Valor digitado incorretamente"}'

# 6. Cancelar de novo (409)
curl -i -X POST http://localhost:8080/api/recibos/1/cancelar \
  -H "Content-Type: application/json" \
  -d '{"motivo": "Outra tentativa"}'

# 7. Tentar excluir o recibo (405, o recibo continua existindo)
curl -i -X DELETE http://localhost:8080/api/recibos/1

# 8. Resumo (cancelado não entra no total)
curl -i http://localhost:8080/api/recibos/resumo
```

---

## 11. Rastreabilidade

| Requisito | Rotas |
|---|---|
| RF01 Cadastrar aluno | `POST /api/alunos` |
| RF02 Listar, buscar e filtrar alunos | `GET /api/alunos` |
| RF03 Consultar aluno | `GET /api/alunos/{id}` |
| RF04 Editar aluno | `PUT /api/alunos/{id}` |
| RF05 Inativar e reativar aluno | `PATCH /api/alunos/{id}/inativar`, `PATCH /api/alunos/{id}/reativar` |
| RF06 Emitir recibo | `POST /api/recibos` |
| RF07 Numeração sequencial única | `POST /api/recibos` (campo `numero` da resposta) |
| RF08 Listar recibos com valor e status | `GET /api/recibos` |
| RF09 Consultar recibo formatado | `GET /api/recibos/{id}` |
| RF10 Imprimir em A4 | `GET /api/recibos/{id}` (dados), impressão feita no front-end |
| RF11 Cancelar recibo | `POST /api/recibos/{id}/cancelar` |
| RF12 Resumo e total emitido | `GET /api/recibos/resumo` |
| RNF05 Erros padronizados | Seção 3 |

Os cenários de teste correspondentes estão em `docs/testing/test-strategy.md` (`H-01` a `H-22`).

---

## 12. Documentos relacionados

- Requisitos, RF, RNF e modelo de dados: `docs/requirements/software-requirements.md`.
- Arquitetura, camadas e fluxo de requisição: `docs/architecture/architecture.md`.
- Estratégia de testes (cenários `H-xx` da API): `docs/testing/test-strategy.md`.
- Decisões técnicas: `docs/decisions/` (ADR-001 a ADR-004 criadas).
- Fluxo de contribuição: `docs/contributing/workflow.md`.
