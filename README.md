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

### Pré-requisitos

- Git.
- JDK 17 ou superior (`java -version`).
- Um navegador atual (Chrome, Edge ou Firefox).

O Maven **não** precisa estar instalado: o Maven Wrapper (`mvnw`) baixa a versão correta na primeira execução.

### 1. Clonar e configurar as variáveis

```bash
git clone https://github.com/gabrielmoreiravilela/music-school-student-receipts.git
cd music-school-student-receipts
cp .env.example .env        # PowerShell: Copy-Item .env.example .env
```

O arquivo `.env` não é versionado. As variáveis (`SERVER_PORT`, `DB_PATH`, `SCHEMA_PATH` e
`CORS_ALLOWED_ORIGIN`) estão descritas no `.env.example` e têm valores padrão, então este passo é opcional
para o uso padrão. O Java não lê o `.env` sozinho: o VS Code o carrega pelo `launch.json`, e no terminal
é preciso exportar as variáveis (se quiser alterá-las).

### 2. Back-end

Todos os comandos abaixo são executados dentro de `backend/`.

Linux/macOS/Git Bash:

```bash
cd backend
./mvnw test                 # testes automatizados
./mvnw checkstyle:check     # verificação de estilo
./mvnw exec:java            # executa br.com.recibos.Main
```

Windows (PowerShell ou CMD):

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd checkstyle:check
.\mvnw.cmd exec:java
```

Se preferir usar o Maven instalado, troque `./mvnw` por `mvn`.

Nesta fase o `Main` apenas imprime a confirmação de inicialização (`OK`). O servidor HTTP e o banco
entram nas próximas fases (`M1`).

No VS Code, também é possível executar e depurar pela configuração **Back-end: br.com.recibos.Main**
(Executar e Depurar, ou `F5`), que já usa a pasta `backend/` e o arquivo `.env`.

### 3. Front-end

O front-end é HTML, CSS e JavaScript puro e não tem etapa de build. Opções:

- Abrir `frontend/index.html` diretamente no navegador; ou
- Servir a pasta com um servidor estático (recomendado quando houver módulos JavaScript):

  ```bash
  cd frontend
  python -m http.server 5500      # depois acesse http://localhost:5500
  ```

  Ou use a extensão **Live Server** do VS Code.

O front-end consome a API em `http://localhost:8080/api`, disponível a partir da fase `M1`.

### Ferramentas recomendadas (VS Code)

Ao abrir a pasta, o VS Code sugere as extensões de `.vscode/extensions.json` (Extension Pack for Java,
Maven for Java, Checkstyle for Java, SQLite Viewer, EditorConfig e Live Server).

## Documentação

A documentação fica em `docs/`:

- `docs/requirements/software-requirements.md`: requisitos e modelo de dados.
- `docs/architecture/architecture.md`: arquitetura e fluxo de requisição.
- `docs/decisions/`: decisões técnicas (ADR).
- `docs/testing/test-strategy.md`: estratégia de testes.
- `docs/contributing/workflow.md`: fluxo de contribuição.
