# ETL

Baixa os dados da CTTU, agrega por hora e grava no PostgreSQL. Exige [uv](https://docs.astral.sh/uv/).

```bash
cp .env.example .env              # preencha com o usuário de escrita
uv sync
uv run observatorio migrar        # cria ou atualiza as tabelas
uv run observatorio equipamentos  # lista de pontos
uv run observatorio trafego       # meses novos de 2025 e 2026
```

`trafego` aceita `--anos 2026`. A primeira carga leva alguns minutos, porque o portal pede 10 segundos entre acessos. Rodar de novo pula os links já carregados.

## Testes

Precisam do Docker aberto, para subir um PostGIS temporário.

```bash
uv run pytest
uv run ruff check .
```
