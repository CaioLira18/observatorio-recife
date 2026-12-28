# 06 - API REST

## Convenções

- Base: `/api/v1`. Só leitura, sem login.
- JSON em `camelCase`. Datas em ISO 8601, com fuso `-03:00`.
- Erros no formato [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457), suportado pelo Spring com `ProblemDetail`.
- Documentação interativa em `/swagger-ui.html`.
- Limite inicial de 60 requisições por minuto por IP.
- **Todos os valores dos exemplos são fictícios.**

## Endpoints

| Método e caminho | Devolve | Cache |
|---|---|---|
| `GET /status` | Situação de cada fonte | 1 min |
| `GET /equipamentos` | Pontos de monitoramento | 1 dia |
| `GET /equipamentos/{id}` | Detalhe de um ponto | 1 dia |
| `GET /equipamentos/{id}/perfil` | Comportamento típico por hora | 1 dia |
| `GET /equipamentos/{id}/historico` | Série por hora | 1 dia |
| `GET /analises/chuva-transito` | Efeito da chuva | 1 dia |
| `GET /clima/atual` | Condição mais recente | 10 min |
| `GET /clima/previsao` | Próximas horas | 30 min |
| `GET /qualidade-ar/atual` | Estimativa mais recente | 10 min |
| `GET /previsoes/picos` | Horas de pico previstas | 30 min |
| `GET /resumos/{data}` | Resumo do dia, ou `hoje` | 30 min |
| `GET /trafego/agora` | Trânsito ao vivo (pós-MVP) | 30 min |

O verificador do Render usa `/actuator/health/liveness`, que não consulta o banco.

## Detalhes

### `GET /status`

```json
{
  "fontes": [
    {
      "fonte": "cttu-velocidade",
      "situacao": "ok",
      "ultimaColeta": "2026-12-21T04:43:10-03:00",
      "dadosAte": "2026-07-31T23:00:00-03:00",
      "desatualizada": false
    }
  ]
}
```

`dadosAte` é diferente de `ultimaColeta`. A coleta pode ter rodado hoje sem encontrar dados novos.

### `GET /equipamentos`

| Parâmetro | Tipo | Padrão |
|---|---|---|
| `bairroId` | inteiro | todos |
| `tipo` | `lombada` ou `fotossensor` | todos |

```json
{
  "itens": [
    {
      "id": 12,
      "codigo": "EXEMPLO-012",
      "tipo": "lombada",
      "endereco": "Avenida de exemplo, 100",
      "bairro": { "id": 7, "nome": "Boa Viagem" },
      "latitude": -8.12,
      "longitude": -34.9
    }
  ],
  "total": 1
}
```

Pontos sem localização vêm com `latitude` e `longitude` nulas e não entram no mapa.

### `GET /equipamentos/{id}`

```json
{
  "id": 12,
  "codigo": "EXEMPLO-012",
  "tipo": "lombada",
  "endereco": "Avenida de exemplo, 100",
  "bairro": { "id": 7, "nome": "Boa Viagem" },
  "latitude": -8.12,
  "longitude": -34.9,
  "limiteKmh": 60,
  "velocidadeLivre": 48.0
}
```

### `GET /equipamentos/{id}/perfil`

| Parâmetro | Tipo | Padrão |
|---|---|---|
| `tipoDia` | `seg` a `sab` ou `dom_feriado` | dia atual |
| `chuva` | `todas`, `sem`, `fraca`, `moderada`, `forte` | `todas` |

```json
{
  "equipamentoId": 12,
  "tipoDia": "seg",
  "chuva": "todas",
  "velocidadeLivre": 48.0,
  "periodo": { "de": "2025-01-01", "ate": "2026-07-31" },
  "horas": [
    { "hora": 7, "velocidade": 29.5, "veiculos": 1320, "horasObservadas": 78, "amostraPequena": false }
  ]
}
```

- Sem `tipoDia`, vale o dia atual no Recife, e feriado conta como `dom_feriado`. O cache cai para 10 minutos, porque a resposta muda à meia-noite.
- `amostraPequena` é verdadeira com menos de 10 horas observadas. É um ponto de partida do projeto.
- Horas sem observação não aparecem em `horas`. `periodo` é nulo quando o ponto não tem dados.

