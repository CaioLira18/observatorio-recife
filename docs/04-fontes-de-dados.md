# 04 - Fontes de dados

Pesquisa feita em 26/12/2026.

## Como ler a situação

| Marca | Significado |
|---|---|
| 🟢 **Testado** | Baixei ou chamei em 26/12/2026 e conferi o conteúdo |
| ✅ **Documentado** | A página oficial descreve o recurso, mas não testei com dados |
| 🟡 **Indício** | Só encontrei em código ou relato de terceiros |
| ❌ **Não encontrado** | Procurei e não achei |

**Resultado dos testes de 26/12/2026**

| Chamada | Resultado |
|---|---|
| CSV de velocidade, janeiro de 2026 | Baixado e lido: 360.691 registros |
| Lista de equipamentos | Baixada e lida: 86 equipamentos, todos com coordenadas |
| Cruzamento dos dois | **46 de 46 equipamentos encontrados na lista** |
| API do portal (CKAN) | Respondeu, mas o `robots.txt` pede que robôs não a usem |
| Open-Meteo | Endpoint respondeu com erro 429, limite diário do IP compartilhado |
| OpenAQ | Respondeu 401, exige chave |
| API do INMET | Conexão encerrada sem resposta, em duas tentativas |

OpenWeather, TomTom e Groq não foram testados, porque exigem chave. Os ZIPs do INMET e o GTFS também não foram baixados.

## Resumo

| Fonte | Dado | Situação | Papel |
|---|---|---|---|
| CTTU, velocidade das vias | Veículos por faixa de velocidade, a cada 15 min | 🟢 | Base do projeto |
| CTTU, equipamentos | Localização dos equipamentos | 🟢 | Mapa |
| INMET, arquivos anuais | Medições das estações automáticas | ✅ | Chuva histórica |
| INMET, API | Medições recentes por estação | 🟡 | Opcional |
| Open-Meteo | Previsão horária | ✅ | Entrada da previsão de picos |
| OpenWeather | Clima atual e poluição estimada | ✅ | Painel do dia |
| Estação de ar no Recife | Medição real | ❌ | Usar estimativa |
| TomTom | Velocidade atual por trecho | ✅ | Pós-MVP |
| Grande Recife, GTFS | Linhas, paradas e horários | 🟡 | Pós-MVP |
| Ônibus em tempo real, API aberta | Posição dos veículos | ❌ | Fora do escopo |

## 1. CTTU: velocidade das vias 🟢

Principal fonte do projeto. Informa quantos veículos passaram em cada faixa de velocidade, por equipamento e faixa da via, a cada 15 minutos.

- Página de 2026: <https://dados.recife.pe.gov.br/dataset/velocidade-das-vias-quantitativo-por-velocidade-media-2026>
- Página de 2025: <https://dados.recife.pe.gov.br/dataset/velocidade-das-vias-quantitativo-por-velocidade-media-2025>
- Licença: ODbL, com citação da fonte
- Tamanho: 23,6 MiB no arquivo de janeiro de 2026

**Cobertura encontrada**

| Ano | Meses | Tipos de equipamento |
|---|---|---|
| 2026 | Janeiro a julho, publicados em 07/08/2026 | Só lombadas |
| 2025 | Janeiro a dezembro, atualizados em 05/03/2026 | Lombadas e fotossensores |

Também há páginas para anos anteriores. A página de 2026 indica frequência "Finalizado", enquanto o dicionário de dados diz "mensal". Como nada novo saiu desde agosto, **não conte com novos meses**. O projeto precisa funcionar mesmo assim.

**Arquivo de janeiro de 2026**

```text
https://dados.recife.pe.gov.br/dataset/be105de3-06a8-4253-80a3-02fb605353f7/resource/c335dc09-38e3-4c10-91ec-fa1d0ae7f03a/download/lombadas-2026-janeiro-quantitativo-das-vias-por-velocidade-media.csv
```

**Colunas**

```text
ano, mes, equipamento, faixa, data, hora, minutos_intervalo,
qtd_0a10km, qtd_11a20km, qtd_21a30km, qtd_31a40km, qtd_41a50km, qtd_51a60km,
qtd_61a70km, qtd_71a80km, qtd_81a90km, qtd_91a100km, qtd_acimade100km
```

**Formato conferido**

- Separador `;`, sem aspas, texto ASCII e data em `AAAA-MM-DD`.
- `equipamento` vem como `CTTU-9111`, `faixa` como `A` a `D` e `minutos_intervalo` como `00:00-00:15`.
- Janeiro de 2026 tem 46 equipamentos, os 31 dias e nenhum registro repetido.
- **Nenhum registro tem total zero.** Um intervalo ausente pode ser via vazia ou falha, e o arquivo não diferencia.

**Dicionário de dados**

