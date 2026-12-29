# 11 - Registro de decisões

Reúne as decisões do projeto, o motivo de cada uma e o que se perde com ela. Atualizado em 28/12/2026.

Os outros documentos explicam **como** cada parte funciona. Este explica **por que** ela é assim.

## Como ler

| Situação | Significado |
|---|---|
| 🟢 **Em uso** | Já está no código ou no processo |
| 🔵 **Planejada** | Decidida, mas ainda não implementada |
| 🟡 **Provisória** | Em uso ou planejada com um valor inicial, que precisa ser conferido |

O que ainda não foi decidido está em [Em aberto](#em-aberto).

## Produto

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| P1 | A pergunta central é quanto a chuva piora o trânsito, onde e a que horas | Só dá para responder cruzando as fontes, e o resultado é do Recife | Outros temas ficam para depois | 🔵 |
| P2 | Só leitura, sem login | Os dados são públicos. Menos código e menos risco | Não há recursos personalizados | 🟢 |
| P3 | Tratar os dados da CTTU como histórico, nunca como "agora" | Os arquivos são mensais e publicados em lotes | O MVP não mostra trânsito ao vivo | 🟢 |
| P4 | Mostrar limites e origem dos dados no site | O visitante precisa saber o que é medição, estimativa ou previsão | Textos um pouco mais longos | 🔵 |
| P5 | Publicar na fase 3, antes de previsão e IA | Evita que o projeto cresça e não termine | A primeira versão sai sem essas partes | 🔵 |
| P6 | Custo mensal de zero reais | É um projeto individual de portfólio | A API dorme sem tráfego e os limites são menores | 🟢 |

Escopo completo em [Visão geral](01-visao-geral.md#escopo).

## Arquitetura

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| A1 | ETL separado da API. As partes só se encontram no banco | A API gratuita dorme, então não pode cuidar da agenda | Duas linguagens no repositório | 🟢 |
| A2 | Python no ETL e Java na API | Python tem o melhor ecossistema para dados. Java é o foco do currículo | Dois conjuntos de ferramentas e testes | 🟢 |
| A3 | Monorepo | Um link e um diagrama só | O CI precisará de filtro por pasta | 🟢 |
| A4 | GitHub Actions como agenda, sem Airflow nem Spark | O volume mensal cabe em um processo, e não há servidor para manter | Atrasos na agenda e desligamento após 60 dias sem atividade | 🔵 |
| A5 | A API só lê o banco e nunca chama o LLM | O consumo depende da agenda, e não da audiência | Não há conversa com os dados | 🟢 |
| A6 | Dois usuários no banco: o dono grava pelo ETL e o `api_leitura` atende a API | Uma falha na API não corrompe os dados | Duas credenciais para cuidar | 🟢 |

## Infraestrutura

| Nº | Decisão | Alternativa descartada | Motivo | Situação |
|---|---|---|---|---|
| I1 | Banco no Neon | Supabase | 1 GB contra 500 MB, e volta sozinho depois de parado | 🟢 |
| I2 | Banco no Neon | Postgres gratuito do Render | O do Render expira 30 dias após a criação | 🟢 |
| I3 | API no Render | Fly.io | Sem cartão, a máquina do Fly.io para após 5 minutos | 🔵 |
| I4 | Site na Vercel | Nenhuma registrada | Plano gratuito suficiente para o site | 🔵 |
| I5 | PostgreSQL com PostGIS | Nenhuma registrada | SQL analítico e associação de pontos a bairros | 🟢 |
| I6 | ETL usa a conexão direta do Neon, e a API usa a do pool (`-pooler`) | A mesma URL para os dois | Migração e carga são sessões longas e únicas. A API abre várias conexões curtas | 🟢 |

Limites e links em [Stack e custos](03-stack-e-custos.md).

## Dados

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| D1 | Agregar por hora antes de gravar | Um mês cai de 360 mil para 32 mil linhas | O detalhe de 15 minutos | 🟢 |
| D2 | Não guardar o CSV bruto. Ficam o link e o hash | Economiza espaço | Reprocessar exige baixar de novo | 🟢 |
| D3 | Estimar a velocidade pelo ponto médio de cada faixa | O arquivo traz contagens por faixa, não a velocidade de cada veículo | A média é aproximada | 🟢 |
| D4 | Somar as faixas da via antes de dividir | A faixa mais movimentada pesa mais | Não dá para comparar faixas da mesma via | 🟢 |
| D5 | Dado ausente é nulo, nunca zero | O arquivo não diferencia via vazia de falha | As consultas precisam tratar nulos | 🟢 |
| D6 | Gravar horas com fuso e converter para `America/Recife` na apresentação | Um erro de três horas estragaria a análise da chuva | Conversão explícita no código | 🟢 |
| D7 | Comparar cada ponto com ele mesmo, pela velocidade livre | Reduz a distorção da fiscalização e dos limites de cada via | Não serve para dizer qual via é mais rápida | 🔵 |
| D8 | Hora de pico: lentidão de 20% ou mais e pelo menos 50 veículos | Em janeiro de 2026, marcou 9,5% das horas, com mais frequência às 17h e às 18h | Janeiro é mês de férias. Falta repetir em mês letivo | 🟡 |
| D9 | Faixas de chuva com cortes em 2,5 e 10 mm por hora | Permitem comparar intensidades | Pode haver poucas horas de chuva forte | 🟡 |
| D10 | Hora com menos de 3 intervalos fica fora dos perfis | Uma hora incompleta distorce o total de veículos | Perde poucas horas | 🔵 |
| D11 | Feriado conta como domingo nos perfis | Separa os feriados dos dias úteis | Feriado e domingo ficam misturados | 🟢 |

Fórmulas em [Modelo de dados](05-modelo-de-dados.md#cálculos).

## ETL

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| E1 | Ler a página do conjunto, e não a API do portal, com 10 segundos entre acessos | É o que o `robots.txt` pede | A primeira carga leva cerca de 11 minutos | 🟢 |
| E2 | Cargas repetíveis, com `ON CONFLICT DO UPDATE` | Rodar de novo não duplica linhas | Exige chaves naturais | 🟢 |
| E3 | Pular arquivos pelo link e pelo hash | Em 2025, 11 dos 24 CSVs aparecem duas vezes, com conteúdo idêntico | Se a CTTU trocar o conteúdo mantendo o link, o ETL não percebe | 🟢 |
| E4 | Uma transação por arquivo. Um arquivo ruim não impede os outros | Nunca fica um mês pela metade | A coleta pode terminar como `erro` com parte dos meses gravada | 🟢 |
| E5 | Recusar arquivo fora do formato, em vez de tentar adivinhar | Um dado errado é pior que um dado ausente | Cada variação nova exige análise | 🟢 |
| E6 | Aceitar só as variações de 2025 que foram conferidas | Os arquivos trazem o mesmo dado com nomes e códigos diferentes | Regras específicas no leitor | 🟢 |
| E7 | Coluna de quantidade vazia no mês inteiro conta como zero, com aviso no log | Só ocorre em 91 a 100 km/h, faixa com algumas centenas de veículos entre milhões | Esses veículos não são contados | 🟢 |
| E8 | Deixar lombadas de maio de 2025 de fora | O arquivo tem colunas deslocadas, mês errado e faltam duas faixas de velocidade | Um mês sem lombadas | 🟢 |
| E9 | Ignorar esse arquivo pelo hash, e não pelo nome | Uma versão corrigida, publicada em qualquer link, entra sozinha | Uma lista pequena para manter no código | 🟢 |
| E10 | Corrigir os acentos desfazendo a troca de codificação | O texto estava em cp850 e foi lido como cp1252. Dispensa tabela manual | Depende de a origem manter o mesmo defeito. Texto já correto não é alterado | 🟢 |
| E11 | Equipamento fora da lista atual entra sem localização | Preserva o histórico. Hoje, só o `9441` está nesse caso | Ele não aparece no mapa | 🟢 |
| E12 | `limite_kmh` nulo quando há dois limites | A lista não diz qual vale para cada sentido. São três equipamentos | Eles ficam sem limite | 🟢 |
| E13 | Migrações em SQL puro, registradas na tabela `migracao` | São poucas e dispensam mais uma ferramenta | Não há comando para desfazer | 🟢 |
| E14 | Registrar início, fim e erro de cada execução em `coleta` | A página de status poderá mostrar as falhas | Uma tabela a mais | 🟢 |

Os casos de 2025 estão em [Fontes de dados](04-fontes-de-dados.md#1-cttu-velocidade-das-vias-).

## API

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| R1 | JPA nas buscas simples e `JdbcClient` nas analíticas | O SQL analítico fica mais claro escrito direto | Dois jeitos de acessar o banco | 🟡 |
| R2 | Entidades imutáveis e repositórios sem métodos de escrita | O código deixa claro que a API só lê | Nada relevante | 🟢 |
| R3 | O ETL é o dono do esquema. A API não cria nem altera tabelas | Um lugar só para as migrações | Mudança de coluna exige ajuste nos dois lados | 🟢 |
| R4 | Valores em português na URL e no JSON, iguais aos do banco | Um vocabulário só em todo o projeto | Conversores próprios para os enums | 🟢 |
| R5 | Erros no formato RFC 9457 | Padrão conhecido, com suporte no Spring | Nada relevante | 🟢 |
| R6 | Cache HTTP de 1 dia nos dados históricos | Eles mudam no máximo uma vez por semana | Uma carga nova pode levar um dia para aparecer | 🟢 |
| R7 | Perfil sem `tipoDia` usa o dia atual no Recife, com cache de 10 minutos | A resposta muda à meia-noite. Um dia de cache mostraria o dia errado | Mais consultas ao banco nesse caso | 🟢 |
| R8 | `amostraPequena` com menos de 10 horas observadas | O site precisa avisar quando há poucos dados | O número foi escolhido sem teste | 🟡 |
| R9 | O verificador do Render não consulta o banco | Não gasta horas de computação do Neon | Banco fora do ar não aparece nessa verificação | 🔵 |

Contratos em [API REST](06-api-rest.md).

## Clima, previsão e IA

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| C1 | Chuva histórica pelos arquivos anuais do INMET | A API exige token e não respondeu nos testes | Uma estação só representa a cidade inteira | 🟡 |
| C2 | Previsão do tempo pelo Open-Meteo | É horária e sem chave. A gratuita do OpenWeather vem de 3 em 3 horas | Pode recusar o IP compartilhado do GitHub Actions | 🟡 |
| C3 | Qualidade do ar como estimativa, sempre com esse rótulo | Não encontrei estação pública no Recife | Não é medição | 🔵 |
| C4 | Comparar horas chuvosas e secas só no mesmo ponto, dia e hora | Sem isso, o efeito da chuva se mistura com o da hora do rush | Menos horas em cada comparação | 🔵 |
| C5 | Um modelo estatístico prevê, e o LLM só explica | O erro do LLM não seria mensurável nem repetível | Dois componentes no lugar de um | 🔵 |
| C6 | Dividir treino e teste por tempo, nunca ao acaso | Misturar horas do mesmo dia daria um resultado bom demais | Menos dados recentes no treino | 🔵 |
| C7 | O modelo só vai ao ar se vencer a média histórica | Evita complexidade sem ganho | O trabalho pode terminar na referência | 🔵 |
| C8 | Só lombadas na previsão | Os arquivos de 2026 não trazem fotossensores | 40 pontos ficam sem previsão | 🔵 |
| C9 | Groq, com provedor e modelo em variáveis de ambiente | Plano gratuito, e os modelos são retirados com frequência | Limite de 100 requisições por dia | 🔵 |
| C10 | Um resumo por dia, com validação dos números e texto pronto de reserva | O site funciona mesmo sem a IA | O texto não acompanha mudanças durante o dia | 🔵 |

Detalhes em [Camada de IA](07-camada-de-ia.md).

## Processo

| Nº | Decisão | Motivo | O que se perde | Situação |
|---|---|---|---|---|
| T1 | Conventional Commits, com tipo em inglês e descrição em português | Histórico legível e padronizado | Os primeiros commits estão em inglês e ficam como estão | 🟢 |
| T2 | Uma branch por assunto, com pull request para a `main` | Mudanças pequenas são mais fáceis de revisar | Mais passos em cada entrega | 🟢 |
| T3 | Testar o banco com PostgreSQL real em contêiner | O SQL usado não funciona igual em H2 | Os testes exigem Docker | 🟢 no ETL, 🔵 na API |
| T4 | Testar a leitura com pedaços pequenos e conferir com todos os arquivos reais | Os arquivos reais revelaram variações que os exemplos não mostravam | A conferência completa é manual | 🟢 |
| T5 | Segredos só em `.env` local, GitHub Actions e Render | Nada sensível entra no Git | Cada ambiente é configurado à mão | 🟢 |

## Em aberto

| Pergunta | Por que importa | Quando decidir |
|---|---|---|
| A estação A301 é a do Recife e tem poucas falhas? | Sem chuva confiável, a pergunta central fica sem resposta | Antes de carregar o INMET |
| Os arquivos do INMET estão em UTC? | Um erro desloca a chuva em três horas | Antes de carregar o INMET |
| De onde vêm os limites dos bairros? | O filtro `bairroId` depende deles. O plano era reaproveitar o `painel-recife` | Fase 1 |
| De onde vem a lista de feriados, incluindo os municipais? | Muda o tipo de dia nos perfis | Antes de calcular os perfis |
| O corte de 20% funciona em mês letivo? | Define a hora de pico (D8) | Depois de calcular a velocidade livre |
| 10 horas é um bom mínimo de amostra? | Define o aviso do site (R8) | Depois de calcular os perfis |
| Como calcular o intervalo de 95% do efeito da chuva? | O contrato promete `intervalo95`, mas o método não foi definido | Antes de `/analises/chuva-transito` |
| Com quantos dias uma fonte fica `desatualizada`? | O contrato de `/status` usa o campo sem definir a regra | Antes de `/status` |
| Qual versão do springdoc funciona com o Spring Boot em uso? | O Swagger faz parte do critério de pronto da fase 2 | Fase 2 |
| Quanta memória o Render gratuito oferece? | A JVM precisa ser limitada | Antes do deploy |
| Os termos da TomTom permitem guardar as respostas? | Define se o trânsito ao vivo pode virar histórico | Depois do MVP |

## Como manter

- Decisão nova entra na tabela da área, com o próximo número. O número nunca é reaproveitado.
- Se uma decisão mudar, risque a antiga com `~~texto~~`, indique o número da nova e mantenha as duas.
- Quando uma pergunta em aberto for respondida, mova-a para a tabela da área.
- Atualize este arquivo no mesmo commit que muda a decisão, como pedem as [regras de commits](09-commits.md#corpo-e-rodapé).
