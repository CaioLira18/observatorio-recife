"""Migrações e registro das coletas."""

from collections.abc import Iterator
from contextlib import contextmanager
from dataclasses import dataclass, field
from importlib.resources import files

import psycopg


def migrar(con: psycopg.Connection) -> list[str]:
    """Aplica as migrações pendentes e devolve o nome delas."""
    aplicadas = []
    with con.transaction():
        # Impede que duas execuções migrem ao mesmo tempo.
        con.execute("SELECT pg_advisory_xact_lock(hashtext('observatorio-migracoes'))")
        con.execute(
            """CREATE TABLE IF NOT EXISTS migracao (
                nome text PRIMARY KEY,
                aplicada_em timestamptz NOT NULL DEFAULT now()
            )"""
        )
        feitas = {nome for (nome,) in con.execute("SELECT nome FROM migracao")}
        pasta = files("observatorio") / "sql"
        for arquivo in sorted(pasta.iterdir(), key=lambda a: a.name):
            if arquivo.name.endswith(".sql") and arquivo.name not in feitas:
                con.execute(arquivo.read_text(encoding="utf-8"))
                con.execute("INSERT INTO migracao (nome) VALUES (%s)", (arquivo.name,))
                aplicadas.append(arquivo.name)
    return aplicadas


@dataclass
class Coleta:
    id: int
    linhas: int = 0
    erros: list[str] = field(default_factory=list)


@contextmanager
def registrar_coleta(con: psycopg.Connection, fonte: str) -> Iterator[Coleta]:
    """Grava início e fim da coleta, mesmo quando ela falha. Exige conexão com autocommit."""
    (id_,) = con.execute("INSERT INTO coleta (fonte) VALUES (%s) RETURNING id", (fonte,)).fetchone()
    coleta = Coleta(id_)
    try:
        yield coleta
    except BaseException as erro:
        coleta.erros.append(f"{type(erro).__name__}: {erro}")
        raise
    finally:
        con.execute(
            """UPDATE coleta SET terminada_em = now(), situacao = %s, linhas = %s, erro = %s
               WHERE id = %s""",
            (
                "erro" if coleta.erros else "ok",
                coleta.linhas,
                "\n".join(coleta.erros) or None,
                coleta.id,
            ),
        )
