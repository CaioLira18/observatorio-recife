# 05 - Modelo de dados

## Diagrama

```mermaid
erDiagram
    bairro ||--o{ equipamento : contem
    equipamento ||--o{ trafego_horario : registra
    equipamento ||--o{ perfil_trafego : resume
    equipamento ||--o{ previsao_pico : recebe
    modelo_previsao ||--o{ previsao_pico : gera
    coleta ||--o{ arquivo_fonte : carrega

    bairro {
        int id PK
        text nome
        geometry limite
    }
    equipamento {
        int id PK
        text codigo
        text tipo
        float latitude
        float longitude
    }
    trafego_horario {
        int equipamento_id PK
        timestamptz hora PK
        int veiculos
        real velocidade_media
    }
    perfil_trafego {
        int equipamento_id PK
        text tipo_dia PK
        int hora_local PK
        text faixa_chuva PK
    }
    previsao_pico {
        int equipamento_id PK
        timestamptz hora PK
        real probabilidade
    }
    modelo_previsao {
        int id PK
        text versao
        jsonb metricas
    }
    coleta {
        bigint id PK
        text fonte
        text situacao
    }
    arquivo_fonte {
        text sha256 PK
        text url
    }
```

As tabelas `clima_horario`, `previsao_tempo_horaria`, `qualidade_ar_horaria`, `feriado` e `resumo_diario` não têm chave estrangeira. Elas se ligam às demais pela data ou hora.

## SQL inicial

```sql
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE bairro (
    id     integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome   text NOT NULL UNIQUE,
    rpa    smallint,
    limite geometry(MultiPolygon, 4326) NOT NULL
);
CREATE INDEX bairro_limite_idx ON bairro USING gist (limite);

CREATE TABLE equipamento (
    id         integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo     text NOT NULL UNIQUE,   -- sem prefixo: '9111', não 'CTTU-9111'
    tipo       text NOT NULL CHECK (tipo IN ('lombada', 'fotossensor')),
    endereco   text,
    limite_kmh smallint CHECK (limite_kmh > 0),
    -- Podem faltar em equipamentos antigos, fora da lista atual.
    latitude   double precision CHECK (latitude BETWEEN -90 AND 90),
    longitude  double precision CHECK (longitude BETWEEN -180 AND 180),
    bairro_id  integer REFERENCES bairro (id),
    -- Referência para medir lentidão. Regra na seção "Cálculos".
    velocidade_livre real CHECK (velocidade_livre > 0)
);

CREATE TABLE coleta (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fonte        text NOT NULL,
    iniciada_em  timestamptz NOT NULL DEFAULT now(),
    terminada_em timestamptz,
    situacao     text NOT NULL DEFAULT 'em_andamento'
                 CHECK (situacao IN ('em_andamento', 'ok', 'erro')),
    linhas       integer,
    erro         text
);
CREATE INDEX coleta_fonte_idx ON coleta (fonte, iniciada_em DESC);

-- O hash impede carregar duas vezes o mesmo arquivo publicado com outro link.
CREATE TABLE arquivo_fonte (
    sha256    text PRIMARY KEY,
    url       text NOT NULL,
    coleta_id bigint NOT NULL REFERENCES coleta (id)
);

CREATE TABLE trafego_horario (
    equipamento_id   integer NOT NULL REFERENCES equipamento (id),
    hora             timestamptz NOT NULL,
    veiculos         integer NOT NULL CHECK (veiculos >= 0),
    veiculos_ate_20  integer NOT NULL CHECK (veiculos_ate_20 BETWEEN 0 AND veiculos),
    -- Nula quando nenhum veículo passou.
    velocidade_media real,
    -- Quantos dos 4 intervalos de 15 minutos existiam no arquivo.
    intervalos       smallint NOT NULL CHECK (intervalos BETWEEN 1 AND 4),
    PRIMARY KEY (equipamento_id, hora)
);
CREATE INDEX trafego_horario_hora_idx ON trafego_horario USING brin (hora);

CREATE TABLE clima_horario (
    fonte       text NOT NULL,          -- 'inmet:A301', 'openweather'
    hora        timestamptz NOT NULL,
    chuva_mm    real CHECK (chuva_mm >= 0),
    temperatura real,
    umidade     real CHECK (umidade BETWEEN 0 AND 100),
    vento_ms    real CHECK (vento_ms >= 0),
    PRIMARY KEY (fonte, hora)
);

CREATE TABLE previsao_tempo_horaria (
    fonte         text NOT NULL,
    hora          timestamptz NOT NULL,
    chuva_mm      real CHECK (chuva_mm >= 0),
    prob_chuva    real CHECK (prob_chuva BETWEEN 0 AND 100),
    temperatura   real,
    atualizada_em timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (fonte, hora)
);

CREATE TABLE qualidade_ar_horaria (
    fonte  text NOT NULL,
    hora   timestamptz NOT NULL,
    metodo text NOT NULL CHECK (metodo IN ('medicao', 'estimativa')),
    pm25   real CHECK (pm25 >= 0),
    pm10   real CHECK (pm10 >= 0),
    no2    real CHECK (no2 >= 0),
    o3     real CHECK (o3 >= 0),
    PRIMARY KEY (fonte, hora)
);

CREATE TABLE feriado (
    data date PRIMARY KEY,
    nome text NOT NULL
);

CREATE TABLE perfil_trafego (
    equipamento_id    integer NOT NULL REFERENCES equipamento (id),
    tipo_dia          text NOT NULL
        CHECK (tipo_dia IN ('seg', 'ter', 'qua', 'qui', 'sex', 'sab', 'dom_feriado')),
    hora_local        smallint NOT NULL CHECK (hora_local BETWEEN 0 AND 23),
    faixa_chuva       text NOT NULL
        CHECK (faixa_chuva IN ('todas', 'sem', 'fraca', 'moderada', 'forte')),
    velocidade_mediana real NOT NULL,
    veiculos_mediana   real NOT NULL,
    -- Tamanho da amostra. O site avisa quando for pequena.
    horas_observadas   integer NOT NULL CHECK (horas_observadas > 0),
    PRIMARY KEY (equipamento_id, tipo_dia, hora_local, faixa_chuva)
);

CREATE TABLE modelo_previsao (
    id           integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    versao       text NOT NULL UNIQUE,
    treinado_em  timestamptz NOT NULL DEFAULT now(),
    dados_de     date NOT NULL,
    dados_ate    date NOT NULL,
    metricas     jsonb NOT NULL,
    ativo        boolean NOT NULL DEFAULT false
);
-- No máximo um modelo ativo.
CREATE UNIQUE INDEX modelo_ativo_idx ON modelo_previsao (ativo) WHERE ativo;

CREATE TABLE previsao_pico (
    equipamento_id      integer NOT NULL REFERENCES equipamento (id),
    hora                timestamptz NOT NULL,
    modelo_id           integer NOT NULL REFERENCES modelo_previsao (id),
    probabilidade       real NOT NULL CHECK (probabilidade BETWEEN 0 AND 1),
    velocidade_prevista real,
    gerada_em           timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (equipamento_id, hora)
);
CREATE INDEX previsao_pico_hora_idx ON previsao_pico (hora);

CREATE TABLE resumo_diario (
    data           date NOT NULL,
    hash_entrada   text NOT NULL,
    origem         text NOT NULL CHECK (origem IN ('ia', 'modelo_fixo')),
    titulo         text NOT NULL,
    texto          text NOT NULL,
    destaques      jsonb NOT NULL,
    fatos          jsonb NOT NULL,      -- o que foi enviado, para auditoria
    modelo_ia      text,
    versao_prompt  text NOT NULL,
    tokens_entrada integer,
    tokens_saida   integer,
    gerado_em      timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (data, hash_entrada)
);
```

