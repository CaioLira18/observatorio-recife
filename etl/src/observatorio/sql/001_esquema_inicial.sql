-- Esquema inicial, igual ao de docs/05-modelo-de-dados.md.
-- IF NOT EXISTS permite rodar em um banco em que as tabelas já foram criadas à mão.

CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS bairro (
    id     integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome   text NOT NULL UNIQUE,
    rpa    smallint,
    limite geometry(MultiPolygon, 4326) NOT NULL
);
CREATE INDEX IF NOT EXISTS bairro_limite_idx ON bairro USING gist (limite);

CREATE TABLE IF NOT EXISTS equipamento (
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

CREATE TABLE IF NOT EXISTS coleta (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fonte        text NOT NULL,
    iniciada_em  timestamptz NOT NULL DEFAULT now(),
    terminada_em timestamptz,
    situacao     text NOT NULL DEFAULT 'em_andamento'
                 CHECK (situacao IN ('em_andamento', 'ok', 'erro')),
    linhas       integer,
    erro         text
);
CREATE INDEX IF NOT EXISTS coleta_fonte_idx ON coleta (fonte, iniciada_em DESC);

-- O hash impede carregar duas vezes o mesmo arquivo publicado com outro link.
CREATE TABLE IF NOT EXISTS arquivo_fonte (
    sha256    text PRIMARY KEY,
    url       text NOT NULL,
    coleta_id bigint NOT NULL REFERENCES coleta (id)
);

CREATE TABLE IF NOT EXISTS trafego_horario (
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
CREATE INDEX IF NOT EXISTS trafego_horario_hora_idx ON trafego_horario USING brin (hora);

CREATE TABLE IF NOT EXISTS clima_horario (
    fonte       text NOT NULL,          -- 'inmet:A301', 'openweather'
    hora        timestamptz NOT NULL,
    chuva_mm    real CHECK (chuva_mm >= 0),
    temperatura real,
    umidade     real CHECK (umidade BETWEEN 0 AND 100),
    vento_ms    real CHECK (vento_ms >= 0),
    PRIMARY KEY (fonte, hora)
);

CREATE TABLE IF NOT EXISTS previsao_tempo_horaria (
    fonte         text NOT NULL,
    hora          timestamptz NOT NULL,
    chuva_mm      real CHECK (chuva_mm >= 0),
    prob_chuva    real CHECK (prob_chuva BETWEEN 0 AND 100),
    temperatura   real,
    atualizada_em timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (fonte, hora)
);

CREATE TABLE IF NOT EXISTS qualidade_ar_horaria (
    fonte  text NOT NULL,
    hora   timestamptz NOT NULL,
    metodo text NOT NULL CHECK (metodo IN ('medicao', 'estimativa')),
    pm25   real CHECK (pm25 >= 0),
    pm10   real CHECK (pm10 >= 0),
    no2    real CHECK (no2 >= 0),
    o3     real CHECK (o3 >= 0),
    PRIMARY KEY (fonte, hora)
);

CREATE TABLE IF NOT EXISTS feriado (
    data date PRIMARY KEY,
    nome text NOT NULL
);

CREATE TABLE IF NOT EXISTS perfil_trafego (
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

CREATE TABLE IF NOT EXISTS modelo_previsao (
    id           integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    versao       text NOT NULL UNIQUE,
    treinado_em  timestamptz NOT NULL DEFAULT now(),
    dados_de     date NOT NULL,
    dados_ate    date NOT NULL,
    metricas     jsonb NOT NULL,
    ativo        boolean NOT NULL DEFAULT false
);
-- No máximo um modelo ativo.
CREATE UNIQUE INDEX IF NOT EXISTS modelo_ativo_idx ON modelo_previsao (ativo) WHERE ativo;

CREATE TABLE IF NOT EXISTS previsao_pico (
    equipamento_id      integer NOT NULL REFERENCES equipamento (id),
    hora                timestamptz NOT NULL,
    modelo_id           integer NOT NULL REFERENCES modelo_previsao (id),
    probabilidade       real NOT NULL CHECK (probabilidade BETWEEN 0 AND 1),
    velocidade_prevista real,
    gerada_em           timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (equipamento_id, hora)
);
CREATE INDEX IF NOT EXISTS previsao_pico_hora_idx ON previsao_pico (hora);

CREATE TABLE IF NOT EXISTS resumo_diario (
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