```text
https://dados.recife.pe.gov.br/dataset/be105de3-06a8-4253-80a3-02fb605353f7/resource/0abf5bd2-8ef6-40e2-85d3-bac3eb5c4534/download/dicionario-de-dados-velocidade-das-vias.json
```

**Descobrir arquivos novos**

O portal usa CKAN, cuja API padrão lista os recursos de um conjunto:

```text
GET https://dados.recife.pe.gov.br/api/3/action/package_show?id=velocidade-das-vias-quantitativo-por-velocidade-media-2026
```

A chamada funciona, mas o `robots.txt` do portal proíbe `/api/` para robôs e pede 10 segundos entre acessos. Por isso, a rotina deve **ler a página do conjunto**, que é permitida, uma vez por semana e respeitando o intervalo. Se quiser usar a API, peça autorização em dadosabertos@recife.pe.gov.br.

Os links de download redirecionam para `ckan-storage-download.app.emprel.gov.br`. O cliente HTTP precisa seguir redirecionamentos.

**Cuidados**

- Na página de 2025, 11 dos 24 CSVs aparecem duas vezes com identificadores diferentes e conteúdo idêntico. O ETL compara o hash antes de carregar.
- Os arquivos de 2025 variam. O ETL trata estes casos:
  - Fotossensores não têm a coluna `ano`, usam códigos como `FC004REC` (`FC004` na lista) e intervalos como `0-15`.
  - Lombadas de janeiro têm a coluna `hour` no lugar de `hora`.
  - Em lombadas de janeiro, março, abril e julho, `qtd_91a100km` vem vazia no mês todo e conta como zero. Nos meses completos, essa faixa tem algumas centenas de veículos entre milhões.
  - **Lombadas de maio não são carregadas.** O arquivo tem colunas deslocadas, mês `03` com datas de maio e não traz as duas faixas mais altas. Se a CTTU corrigir, a nova versão entra sozinha.
- O equipamento mede em um ponto com fiscalização, onde o motorista já reduz. A velocidade ali não representa a via inteira.
- Cerca de 1,8% das combinações de equipamento e hora de janeiro tinham menos de 4 intervalos.

## 2. CTTU: equipamentos 🟢

Localização dos equipamentos de fiscalização e monitoramento, atualizada em 02/03/2026.

- Página: <https://dados.recife.pe.gov.br/dataset/equipamentos-de-monitoramento-e-fiscalizacao-de-transito>

```text
https://dados.recife.pe.gov.br/dataset/9acffb30-ed06-4b16-84ff-710478f18760/resource/36c2b47b-f439-4895-8b65-3f3dda36a4a7/download/lista-de-equipamentos-de-fiscalizacao-de-transito.csv
```

**O mapa é viável.** O código da lista é igual ao do CSV de velocidade sem o prefixo: `9111` corresponde a `CTTU-9111`. Os 46 equipamentos de janeiro foram encontrados.

Colunas úteis: `identificacao_equipamento`, `local_instalacao`, `sentido_fiscalizacao`, `latitude`, `longitude`, `faixas_fiscalizadas` e `velocidade_fiscalizada`.

Alguns endereços têm letras acentuadas corrompidas na origem, como `JOS ESTELITA`. O texto estava em cp850 e foi lido como cp1252, então o ETL desfaz a troca sem tabela manual.

O `FC042` aparece duas vezes, uma por sentido. Três equipamentos têm dois limites (`40 km/h e 60 Km/h`), e o `limite_kmh` deles fica nulo.

## 3. INMET ✅ / 🟡

**Arquivos anuais ✅**

ZIPs com os dados das estações automáticas, listados em <https://portal.inmet.gov.br/dadoshistoricos>. O de 2026 ia até 30/11/2026 na consulta.

```text
https://portal.inmet.gov.br/uploads/dadoshistoricos/2025.zip
https://portal.inmet.gov.br/uploads/dadoshistoricos/2026.zip
```

A estação esperada para o Recife é a **A301**. Não consegui confirmar o código nem se ela está operando, porque a lista de estações foi lida só em parte. Confirme antes de carregar.

**API 🟡**