## Cálculos

### Velocidade média por hora

O CSV traz contagens por faixa, então a média é aproximada pelo ponto médio de cada faixa:

| Faixa | Valor usado |
|---|---|
| 0 a 10 km/h | 5 |
| 11 a 20 | 15,5 |
| 21 a 30 | 25,5 |
| ... | ... |
| 91 a 100 | 95,5 |
| Acima de 100 | 105 |

`velocidade_media = soma(quantidade × valor da faixa) / soma(quantidade)`

As faixas da via são somadas antes da divisão. Assim, a mais movimentada pesa mais.

### Velocidade livre

É a mediana da velocidade média nas horas entre 22h e 5h, com pelo menos 20 veículos. Cada equipamento é comparado **com ele mesmo**, o que reduz a distorção causada pela fiscalização e pelos limites diferentes de cada via.

### Hora de pico

```text
indice_lentidao = 1 - velocidade_media / velocidade_livre   (mínimo 0)
hora de pico    = indice_lentidao >= 0,20 e veiculos >= 50
```

Os valores 0,20, 50 e 20 são ponto de partida, não padrão oficial. Testei o corte com os dados de janeiro de 2026:

| Corte | Horas marcadas como pico | Equipamentos com algum pico |
|---|---|---|
| 0,10 | 29,2% | 46 de 46 |
| 0,15 | 17,8% | 44 de 46 |
| **0,20** | **9,5%** | **41 de 46** |
| 0,30 | 4,0% | 38 de 46 |

Com 0,20, os horários mais frequentes são 18h e 17h, como se espera. Janeiro é mês de férias, então repita o teste com um mês letivo.

### Faixas de chuva

| Faixa | Chuva na hora |
|---|---|
| Sem | 0 mm |
| Fraca | Acima de 0 e abaixo de 2,5 mm |
| Moderada | De 2,5 a 10 mm |
| Forte | Acima de 10 mm |

Também são limites do projeto. Se houver poucas horas de chuva forte, junte as duas últimas.

## Regras de qualidade

- Horas gravadas em `timestamptz` e convertidas para `America/Recife` só na apresentação.
- Dado ausente é nulo, nunca zero.
- Hora com menos de 3 intervalos fica fora dos perfis.
- Cada carga usa `INSERT ... ON CONFLICT DO UPDATE` dentro de uma transação.
- A carga falha se faltar coluna, se houver quantidade negativa ou se a data não for do mês do arquivo.
- O CSV não traz intervalos com total zero. Horas ausentes ficam ausentes, sem supor que a via estava vazia.

## Retenção

| Dado | Tempo |
|---|---|
| Tráfego e clima por hora | Permanente, enquanto couber em 1 GB |
| Previsão do tempo e picos | 90 dias |
| CSV bruto | Não vai para o banco. O link e o hash ficam em `arquivo_fonte` |
