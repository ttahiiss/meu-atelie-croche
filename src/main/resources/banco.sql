-- ===== ATELIÊ =====
CREATE TABLE fio (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    nome     TEXT NOT NULL,
    marca    TEXT,
    tex      INTEGER,
    agulha   REAL,
    peso     REAL NOT NULL,
    metragem REAL,
    preco    REAL NOT NULL
);

CREATE TABLE produto (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    nome          TEXT NOT NULL,
    tamanho       REAL,
    peso          REAL,
    agulha        REAL,
    receita       TEXT,
    minutos       INTEGER,
    valor_hora    REAL,
    margem        REAL,
    preco_cobrado REAL
);

CREATE TABLE material (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    produto_id INTEGER NOT NULL REFERENCES produto(id) ON DELETE CASCADE,
    nome       TEXT NOT NULL,
    valor      REAL NOT NULL
);

CREATE TABLE foto (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    produto_id INTEGER NOT NULL REFERENCES produto(id) ON DELETE CASCADE,
    caminho    TEXT NOT NULL,
    eh_capa    INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE fio_usado (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    produto_id INTEGER NOT NULL REFERENCES produto(id) ON DELETE CASCADE,
    fio_id     INTEGER NOT NULL REFERENCES fio(id),
    gramas     REAL NOT NULL
);

-- ===== FINANCEIRO =====
CREATE TABLE categoria (
    id   INTEGER PRIMARY KEY AUTOINCREMENT,
    nome TEXT NOT NULL,
    area TEXT NOT NULL CHECK (area IN ('atelie', 'pessoal'))
);

CREATE TABLE parcelamento (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    nome           TEXT NOT NULL,
    valor_parcela  REAL NOT NULL,
    total_parcelas INTEGER NOT NULL
);

CREATE TABLE lancamento (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    mes             TEXT NOT NULL,
    data            TEXT,
    nome            TEXT NOT NULL,
    tipo            TEXT NOT NULL CHECK (tipo IN ('entrada', 'saida')),
    valor           REAL NOT NULL,
    area            TEXT NOT NULL CHECK (area IN ('atelie', 'pessoal')),
    categoria_id    INTEGER REFERENCES categoria(id),
    parcelamento_id INTEGER REFERENCES parcelamento(id),
    numero_parcela  INTEGER
);

-- ===== OUTROS =====
CREATE TABLE configuracao (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    valor_hora REAL NOT NULL,
    margem     REAL NOT NULL
);
INSERT INTO configuracao (valor_hora, margem) VALUES (10, 10);

CREATE TABLE cronometro (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    nome                TEXT NOT NULL,
    segundos_acumulados INTEGER NOT NULL DEFAULT 0,
    iniciado_em         TEXT
);