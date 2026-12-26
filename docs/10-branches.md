# 10 - Regras de branches

Este documento define como criar, nomear e integrar branches. Ele vale para todo o repositório. Os commits seguem [09 - Regras de commits](09-commits.md).

## Branch principal

- A branch `main` é a versão que está no ar ou pronta para ir ao ar.
- **Não commite direto na `main`.** Toda mudança entra por uma branch e um pull request.
- A `main` deve sempre passar nos testes do CI.

## Criar uma branch

Sempre parta da `main` atualizada:

```bash
git checkout main
git pull origin main
git checkout -b feat/carga-cttu-janeiro
```

Não crie uma branch a partir de outra branch de funcionalidade, a não ser que a dependência seja combinada antes.

## Nome

```text
<tipo>/<descrição-curta>
```

- **Tipo:** o mesmo dos commits (`feat`, `fix`, `docs`, `test`, `refactor`, `perf`, `build`, `ci`, `chore`).
- **Descrição:** de 2 a 5 palavras, em minúsculas, sem acento, separadas por hífen.
- Use o nome do **assunto**, não o da pessoa nem a data.

| Bom | Ruim |
|---|---|
| `feat/api-endpoint-status` | `minha-branch` |
| `fix/fuso-horario-inmet` | `Fix_Fuso` |
| `feat/fase-1-carga-historica` | `teste2` |
| `docs/regras-branches` | `docs/alteracoes-finais-v2` |

Quando o trabalho seguir uma fase do [roteiro](08-roteiro.md), inclua a fase na descrição: `feat/fase-2-deploy-render`.

## Tamanho e duração

- Uma branch resolve **uma** coisa. Se o pull request ficar grande demais para revisar, divida em branches menores.
- Integre o quanto antes. Branch aberta por mais de uma semana tende a gerar conflito.
- Apague a branch depois de integrada, tanto a local quanto a remota.

## Atualizar a branch

Antes de abrir ou atualizar um pull request, traga as mudanças da `main`:

```bash
git fetch origin
git rebase origin/main
```

- Use `rebase` apenas em branch que é só sua. Depois de um `rebase`, envie com `git push --force-with-lease`, nunca com `--force`.
- Se a branch já estiver em revisão por outra pessoa, use `git merge origin/main` em vez de `rebase`.

## Pull request

- Abra um pull request para a `main` assim que a branch tiver um primeiro resultado que possa ser visto ou testado. Não precisa esperar terminar.
- O título segue o formato de commit: `feat(api): adiciona endpoint de status`.
- A descrição deve responder: **o que muda**, **por que**, **como testar** e **o que ficou de fora**.
- Pull request com o CI vermelho não é integrado.
- Integre com **squash merge**, para que a `main` tenha um commit por funcionalidade. A mensagem final do squash segue as regras de commit.

## Hotfix

Correção urgente em produção segue o mesmo caminho, com branch curta a partir da `main`:

```bash
git checkout -b fix/hotfix-api-cors main
```

Depois de integrada, confirme no site que o problema sumiu e anote a causa no pull request.

## Proibições

- Não reescreva a `main` com `--force`.
- Não deixe segredos em nenhuma branch. Se um segredo for commitado por engano, troque a chave antes de qualquer outra coisa. Apagar o commit não basta.
- Não nomeie branch com dados pessoais.
