PRAGMA foreign_keys = ON;

CREATE TABLE aluno (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome TEXT NOT NULL COLLATE NOCASE
        CONSTRAINT ck_aluno_nome CHECK (length(trim(nome)) BETWEEN 1 AND 120),
    cpf TEXT
        CONSTRAINT uq_aluno_cpf UNIQUE
        CONSTRAINT ck_aluno_cpf CHECK (cpf IS NULL OR (length(cpf) = 11 AND cpf NOT GLOB '*[^0-9]*')),
    email TEXT,
    telefone TEXT,
    data_nascimento TEXT
        CONSTRAINT ck_aluno_data_nascimento CHECK (data_nascimento IS NULL OR date(data_nascimento) = data_nascimento),
    ativo INTEGER NOT NULL DEFAULT 1
        CONSTRAINT ck_aluno_ativo CHECK (ativo IN (0, 1)),
    criado_em TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime'))
        CONSTRAINT ck_aluno_criado_em CHECK (strftime('%Y-%m-%dT%H:%M:%S', criado_em) = criado_em),
    atualizado_em TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime'))
        CONSTRAINT ck_aluno_atualizado_em CHECK (strftime('%Y-%m-%dT%H:%M:%S', atualizado_em) = atualizado_em)
) STRICT;

CREATE TABLE recibo (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    numero INTEGER NOT NULL
        CONSTRAINT uq_recibo_numero UNIQUE
        CONSTRAINT ck_recibo_numero CHECK (numero > 0),
    aluno_id INTEGER NOT NULL,
    aluno_nome TEXT NOT NULL
        CONSTRAINT ck_recibo_aluno_nome CHECK (length(trim(aluno_nome)) > 0),
    valor_centavos INTEGER NOT NULL
        CONSTRAINT ck_recibo_valor CHECK (valor_centavos BETWEEN 1 AND 99999999999),
    referencia TEXT NOT NULL
        CONSTRAINT ck_recibo_referencia CHECK (length(trim(referencia)) BETWEEN 1 AND 200),
    data_emissao TEXT NOT NULL
        CONSTRAINT ck_recibo_data_emissao CHECK (date(data_emissao) = data_emissao),
    status TEXT NOT NULL DEFAULT 'EMITIDO'
        CONSTRAINT ck_recibo_status CHECK (status IN ('EMITIDO', 'CANCELADO')),
    motivo_cancelamento TEXT,
    cancelado_em TEXT,
    criado_em TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%S', 'now', 'localtime'))
        CONSTRAINT ck_recibo_criado_em CHECK (strftime('%Y-%m-%dT%H:%M:%S', criado_em) = criado_em),
    CONSTRAINT fk_recibo_aluno
        FOREIGN KEY (aluno_id) REFERENCES aluno(id)
        ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_recibo_cancelamento
        CHECK (
            (status = 'EMITIDO' AND motivo_cancelamento IS NULL AND cancelado_em IS NULL)
            OR
            (
                status = 'CANCELADO'
                AND motivo_cancelamento IS NOT NULL AND length(trim(motivo_cancelamento)) > 0
                AND cancelado_em IS NOT NULL AND strftime('%Y-%m-%dT%H:%M:%S', cancelado_em) = cancelado_em
            )
        )
) STRICT;

CREATE INDEX idx_aluno_nome ON aluno(nome);

CREATE INDEX idx_recibo_aluno_id ON recibo(aluno_id);

CREATE INDEX idx_recibo_status ON recibo(status);

CREATE TRIGGER trg_recibo_bloqueia_delete
    BEFORE DELETE ON recibo
    FOR EACH ROW
    BEGIN
        SELECT RAISE(ABORT, 'Recibos nao podem ser excluidos fisicamente.');
    END;
