# Observatório de Mobilidade e Clima do Recife

Plataforma web que cruza dados abertos de trânsito e clima para responder a uma pergunta que todo recifense já fez: **quanto a chuva piora o trânsito, onde e em que horário?**

> **Situação em 28/12/2026:** o histórico de trânsito da CTTU está no banco, e a API já tem os endpoints de equipamentos e de perfil. Faltam a chuva, os perfis calculados e o site. Pesquisa de fontes e planos gratuitos feita em 26/12/2026, com download e conferência de um mês real de dados da CTTU.

## Em um minuto

- **Coleta:** rotinas agendadas em Python buscam trânsito, clima e qualidade do ar.
- **Banco:** PostgreSQL guarda os dados já limpos e agregados por hora.
- **Previsão:** um modelo estatístico estima os horários de pico das próximas 24 horas.
- **IA:** um LLM no Groq transforma os números em um resumo diário em português.
- **API:** Spring Boot entrega tudo em REST, documentado com OpenAPI.
- **Site:** React com mapa, gráficos e o resumo do dia.

Tudo cabe em planos gratuitos.

## Documentos

| Arquivo | O que responde |
|---|---|
| [01 - Visão geral](01-visao-geral.md) | O que é, para quem, escopo e o que o projeto acrescenta ao currículo |
| [02 - Arquitetura](02-arquitetura.md) | Como as partes se conectam e por que foram divididas assim |
| [03 - Stack e custos](03-stack-e-custos.md) | Ferramentas, limites gratuitos e riscos de cobrança |
| [04 - Fontes de dados](04-fontes-de-dados.md) | Endereços, licenças e o que foi ou não confirmado |
| [05 - Modelo de dados](05-modelo-de-dados.md) | Tabelas, SQL inicial e regras de cálculo |
| [06 - API REST](06-api-rest.md) | Endpoints, parâmetros, exemplos e erros |
| [07 - Camada de IA](07-camada-de-ia.md) | Previsão de picos, resumo diário, cache e validação |
| [08 - Roteiro](08-roteiro.md) | Fases de implementação e critério de pronto de cada uma |
| [09 - Regras de commits](09-commits.md) | Formato, tipos, escopos e exemplos de mensagens de commit |
| [10 - Regras de branches](10-branches.md) | Nomes, criação, atualização, pull requests e hotfix |
| [11 - Registro de decisões](11-decisoes.md) | O que foi decidido, por que, o que se perde e o que falta decidir |

## Três pontos para saber antes de começar

1. **Os dados de trânsito da CTTU não são em tempo real.** São arquivos mensais, publicados em lotes. Em 2026, o portal tem de janeiro a julho. O projeto usa esses dados como histórico e trata o "agora" como um complemento, com outra fonte.
2. **Não encontrei estação pública de qualidade do ar dentro do Recife.** As estações da CPRH ficam em Ipojuca e no Cabo de Santo Agostinho. Para o Recife, o valor será uma estimativa de modelo, e o site precisa dizer isso.
3. **O LLM não calcula a previsão.** Quem prevê é um modelo estatístico que dá para medir. O LLM só explica o resultado.
