# 07 - Camada de IA

São duas partes com papéis separados:

| Parte | Ferramenta | Responsabilidade |
|---|---|---|
| Previsão de picos | scikit-learn | Calcular probabilidades que dá para medir |
| Resumo diário | LLM no Groq | Explicar esses números em português |

É a mesma ideia do SignGuard, em que regras fixas decidem e o LLM explica. Um LLM pode escrever uma previsão convincente e errada, e o erro não seria mensurável nem repetível.

## Parte 1: previsão de picos

### O que prevê

Para cada ponto e cada uma das próximas 24 horas, a probabilidade de ser **hora de pico**, conforme a definição do [modelo de dados](05-modelo-de-dados.md#hora-de-pico).

### Etapas

1. **Referência:** frequência histórica de pico para o mesmo ponto, dia da semana e hora. Já é útil e pode ir ao ar sozinha.
2. **Modelo:** regressão logística com ponto, dia, hora, feriado, férias escolares e chuva.
3. **Só se compensar:** gradient boosting, se superar a regressão com folga.

### Avaliação

A divisão é por tempo, nunca aleatória. Misturar horas do mesmo dia entre treino e teste daria um resultado bom demais.

| Conjunto | Período |
|---|---|
| Treino | Janeiro a dezembro de 2025 |
| Validação | Janeiro a março de 2026 |
| Teste | Abril a julho de 2026 |

Use só lombadas, já que os arquivos de 2026 não trazem fotossensores.

| Métrica | Pergunta |
|---|---|
| Brier score | As probabilidades são confiáveis? |
| Precisão e recall | Dos picos avisados, quantos ocorreram? Dos ocorridos, quantos foram avisados? |
| Os mesmos números só em horas de chuva | O clima ajuda de verdade? |

**Regra:** se o modelo não vencer a referência no teste, fica a referência. Registrar isso no README é um bom resultado, não um fracasso.

### Limitações que o site deve mostrar

- O modelo aprende com o passado e não sabe de obras, eventos ou acidentes de hoje.
- No treino, a chuva é medida. No uso, é prevista, então o erro real será maior que o do teste.
- A chuva vem de uma estação para a cidade inteira.

## Parte 2: resumo diário

### Provedor

| Item | Valor |
|---|---|
| Endereço | `https://api.groq.com/openai/v1` |
| Modelo principal | `openai/gpt-oss-120b` |
| Modelo reserva | `openai/gpt-oss-20b` |
| Limite gratuito | 10 req/min, 100 req/dia, 8 mil tokens/min, 200 mil tokens/dia |

Os dois modelos aceitam [saída estruturada em modo estrito](https://console.groq.com/docs/structured-outputs).

> **Atenção com tutoriais antigos:** `llama-3.3-70b-versatile` e `llama-3.1-8b-instant` foram [retirados do plano gratuito em 16/08/2026](https://console.groq.com/docs/deprecations). O nome do modelo fica em variável de ambiente porque isso vai acontecer de novo.

### Entrada

O LLM recebe apenas fatos já calculados, nunca linhas brutas:

```json
{
  "data": "2026-12-28",
  "diaSemana": "segunda-feira",
  "clima": { "tempMin": 24, "tempMax": 31, "chuvaTotalMm": 6.4, "horaMaisChuvosa": 17 },
  "ar": { "pm25": 8.1, "metodo": "estimativa" },
  "picos": [
    { "local": "Avenida de exemplo", "hora": 18, "probabilidadePct": 81 }
  ],
  "dadosTransitoAte": "2026-07-31"
}
```

Os dados são públicos e numéricos, sem informação pessoal. O único texto externo é o endereço do equipamento, que passa por limpeza e limite de tamanho.

### Instrução

```text
Você escreve o resumo diário de um observatório de trânsito e clima do Recife.

Regras:
- Use somente os fatos do JSON. Não calcule nem estime números novos.
- Escreva em português do Brasil, com frases curtas, para o público geral.
- Trate os picos como previsão, nunca como certeza.
- Não descreva o trânsito de ontem nem o de agora: esses dados não existem aqui.
- Se o método do ar for "estimativa", diga que é estimativa.
- Não dê orientação de segurança. Para emergências, cite a Defesa Civil.
```

### Saída

```json
{
  "type": "object",
  "additionalProperties": false,
  "required": ["titulo", "texto", "destaques"],
  "properties": {
    "titulo": { "type": "string" },
    "texto": { "type": "string" },
    "destaques": { "type": "array", "items": { "type": "string" } }
  }
}
```

O modo estrito garante o formato, mas não o conteúdo. Por isso existe a validação.

### Validação

1. Título com até 80 caracteres, texto com até 700 e de 2 a 4 destaques.
2. Todo número do texto precisa existir nos fatos enviados, com tolerância só para arredondamento.
3. Nenhum local citado fora da lista recebida.

Se falhar, tenta mais uma vez informando o erro. Se falhar de novo, usa o texto pronto.

### Texto pronto

```text
Hoje a temperatura fica entre {tempMin} e {tempMax} °C, com {chuvaTotalMm} mm de chuva prevista.
O horário com maior chance de lentidão é {hora}h, em {local}.
```

O site mostra a origem: "Escrito por IA com base nos dados do dia" ou "Resumo automático".

## Cache e cota

- **Chave do cache:** hash de fatos + versão da instrução + modelo. Se nada mudou, não há chamada.
- **Onde fica:** tabela `resumo_diario`, lida por todos os visitantes.
- **Teto:** 3 chamadas por execução, somando tentativas e modelo reserva.
- **Erro 429:** respeita o cabeçalho `retry-after`. Se a espera passar de 2 minutos, usa o texto pronto.

A cota diária é de 100 requisições, e o uso normal é de uma. Uma mudança de limite dificilmente derruba o projeto.

## Como avaliar o resumo

Monte 20 dias de exemplo, com casos difíceis: sem chuva, chuva forte, feriado, dados faltando e nenhum pico. Para cada versão da instrução, registre:

| Medida | Meta |
|---|---|
| Resumos aprovados na primeira tentativa | 90% ou mais |
| Números inventados que passaram pela validação | 0 |
| Clareza, em leitura sua de 1 a 5 | Média 4 ou mais |

Nos testes automáticos, o Groq é simulado. A avaliação com o modelo real roda à mão, para não gastar cota a cada commit.

## Evoluções possíveis

- Perguntas em linguagem natural, com o LLM escolhendo entre consultas prontas, sem escrever SQL livre.
- Comparação entre modelos, aproveitando a ideia do Bedrock Arena.