| Endpoint | Relato |
|---|---|
| `GET https://apitempo.inmet.gov.br/estacoes/T` | Lista de estações automáticas, sem token. Li uma cópia de 26/12 por um serviço de leitura, mas a chamada direta falhou |
| `GET https://apitempo.inmet.gov.br/token/estacao/...` | Dados por estação, com token. [Terceiros](https://github.com/fernandoaugusto21/terrascope-br/pull/16) não conseguiram testar com chave válida |
| `GET https://apiprevmet3.inmet.gov.br/estacao/proxima/{codigoIBGE}` | Leitura da estação mais próxima, sem token, [segundo a mesma fonte](https://github.com/fernandoaugusto21/terrascope-br/pull/16). O código IBGE do Recife é 2611606 |

O token é pedido à Central de Serviços do INMET, [segundo outro projeto](https://github.com/monitorelnino/monitorelnino/pull/386). Por isso, o MVP usa só os arquivos anuais.

**Cuidados**

- Confirme o fuso dos arquivos. Os dados do INMET costumam vir em UTC, e o Recife é UTC-3. Errar isso desloca a chuva em três horas e estraga a análise.
- Uma estação só não representa a cidade: pode chover em Boa Viagem e não em Casa Amarela.

## 4. Open-Meteo ✅

> No teste, o serviço recusou a chamada por limite diário do IP compartilhado. O mesmo pode acontecer no GitHub Actions. Veja os cuidados em [Stack e custos](03-stack-e-custos.md#cuidados).

Previsão horária, sem chave. É gratuita para uso não comercial, com atribuição (CC BY 4.0). Foi incluída porque a previsão gratuita do OpenWeather vem de 3 em 3 horas, e o projeto trabalha por hora.

```text
GET https://api.open-meteo.com/v1/forecast?latitude=-8.05&longitude=-34.9&hourly=temperature_2m,precipitation,precipitation_probability&timezone=America/Recife&forecast_days=2
```

Documentação: <https://open-meteo.com/en/docs>

## 5. OpenWeather ✅

Exige chave gratuita e o crédito "Weather data © OpenWeather" no site.

```text
GET https://api.openweathermap.org/data/2.5/weather?lat=-8.05&lon=-34.9&units=metric&lang=pt_br&appid={CHAVE}
GET https://api.openweathermap.org/data/2.5/air_pollution?lat=-8.05&lon=-34.9&appid={CHAVE}
```

As duas APIs constam na lista de [acesso gratuito](https://old.openweathermap.org/price). Essa página é da versão antiga do site, então confira na sua conta. Documentação: <https://openweathermap.org/api>

## 6. Qualidade do ar no Recife ❌

- A [rede da CPRH](https://www2.cprh.pe.gov.br/monitoramento-ambiental/qualidade-do-ar-2/rede-de-monitoramento-da-qualidade-do-ar/) tem cinco estações: quatro em Ipojuca e uma no Cabo de Santo Agostinho.
- O MonitorAr, do Ministério do Meio Ambiente, tem um endpoint usado por terceiros: `GET https://monitorar-backend.mma.gov.br/v1/estacao/todas`. Na parte que consegui ler, a única estação de Pernambuco era a do Cabo, com a última medição em fevereiro de 2025.
- A [OpenAQ](https://docs.openaq.org/using-the-api/rate-limits) reúne estações do mundo todo e exige chave. Não consegui verificar se há sensor ativo no Recife.

**Decisão:** usar a estimativa do OpenWeather, sempre com o rótulo "estimativa de modelo, não é medição". A [Open-Meteo Air Quality](https://open-meteo.com/en/docs/air-quality-api) serve de reserva, mas a grade global tem cerca de 45 km.

## 7. TomTom: trânsito ao vivo ✅ (pós-MVP)

```text
GET https://api.tomtom.com/traffic/services/4/flowSegmentData/absolute/12/json?point=-8.05,-34.9&unit=kmph&key={CHAVE}
```

Campos úteis: `currentSpeed`, `freeFlowSpeed`, `confidence` e `roadClosure`. [Documentação](https://docs.tomtom.com/traffic-api/documentation/tomtom-maps/v1/traffic-flow/flow-segment-data).

Não verifiquei se os termos permitem guardar as respostas. Até confirmar, use só para exibir o momento, com cache curto e sem gravar no banco.

## 8. Transporte público 🟡 (pós-MVP)

- GTFS estático do Grande Recife: `https://www.granderecife.pe.gov.br/gtfs/gtfs.zip`, endereço enviado em setembro de 2026 ao [catálogo da MobilityData](https://github.com/MobilityData/mobility-database-catalogs/issues/1659). A licença não é informada.
- O consórcio lançou em agosto de 2026 a plataforma [Rumo](https://www.cnfpe.com.br/2026/08/26/grande-recife-lanca-plataforma-digital-com-informacoes-em-tempo-real-sobre-onibus/), com ônibus em tempo real. Não encontrei API aberta.

## 9. Complementos da CTTU ✅

- Sinistros de 2015 a 2024: <https://dados.recife.pe.gov.br/dataset/acidentes-de-transito-com-e-sem-vitimas>
- Faixas e corredores de ônibus, com GeoJSON: <https://dados.recife.pe.gov.br/dataset/faixas-e-corredores-de-onibus>

## Créditos obrigatórios no site

> Trânsito: CTTU e Prefeitura do Recife (ODbL). Clima histórico: INMET. Previsão: Open-Meteo (CC BY 4.0). Weather data © OpenWeather. Mapa © colaboradores do OpenStreetMap.
