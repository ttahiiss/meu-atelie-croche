# Modelo do banco de dados

```mermaid
erDiagram
    PRODUTO ||--o{ MATERIAL : tem
    PRODUTO ||--o{ FOTO : tem
    PRODUTO ||--o{ FIO_USADO : usa
    FIO ||--o{ FIO_USADO : "aparece em"
    CATEGORIA ||--o{ LANCAMENTO : classifica

    FIO {
        int id PK
        text nome
        text marca
        int tex
        real agulha
        real peso
        real metragem
        real preco
    }
    PRODUTO {
        int id PK
        text nome
        text tamanho
        real peso
        text receita
        real horas
        real preco_hora
        real margem
        real preco_cobrado
    }
    MATERIAL {
        int id PK
        int produto_id FK
        text nome
        real valor
    }
    FOTO {
        int id PK
        int produto_id FK
        text caminho
        int eh_capa
    }
    FIO_USADO {
        int id PK
        int produto_id FK
        int fio_id FK
        real gramas
    }
    CATEGORIA {
        int id PK
        text nome
        text area
    }
    LANCAMENTO {
        int id PK
        text data
        text nome
        text tipo
        real valor
        text area
        int categoria_id FK
    }
    CONFIGURACAO {
        int id PK
        real preco_hora
        real margem
    }
    CRONOMETRO {
        int id PK
        text nome
        int segundos_acumulados
        text iniciado_em
    }
```