# 08 - Roteiro de implementação

Cada fase termina com algo que funciona e pode ser mostrado. O esforço é relativo: P (pequeno), M (médio) ou G (grande).

```mermaid
flowchart LR
    F0["0. Validar<br/>as fontes"] --> F1["1. Dados<br/>históricos"]
    F1 --> F2["2. API"]
    F2 --> F3["3. Site<br/>no ar"]
    F3 --> F4["4. Clima<br/>do dia"]
    F4 --> F5["5. Previsão"]
    F5 --> F6["6. Resumo<br/>com IA"]
    F6 --> F7["7. Divulgação"]
```

## Fase 0: validar as fontes (P)

Faça antes de escrever qualquer código definitivo. Um caderno Jupyter basta.

- [x] Baixar um CSV de velocidade e conferir separador, codificação e datas.
- [x] Baixar a lista de equipamentos e cruzar os códigos com o CSV: 46 de 46.
- [x] Conferir se os arquivos de 2025 têm o mesmo formato. Não têm: veja [Fontes de dados](04-fontes-de-dados.md).
- [ ] Baixar o ZIP do INMET, confirmar a estação do Recife, o fuso e as falhas de medição.
- [ ] Contar as horas com chuva em 2025 e 2026.
- [ ] Criar as chaves do Groq e do OpenWeather e fazer uma chamada em cada.
- [ ] Testar o Open-Meteo a partir do GitHub Actions.
- [ ] Atualizar as marcas 🟡 em [Fontes de dados](04-fontes-de-dados.md).

**Pronto quando:** um gráfico simples mostrar a velocidade por hora de um equipamento, em dias secos e chuvosos.

**Decisão:** se a estação do INMET tiver muitas falhas no período, procure outra fonte de chuva antes da fase 1. Sem chuva confiável, a pergunta principal fica sem resposta.

## Fase 1: dados históricos (G)

- [ ] Criar o repositório com a base do `painel-recife`.
- [x] Escrever as migrações do [modelo de dados](05-modelo-de-dados.md).
- [ ] Carregar trânsito e INMET de 2025 e 2026.
- [ ] Calcular velocidade livre e perfis.
- [x] Testar com arquivos pequenos: coluna faltando, arquivo repetido e hora incompleta.
- [x] Medir o tamanho do banco: 92 MB com todo o trânsito, sem clima nem perfis.

**Pronto quando:** rodar a carga duas vezes der o mesmo número de linhas.

## Fase 2: API (M)

- [x] Projeto Spring Boot com usuário de leitura.
- [ ] Endpoints de status, equipamentos, perfil, histórico e chuva.
- [ ] Erros padronizados, limite de requisições, CORS e Swagger.
- [ ] Testes com Testcontainers.
- [ ] Deploy no Render com memória da JVM ajustada.

**Pronto quando:** o Swagger público responder com dados reais.

## Fase 3: site no ar (M)

- [ ] Mapa com os pontos e painel do ponto escolhido.
- [ ] Gráfico do perfil, com a comparação entre horas secas e chuvosas.
- [ ] Página "Como calculamos", com fontes, limites e créditos.
- [ ] Estados de carregamento, vazio e erro, incluindo a API acordando.
- [ ] Uso no celular e navegação por teclado.

**Pronto quando:** alguém de fora abrir o link no celular e entender sem explicação.

> A partir daqui o projeto já pode entrar no portfólio. As próximas fases somam, mas não bloqueiam.

## Fase 4: clima do dia (P)

- [ ] Rotinas de clima atual, qualidade do ar e previsão do tempo.
- [ ] Página de status com a idade de cada dado.

**Pronto quando:** as coletas rodarem por uma semana e as falhas aparecerem no status.

## Fase 5: previsão de picos (M)

- [ ] Publicar a referência por média histórica.
- [ ] Treinar a regressão e comparar no período de teste.
- [ ] Mostrar as métricas em "Como calculamos".

**Pronto quando:** houver uma tabela de modelo contra referência, vencendo ou não.

## Fase 6: resumo com IA (P)

- [ ] Fatos, instrução, saída estruturada, validação e texto pronto.
- [ ] Cache por hash.
- [ ] Avaliação com os 20 dias de exemplo.

**Pronto quando:** desligar a chave do Groq não quebrar o site.

## Fase 7: divulgação (P)

- [ ] README com GIF, diagrama, resultado principal e como rodar.
- [ ] Vídeo curto e texto para o LinkedIn, com a descoberta sobre a chuva em primeiro lugar.
- [ ] Projeto no portfólio e no currículo, com números medidos.

## Depois do MVP

1. Trânsito ao vivo com TomTom, após ler os termos de armazenamento.
2. Linhas de ônibus com o GTFS.
3. Sinistros de 2015 a 2024 no mapa.

## Riscos

| Risco | Impacto | Resposta |
|---|---|---|
| Estação do INMET com falhas | Sem a análise principal | Verificar na fase 0 e buscar outra fonte |
| Open-Meteo recusa o IP do GitHub | Sem previsão nova | Manter a última e avaliar a do OpenWeather, de 3 em 3 horas |
| Poucas horas de chuva forte | Conclusão fraca | Juntar faixas ou incluir 2024 |
| CTTU não publica novos meses | Previsão envelhece | Mostrar a data dos dados e usar TomTom depois |
| Banco passa de 1 GB | Carga para | Guardar menos meses ou só os principais pontos |
| Limites gratuitos mudam | Alguma parte para | Provedor em variável de ambiente e texto pronto |
| Escopo cresce demais | Projeto não termina | Publicar na fase 3 |

## Definição de pronto para qualquer tarefa

- Testes passando no CI.
- Nenhum segredo no código.
- Documentação ajustada se a decisão mudou.
- Você consegue explicar a escolha em voz alta em um minuto.
