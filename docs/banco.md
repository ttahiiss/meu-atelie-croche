# Modelo do banco de dados

```mermaid
erDiagram
    PRODUTO ||--o{ MATERIAL : tem
    PRODUTO ||--o{ FOTO : tem
    PRODUTO ||--o{ FIO_USADO : usa
    FIO ||--o{ FIO_USADO : "aparece em"
    CATEGORIA ||--o{ LANCAMENTO : classifica
    PARCELAMENTO ||--o{ LANCAMENTO : "gera parcelas"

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
        real tamanho
        real peso
        real agulha
        text receita
        int minutos
        real valor_hora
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
    PARCELAMENTO {
        int id PK
        text nome
        real valor_parcela
        int total_parcelas
    }
    LANCAMENTO {
        int id PK
        text mes
        text data
        text nome
        text tipo
        real valor
        text area
        int categoria_id FK
        int parcelamento_id FK
        int numero_parcela
    }
    CONFIGURACAO {
        int id PK
        real valor_hora
        real margem
    }
    CRONOMETRO {
        int id PK
        text nome
        int segundos_acumulados
        text iniciado_em
    }
```