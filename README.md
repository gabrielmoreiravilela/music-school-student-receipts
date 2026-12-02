# Music School Student Receipts

Sistema de **cadastro de alunos** e **emissão de recibos numerados** para uma escola de música.

> **Status:** em construção (milestone `MVP v1.0`, fase `M0 — Project Foundation`).

## Objetivo

- Cadastrar, listar, consultar, editar e inativar alunos.
- Emitir recibos com numeração sequencial única, vinculados a um aluno, com valor, referência e data.
- Visualizar o recibo formatado e imprimi-lo (layout para A4).
- Consultar o valor de cada recibo emitido.
- Cancelar recibos mantendo o registro no banco (recibos nunca são apagados).

**Fora de escopo:** controle de pagamentos e caixa financeiro.

## Stack

| Camada | Tecnologia |
|---|---|
| Front-end | HTML5, CSS3 e JavaScript (`fetch` com JSON) |
| Back-end | Java 17, Maven, JDBC, `HttpServer` do JDK e Gson |
| Banco de dados | SQLite |
| Ferramentas | VS Code / IntelliJ IDEA, Git e GitHub |

## Estrutura do repositório

```
.
├── backend/     # API em Java (model, dao, controller, http)
├── frontend/    # Telas em HTML, CSS e JavaScript
├── database/    # Scripts SQL (schema e seed)
└── docs/        # Requisitos, arquitetura, decisões (ADR), testes e workflow
```

## Como rodar

Em breve. As instruções entram na issue de ambiente de desenvolvimento e são finalizadas no README final.

## Documentação

A documentação fica em `docs/` e é adicionada ao longo da fase M0.