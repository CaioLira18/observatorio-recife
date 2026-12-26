# 09 - Regras de commits

Estas regras valem para todo commit do repositório, inclusive os de documentação. Seguem o padrão [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/), com o tipo em inglês e a descrição em português.

## Formato

```text
<tipo>(<escopo>): <descrição no imperativo>

<corpo opcional: o porquê da mudança>

<rodapé opcional: referências>
```

Exemplos:

```text
feat(etl): carrega CSV mensal da CTTU com validação de colunas
fix(api): corrige fuso de horas no endpoint de histórico
docs(modelo): explica a regra de velocidade livre
```

## Tipos

| Tipo | Quando usar |
|---|---|
| `feat` | Funcionalidade nova, visível para o usuário ou para outra parte do sistema |
| `fix` | Correção de erro |
| `docs` | Só documentação, inclusive os arquivos de `docs/` e o README |
| `test` | Só testes, sem mudar o código de produção |
| `refactor` | Reorganização do código sem mudar comportamento |
| `perf` | Melhoria de desempenho, como índice ou cache |
| `build` | Dependências, Docker e arquivos de build |
| `ci` | GitHub Actions e automações |
| `chore` | Tarefas de manutenção que não se encaixam acima |

## Escopos

Use um dos nomes abaixo. Omita o escopo quando a mudança for transversal.

| Escopo | Parte do projeto |
|---|---|
| `etl` | Coleta, carga e cálculos em Python |
| `previsao` | Modelo de previsão de picos |
| `resumo` | Resumo diário com IA |
| `api` | API Spring Boot |
| `web` | Site React |
| `banco` | Migrações e modelo de dados |
| `docs` | Documentação |
| `infra` | Docker, Render, Vercel e segredos de configuração |

## Regras da descrição

- Escreva no **imperativo**: "adiciona", "corrige", "remove". Não use "adicionando" nem "adicionou".
- Use até **72 caracteres** na primeira linha, contando o tipo e o escopo.
- Comece com letra minúscula e não termine com ponto.
- Diga **o que** mudou. Se a escolha não for óbvia, explique **o porquê** no corpo.
- Um commit faz **uma** coisa. Se a descrição precisar de "e", provavelmente são dois commits.

## Corpo e rodapé

- Separe o corpo do título com uma linha em branco. Quebre as linhas em cerca de 72 caracteres.
- Quando a mudança fechar uma issue, use `Closes #123` no rodapé.
- Quando uma decisão do [README de documentação](README.md) mudar, atualize o documento correspondente no mesmo commit.
- Commits gerados com ajuda de IA devem manter a linha `Co-Authored-By` que a ferramenta incluir.

## Mudanças de comportamento

Se a mudança quebrar algo que já existe, como um endpoint da API ou uma coluna do banco, escreva `!` depois do tipo e explique no rodapé:

```text
feat(api)!: troca o parâmetro chuva por chuvaFaixa

BREAKING CHANGE: clientes que usavam ?chuva=forte precisam trocar para ?chuvaFaixa=forte.
```

## O que evitar

| Evite | Prefira |
|---|---|
| `ajustes` | `fix(etl): ignora linhas com quantidade negativa` |
| `WIP`, `teste`, `asdf` | Commit só quando o trecho estiver funcionando, ou use `git stash` |
| `Update index.html` | `docs(web): atualiza texto de créditos do mapa` |
| Misturar código e formatação | Faça a formatação em commit separado, tipo `style` ou `refactor` |
| Commitar segredos, `.env` ou CSVs brutos | Use variáveis de ambiente e o `.gitignore` |

## Antes de commitar

- O código compila e os testes da parte alterada passam.
- Nenhum segredo entrou no commit. Confira com `git diff --staged`.
- A descrição segue o formato acima.
