from itertools import count

import psycopg
import pytest
from testcontainers.community.postgres import PostgresContainer

from observatorio.banco import migrar
from observatorio.fontes.cttu import COLUNAS_VELOCIDADE, QUANTIDADES

_numero = count()


@pytest.fixture(scope="session")
def servidor():
    with PostgresContainer("postgis/postgis:17-3.5", driver=None) as postgres:
        yield postgres


@pytest.fixture
def con(servidor):
    """Banco novo por teste, já migrado."""
    nome = f"teste_{next(_numero)}"
    with psycopg.connect(servidor.get_connection_url(), autocommit=True) as admin:
        admin.execute(f"CREATE DATABASE {nome}")
    with psycopg.connect(servidor.get_connection_url(), dbname=nome, autocommit=True) as conexao:
        migrar(conexao)
        yield conexao


@pytest.fixture
def csv():
    """Monta um CSV de velocidade a partir de dicionários com o que muda em cada linha."""

    def montar(*linhas, sem_coluna=None):
        colunas = [c for c in COLUNAS_VELOCIDADE if c != sem_coluna]
        padrao = {
            "mes": 1,
            "equipamento": "CTTU-9111",
            "faixa": "A",
            "data": "2026-01-05",
            "hora": 7,
            "minutos_intervalo": "00:00-00:15",
            **dict.fromkeys(QUANTIDADES, 0),
        }
        texto = [";".join(colunas)]
        texto += [";".join(str({**padrao, **linha}[c]) for c in colunas) for linha in linhas]
        return "\r\n".join(texto).encode()

    return montar
