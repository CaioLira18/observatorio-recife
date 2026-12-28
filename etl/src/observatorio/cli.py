"""Linha de comando do ETL."""

import argparse
import logging
import os
import sys

import psycopg
from dotenv import load_dotenv

from observatorio.banco import migrar
from observatorio.carga import coletar_equipamentos, coletar_trafego
from observatorio.portal import Portal


def main() -> int:
    parser = argparse.ArgumentParser(prog="observatorio")
    comandos = parser.add_subparsers(dest="comando", required=True)
    comandos.add_parser("migrar", help="aplica as migrações pendentes")
    comandos.add_parser("equipamentos", help="atualiza a lista de equipamentos")
    trafego = comandos.add_parser("trafego", help="carrega os meses novos de velocidade")
    trafego.add_argument("--anos", type=int, nargs="+", default=[2025, 2026])
    args = parser.parse_args()

    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    logging.getLogger("httpx").setLevel(logging.WARNING)
    load_dotenv(".env")
    url = os.environ.get("DATABASE_URL_ETL")
    if not url:
        parser.error("defina DATABASE_URL_ETL no ambiente ou em etl/.env")

    with psycopg.connect(url, autocommit=True) as con:
        if args.comando == "migrar":
            print("Aplicadas:", ", ".join(migrar(con)) or "nenhuma")
        elif args.comando == "equipamentos":
            print(coletar_equipamentos(con, Portal()), "equipamentos")
        else:
            return 1 if coletar_trafego(con, Portal(), args.anos) else 0
    return 0


if __name__ == "__main__":
    sys.exit(main())
