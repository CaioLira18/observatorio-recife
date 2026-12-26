# 01 - Visão geral

## O problema

Quem se desloca no Recife sabe que chuva e trânsito andam juntos, mas não encontra números simples sobre isso. Os dados existem, só que separados: a CTTU publica contagens de veículos por faixa de velocidade, o INMET publica medições do tempo, e ninguém precisa abrir uma planilha de milhões de linhas para decidir a que horas sair de casa.

## A proposta

O Observatório junta essas fontes e responde a quatro perguntas:

1. **Como é o trânsito típico** em cada ponto monitorado, por dia da semana e hora?
2. **Quanto a chuva muda isso** em cada ponto?
3. **Quais horários devem ser piores** nas próximas 24 horas, dada a previsão do tempo?
4. **O que vale saber hoje**, em um parágrafo em português?

A pergunta 2 é o coração do projeto. Ela só pode ser respondida cruzando as fontes, e o resultado é do Recife.

## Para quem

| Público | O que encontra |
|---|---|
| Morador | Resumo do dia e horários de pico previstos |
| Estudante ou jornalista | Séries históricas e comparação entre horas secas e chuvosas |
| Recrutador | Site no ar, código aberto e decisões técnicas explicadas |

## Escopo

**Primeira versão (MVP)**

- Mapa com os pontos de monitoramento da CTTU.
- Perfil típico de cada ponto, por dia da semana e hora.
- Comparação entre horas com e sem chuva.
- Clima atual, previsão do tempo e estimativa de qualidade do ar.
- Previsão de picos para as próximas 24 horas.
- Resumo diário escrito por IA.

**Depois do MVP**

- Trânsito ao vivo em alguns corredores (TomTom).
- Linhas e paradas de ônibus (GTFS do Grande Recife).
- Sinistros de trânsito de 2015 a 2024.

**Fora do escopo**

- Login, conta de usuário e aplicativo de celular.
- Rotas e navegação, que Waze e Google Maps já resolvem.
- Alertas oficiais. O site não substitui a Defesa Civil nem a APAC.

## O que acrescenta ao currículo

O currículo atual já mostra Spring Boot, React, FastAPI, Spark, Airflow e LLMs, mas a maior parte vem de projetos em equipe. Este é individual, de ponta a ponta e com dados reais.

| Competência | Onde aparece |
|---|---|
| Java e Spring Boot | API REST com validação, cache, testes e OpenAPI |
| Engenharia de dados | Coleta agendada, cargas repetíveis e controle de qualidade |
| SQL e modelagem | Agregações por hora, índices e consultas analíticas |
| React e TypeScript | Mapa, gráficos e tratamento de carregamento e erro |
| IA aplicada | Saída estruturada, validação, cache e alternativa sem IA |
| Ciência de dados | Previsão comparada com uma referência simples |
| DevOps | Docker, CI/CD, segredos e monitoramento das coletas |

### Texto para o currículo

Use **somente depois de pronto** e troque os colchetes por números medidos:

> **Observatório de Mobilidade e Clima do Recife** (projeto individual)
> Java, Spring Boot, Python, PostgreSQL, React, TypeScript, GitHub Actions, Groq
> - Construí um pipeline que processa [N] milhões de registros abertos da CTTU e os cruza com dados do INMET.
> - Medi o efeito da chuva em [N] pontos da cidade: velocidade média [X]% menor em horas de chuva forte.
> - Desenvolvi previsão de picos com [métrica] de [X], contra [Y] de uma referência por média histórica.
> - Integrei um LLM com saída estruturada, validação de números e cache, usando menos de 10 chamadas por dia.

### Perguntas prováveis em entrevista

- *Por que o LLM não faz a previsão?* Porque o erro dele não seria mensurável nem repetível. Veja [07](07-camada-de-ia.md).
- *Por que duas linguagens?* Python tem o melhor ecossistema para dados. Java é o foco da API. As duas partes só se encontram no banco.
- *Por que não Airflow ou Spark?* O volume mensal cabe em um processo só. Um agendador simples evita manter servidor.
- *Como você sabe que a previsão presta?* Ela é testada em meses que o modelo não viu e precisa vencer a média histórica.

## Critérios de sucesso

- Site público que abre pelo link, sem instruções.
- Uma conclusão sobre chuva e trânsito, com número e método explicado.
- Coletas com falha visíveis na página de status.
- Custo mensal de zero reais.
- README com GIF, diagrama e instruções para rodar com Docker.
