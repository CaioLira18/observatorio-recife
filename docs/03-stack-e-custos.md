# 03 - Stack e custos

Limites consultados em 26/12/2026. Planos gratuitos mudam, então confira os links antes de cada deploy.

## Ferramentas

| Camada | Escolha | Por quê |
|---|---|---|
| ETL | Python 3.13, uv, pandas, psycopg | Bom para CSV grande e já usado no `painel-recife` |
| Previsão | scikit-learn | Simples, conhecido e fácil de avaliar |
| Banco | PostgreSQL 17 + PostGIS | SQL analítico e associação de pontos a bairros |
| API | Java 21, Spring Boot 4.2 | Foco do currículo |
| Acesso a dados | Spring Data JPA e `JdbcClient` | JPA nas buscas simples, com entidades somente leitura. `JdbcClient` nas consultas analíticas, que ficam mais claras em SQL |
| Documentação da API | springdoc-openapi | Swagger gerado do código |
| Site | React, TypeScript, Vite, TanStack Query | Já conhecido, com cache de requisições |
| Mapa | Leaflet + OpenStreetMap | Gratuito, sem chave |
| Gráficos | Recharts | Integração direta com React |
| IA | Groq, API compatível com OpenAI | Plano gratuito e troca fácil de provedor |
| Testes | pytest, JUnit 5, Testcontainers, Vitest | Um conjunto por linguagem |
| CI/CD e agenda | GitHub Actions | Gratuito em repositório público |

O Spring Boot 4.1 [exige Java 17 ou mais novo](https://docs.spring.io/spring-boot/4.1/system-requirements.html). O `bedrock-arena` usa a versão 3, então confirme se o springdoc escolhido é compatível com a 4 antes de fixar as versões.

## Custos e limites

| Serviço | Uso | Limite gratuito | Pede cartão? |
|---|---|---|---|
| [Vercel Hobby](https://vercel.com/docs/plans/hobby) | Site | 100 GB de transferência por mês | Não verificado |
| [Render Free](https://render.com/docs/free) | API | 750 horas por mês. Dorme após 15 min sem tráfego e leva cerca de 1 min para voltar | Não verificado |
| [Neon Free](https://neon.com/faqs/free-plan-limits-and-quotas) | Banco | 1 GB por projeto, 100 CU-hora e 5 GB de saída por mês | [Não, segundo pesquisa anterior](https://neon.com/pricing.md) |
| [GitHub Actions](https://docs.github.com/en/billing/concepts/product-billing/github-actions) | Agenda e CI | Gratuito em repositório público | Não |
| [Groq Free](https://console.groq.com/docs/rate-limits) | Resumo diário | 10 req/min, 100 req/dia, 8 mil tokens/min e 200 mil tokens/dia por modelo | Não verificado |
| [OpenWeather Free](https://old.openweathermap.org/price) | Clima atual e ar | 60 chamadas/min e 1 milhão por mês | Não para estas APIs. O One Call exige |
| [Open-Meteo](https://open-meteo.com/en/pricing) | Previsão do tempo | 10 mil chamadas por dia, uso não comercial | Não |
| [TomTom Freemium](https://docs.tomtom.com/pricing) | Trânsito ao vivo (pós-MVP) | 20 mil consultas de segmento por mês | Não |

**Custo mensal previsto: R$ 0.** Um domínio próprio é o único gasto opcional.

## Escolhas entre alternativas

**Render em vez de Fly.io.** O [plano gratuito do Fly.io](https://docs.fly.io/about/free-plan) dá US$ 5 de uso por mês, mas só com cartão. Sem cartão, a máquina para após 5 minutos. Passar dos US$ 5 muda a conta para o plano pago e cobra o mês inteiro.

**Neon em vez de Supabase.** O [Supabase gratuito](https://supabase.com/pricing) oferece 500 MB por banco e pausa o projeto após uma semana sem atividade. O Neon oferece 1 GB e volta sozinho.

**Não use o Postgres gratuito do Render.** Ele [expira 30 dias após a criação](https://render.com/docs/free).

## Consumo estimado

| Recurso | Conta | Resultado |
|---|---|---|
| Groq | 1 resumo por dia, com até 3 tentativas | Até 3 de 100 requisições diárias |
| OpenWeather | 2 chamadas por hora × 24 × 31 | 1.488 por mês |
| Open-Meteo | 4 coletas por dia, 1 ponto | 4 por dia |
| TomTom | 10 corredores, cache de 30 min: 10 × 48 × 31 | 14.880 de 20 mil por mês |
| Banco | 32,4 mil linhas por mês × 19 meses × 92 bytes | Cerca de 57 MB, mais os fotossensores de 2025 |

A conta do banco cobre só as lombadas, de janeiro de 2025 a julho de 2026. As 32,4 mil linhas vêm do arquivo real de janeiro de 2026, com 46 equipamentos, e supõem que os outros meses sejam parecidos. Os 92 bytes por linha, com índices, foram medidos no PostgreSQL 16 com dados de teste. Na carga completa de teste, com fotossensores e PostgreSQL 17, `trafego_horario` ficou com 856 mil linhas e 76 MB. Sobra bastante espaço no limite de 1 GB.

## Cuidados

- **Render:** a memória do plano gratuito não aparece na página consultada. Confira no painel e limite a JVM, porque Spring Boot costuma precisar de ajuste em máquinas pequenas.
- **Primeiro acesso lento:** a API dorme. O site precisa de uma tela de carregamento boa, já que o recrutador pode ser esse primeiro visitante.
- **Neon:** o monitoramento da API não deve consultar o banco, para não gastar horas de computação à toa.
- **GitHub Actions:** em repositório público, a agenda é [desligada após 60 dias sem atividade](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows). Marque um lembrete.
- **Groq:** os limites caíram em dezembro de 2026, [segundo a LuciQA](https://luciqa.com/blog/groq-free-tier-rate-limits/). O valor final é o que aparece na sua conta.
- **Open-Meteo:** o limite é por endereço de IP, e os servidores do GitHub Actions são compartilhados. No teste feito da nuvem, a resposta foi "limite diário excedido" já na primeira chamada. Tente de novo mais tarde e mantenha a última previsão válida.
- **OpenWeather:** cadastre só as APIs gratuitas. O One Call pede cartão e cobra acima de mil chamadas por dia.

## Variáveis de ambiente

| Variável | Onde | Uso |
|---|---|---|
| `DATABASE_URL_ETL` | GitHub Actions | Usuário de escrita |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Render | Usuário somente leitura. A URL usa o formato JDBC |
| `GROQ_API_KEY` | GitHub Actions | Resumo diário |
| `IA_BASE_URL`, `IA_MODELO` | GitHub Actions | Troca de provedor ou modelo sem mexer no código |
| `OPENWEATHER_API_KEY` | GitHub Actions | Clima atual e ar |
| `TOMTOM_API_KEY` | Render | Trânsito ao vivo (pós-MVP) |
| `CORS_ORIGEM` | Render | Domínio do site |
| `VITE_API_URL` | Vercel | Endereço público da API. Não é segredo |
