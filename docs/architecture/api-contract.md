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