### `GET /equipamentos/{id}/historico`

| Parâmetro | Tipo | Regra |
|---|---|---|
| `de`, `ate` | data | Obrigatórios, intervalo máximo de 31 dias |

```json
{
  "equipamentoId": 12,
  "pontos": [
    { "hora": "2026-07-01T07:00:00-03:00", "veiculos": 1288, "velocidade": 28.9, "chuvaMm": 4.2 }
  ]
}
```

### `GET /analises/chuva-transito`

| Parâmetro | Tipo | Padrão |
|---|---|---|
| `equipamentoId` | inteiro | cidade toda |

```json
{
  "metodo": "Diferença mediana em relação a horas secas do mesmo ponto, dia da semana e hora",
  "faixas": [
    { "chuva": "forte", "variacaoVelocidadePct": -14.2, "intervalo95": [-17.0, -11.5], "horasObservadas": 210 }
  ]
}
```

A comparação é sempre com o mesmo ponto, dia e hora. Comparar todas as horas chuvosas com todas as secas misturaria o efeito da chuva com o da hora do rush.

### `GET /clima/atual`

```json
{
  "hora": "2026-12-26T16:00:00-03:00",
  "temperatura": 29.4,
  "umidade": 72,
  "chuvaMm": 0.0,
  "ventoMs": 5.1,
  "fonte": "OpenWeather"
}
```

### `GET /clima/previsao`

`horas` aceita de 1 a 48, com padrão 24.

```json
{
  "fonte": "Open-Meteo",
  "atualizadaEm": "2026-12-26T12:23:40-03:00",
  "horas": [
    { "hora": "2026-12-26T17:00:00-03:00", "chuvaMm": 1.2, "probChuva": 65, "temperatura": 28.1 }
  ]
}
```

### `GET /qualidade-ar/atual`

```json
{
  "hora": "2026-12-26T16:00:00-03:00",
  "metodo": "estimativa",
  "pm25": 8.1,
  "pm10": 15.3,
  "fonte": "OpenWeather",
  "aviso": "Estimativa de modelo. Não é medição de estação no Recife."
}
```

### `GET /previsoes/picos`

| Parâmetro | Tipo | Padrão |
|---|---|---|
| `data` | data | hoje |
| `equipamentoId` | inteiro | todos |
| `limite` | 1 a 100 | 20 |

```json
{
  "data": "2026-12-28",
  "modelo": { "versao": "2026-12-a", "dadosAte": "2026-07-31" },
  "picos": [
    {
      "equipamentoId": 12,
      "hora": "2026-12-28T18:00:00-03:00",
      "probabilidade": 0.81,
      "velocidadePrevista": 24.0
    }
  ]
}
```

`dadosAte` aparece no site. O visitante precisa saber que o modelo aprendeu com dados de meses atrás.

### `GET /resumos/{data}`

```json
{
  "data": "2026-12-28",
  "titulo": "Fim de tarde pede atenção em Boa Viagem",
  "texto": "A previsão indica chuva fraca a partir das 17h...",
  "destaques": ["Pico previsto às 18h", "Chuva de 1,2 mm às 17h"],
  "origem": "ia",
  "modelo": "openai/gpt-oss-120b",
  "geradoEm": "2026-12-28T05:08:02-03:00"
}
```

Se houver mais de um resumo para a data, a API devolve o mais recente.

## Erros

| Código | Quando |
|---|---|
| 400 | Parâmetro inválido ou intervalo grande demais |
| 404 | Ponto inexistente ou data sem resumo |
| 429 | Limite de requisições, com `Retry-After` |
| 503 | Banco ou fonte ao vivo indisponível |

```json
{
  "type": "about:blank",
  "title": "Intervalo inválido",
  "status": 400,
  "detail": "O intervalo entre 'de' e 'ate' deve ter no máximo 31 dias.",
  "instance": "/api/v1/equipamentos/12/historico"
}
```

## Testes

- Controladores com `MockMvc`: parâmetros válidos, inválidos e ausentes.
- Consultas com Testcontainers e PostgreSQL real, porque o SQL analítico não funciona igual em H2.
- Contrato: comparar o OpenAPI gerado com a versão salva no repositório.
