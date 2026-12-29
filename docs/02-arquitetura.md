# 02 - Arquitetura

## Visão geral

```mermaid
flowchart LR
    subgraph Fontes
        CTTU["CTTU<br/>CSV mensal"]
        INMET["INMET<br/>ZIP anual"]
        OM["Open-Meteo<br/>previsão horária"]
        OW["OpenWeather<br/>clima atual e ar"]
        TT["TomTom<br/>trânsito ao vivo"]
    end

    subgraph Actions["GitHub Actions"]
        ETL["ETL em Python"]
        PREV["Previsão de picos"]
        IA["Resumo diário"]
    end

    GROQ["Groq<br/>LLM"]
    DB[("PostgreSQL<br/>Neon")]
    API["API Spring Boot<br/>Render"]
    WEB["Site React<br/>Vercel"]

    CTTU --> ETL
    INMET --> ETL
    OM --> ETL
    OW --> ETL
    ETL --> DB
    DB <--> PREV
    DB <--> IA
    IA <--> GROQ
    DB --> API
    TT -. "pós-MVP" .-> API
    API --> WEB
```

## Responsabilidades

| Parte | Faz | Não faz |
|---|---|---|
| ETL (Python) | Baixa, valida, agrega e grava. Calcula velocidade livre e perfis. Executa as migrações do banco | Atender o site |
| Previsão (Python) | Calcula os picos previstos e grava o resultado | Chamar LLM |
| Resumo (Python) | Monta os fatos, chama o Groq, valida e grava | Inventar números |
| Banco | Ponto de encontro das partes | Guardar os CSVs brutos |
| API (Java) | Lê o banco e entrega JSON | Chamar o Groq ou alterar dados |
| Site (React) | Mostra mapa, gráficos e textos | Acessar o banco ou guardar segredos |

A API usa um usuário do banco **somente leitura**. Assim, uma falha nela não corrompe os dados.

## Rotinas agendadas

Horários no fuso `America/Recife`. O GitHub Actions aceita fuso na agenda pela chave `timezone`.

| Rotina | Quando | O que faz |
|---|---|---|
| `clima-atual` | De hora em hora, no minuto 17 | Clima atual e estimativa da qualidade do ar |
| `previsao-tempo` | A cada 6 horas, no minuto 23 | Previsão horária do tempo |
| `picos-e-resumo` | Todo dia às 5h07 | Recalcula os picos e gera o resumo |
| `trafego-historico` | Toda segunda às 4h41 | Procura CSV novo da CTTU e carrega |
| `clima-historico` | Dia 5 de cada mês, às 3h29 | Atualiza as medições do INMET |

Os minutos fogem do início da hora, quando o GitHub avisa que os atrasos são mais comuns.

## Fluxo do resumo diário

```mermaid
sequenceDiagram
    participant A as GitHub Actions
    participant B as PostgreSQL
    participant G as Groq
    participant S as API e site

    A->>B: Lê clima, ar e picos previstos
    A->>A: Monta os fatos e calcula o hash
    A->>B: Já existe resumo com este hash?
    alt Já existe
        B-->>A: Sim, encerra sem chamar a IA
    else Não existe
        A->>G: Envia os fatos e o esquema JSON
        G-->>A: Devolve o texto estruturado
        A->>A: Confere os números do texto
        alt Texto válido
            A->>B: Grava com origem = ia
        else Inválido ou Groq indisponível
            A->>B: Grava texto pronto com origem = modelo_fixo
        end
    end
    S->>B: Lê o resumo já pronto
```

O visitante nunca dispara uma chamada ao LLM. O consumo depende da agenda, e não da audiência.

## Decisões técnicas

| Decisão | Motivo | O que se perde |
|---|---|---|
| ETL separado da API | A API gratuita dorme sem tráfego, então não pode ser responsável pela agenda | Duas linguagens no repositório |
| Agregar por hora antes de gravar | Um mês cai de 360 mil para 32 mil linhas, e o banco gratuito tem 1 GB | O detalhe de 15 minutos |
| Cargas repetíveis | Rodar de novo atualiza as mesmas linhas, sem duplicar | Chaves naturais mais cuidadosas |
| IA em lote, uma vez por dia | Respeita a cota e protege a chave | Não há chat com os dados |
| Só leitura e sem login | Dados públicos, menos risco e menos código | Sem recursos personalizados |
| Monorepo | Um link só para o recrutador e um diagrama só | CI com filtro por pasta |

## Reaproveitamento do `painel-recife`

O painel de chuva pausado em 22/12 já tem partes prontas que servem de base para o ETL:

- importação de bairros com PostGIS;
- cliente do Open-Meteo;
- tabela `coleta`, que registra sucesso e falha;
- GitHub Actions, Docker Compose e 9 testes.

A tabela `chuva_horaria` daquele projeto dá lugar a `clima_horario` e `previsao_tempo_horaria`.

## Estrutura do repositório

```text
observatorio-recife/
├── etl/                  # Python: coletas, perfis, previsão e resumo
│   ├── src/observatorio/
│   │   ├── fontes/       # um módulo por fonte
│   │   ├── previsao/
│   │   ├── resumo/
│   │   └── sql/          # migrações
│   └── tests/
├── recife/               # Java: API Spring Boot
├── frontend/             # React + TypeScript
├── docs/
├── .github/workflows/
├── docker-compose.yml
└── README.md
```

## Falhas previstas

| Falha | Comportamento |
|---|---|
| Fonte fora do ar | Nova tentativa com espera crescente. A coleta fica como `erro` e o site mostra a data do último dado |
| Open-Meteo recusa por limite de IP | Mantém a última previsão, com a hora da atualização visível |
| CSV com coluna diferente | A carga para antes de gravar e registra o motivo |
| Groq sem cota ou fora do ar | Texto pronto, montado com os mesmos números |
| API dormindo | O site avisa que está carregando e tenta de novo |
| Agendamento desligado pelo GitHub | A página de status mostra dados desatualizados |

## Segurança

- Segredos só no GitHub Actions e no Render. Nada de chave no código do React.
- Dois usuários no banco: um de escrita para o ETL e um de leitura para a API.
- CORS restrito ao domínio do site e limite de requisições por IP.
- Nenhum dado pessoal é coletado.
