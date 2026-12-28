"""Grava os dados da CTTU. Rodar de novo atualiza as mesmas linhas."""

import hashlib
import logging

import pandas as pd
import psycopg

from observatorio.banco import registrar_coleta
from observatorio.fontes import cttu
from observatorio.portal import CSV_EQUIPAMENTOS, PAGINA_VELOCIDADE, Portal

log = logging.getLogger(__name__)

# Arquivos com defeito na origem, já analisados. Sem isto, toda coleta terminaria em erro.
# A chave é o hash do conteúdo: uma versão corrigida é carregada normalmente.
DEFEITUOSOS = {
    "6e7acb49cfc79a287a7090bac15ff10acac5d99a659078e639c6cbdc27e02852": (
        "lombadas de maio de 2025, com colunas deslocadas e sem as duas últimas faixas"
    ),
}


def gravar_equipamentos(con: psycopg.Connection, equipamentos: pd.DataFrame) -> int:
    linhas = equipamentos.astype(object).where(equipamentos.notna(), None)
    with con.transaction(), con.cursor() as cur:
        cur.executemany(
            """INSERT INTO equipamento (codigo, tipo, endereco, limite_kmh, latitude, longitude)
               VALUES (%(codigo)s, %(tipo)s, %(endereco)s, %(limite_kmh)s,
                       %(latitude)s, %(longitude)s)
               ON CONFLICT (codigo) DO UPDATE SET
                   tipo = excluded.tipo, endereco = excluded.endereco,
                   limite_kmh = excluded.limite_kmh,
                   latitude = excluded.latitude, longitude = excluded.longitude""",
            linhas.to_dict("records"),
        )
    return len(linhas)


def gravar_arquivo(
    con: psycopg.Connection, coleta_id: int, url: str, conteudo: bytes, ano: int
) -> int | None:
    """Carrega um CSV mensal em uma transação. Devolve None se o conteúdo foi pulado."""
    sha256 = hashlib.sha256(conteudo).hexdigest()
    if sha256 in DEFEITUOSOS:
        log.warning("Ignorado por defeito na origem: %s", DEFEITUOSOS[sha256])
        return None
    if con.execute("SELECT 1 FROM arquivo_fonte WHERE sha256 = %s", (sha256,)).fetchone():
        return None
    horas = cttu.ler_velocidade(conteudo, ano)
    with con.transaction(), con.cursor() as cur:
        # Equipamento antigo pode não estar na lista atual. Entra sem localização.
        cur.executemany(
            "INSERT INTO equipamento (codigo, tipo) VALUES (%s, %s) ON CONFLICT DO NOTHING",
            [(c, cttu.tipo_do_codigo(c)) for c in horas["codigo"].unique()],
        )
        cur.execute(
            """CREATE TEMP TABLE carga (
                codigo text, hora timestamptz, veiculos integer, veiculos_ate_20 integer,
                velocidade_media real, intervalos smallint
            ) ON COMMIT DROP"""
        )
        with cur.copy(
            """COPY carga (codigo, hora, veiculos, veiculos_ate_20, velocidade_media, intervalos)
               FROM STDIN"""
        ) as copia:
            for h in horas.itertuples(index=False):
                media = None if pd.isna(h.velocidade_media) else h.velocidade_media
                copia.write_row(
                    (h.codigo, h.hora, h.veiculos, h.veiculos_ate_20, media, h.intervalos)
                )
        cur.execute(
            """INSERT INTO trafego_horario
                   (equipamento_id, hora, veiculos, veiculos_ate_20, velocidade_media, intervalos)
               SELECT e.id, c.hora, c.veiculos, c.veiculos_ate_20, c.velocidade_media, c.intervalos
               FROM carga c JOIN equipamento e USING (codigo)
               ON CONFLICT (equipamento_id, hora) DO UPDATE SET
                   veiculos = excluded.veiculos, veiculos_ate_20 = excluded.veiculos_ate_20,
                   velocidade_media = excluded.velocidade_media, intervalos = excluded.intervalos"""
        )
        cur.execute(
            "INSERT INTO arquivo_fonte (sha256, url, coleta_id) VALUES (%s, %s, %s)",
            (sha256, url, coleta_id),
        )
    return len(horas)


def coletar_equipamentos(con: psycopg.Connection, portal: Portal) -> int:
    with registrar_coleta(con, "cttu-equipamentos") as coleta:
        coleta.linhas = gravar_equipamentos(
            con, cttu.ler_equipamentos(portal.baixar(CSV_EQUIPAMENTOS))
        )
    return coleta.linhas


def coletar_trafego(con: psycopg.Connection, portal: Portal, anos: list[int]) -> list[str]:
    """Carrega os meses novos e devolve os erros. Um arquivo ruim não impede os outros."""
    with registrar_coleta(con, "cttu-velocidade") as coleta:
        conhecidas = {url for (url,) in con.execute("SELECT url FROM arquivo_fonte")}
        for ano in anos:
            pagina = portal.baixar(PAGINA_VELOCIDADE.format(ano=ano)).decode("utf-8")
            links = cttu.listar_csvs(pagina)
            if not links:
                coleta.erros.append(f"{ano}: nenhum CSV na página")
            for url in links:
                nome = f"{ano}/{url.rsplit('/', 1)[-1]}"
                if url in conhecidas:
                    log.info("%s: já carregado", nome)
                    continue
                try:
                    linhas = gravar_arquivo(con, coleta.id, url, portal.baixar(url), ano)
                except Exception as erro:  # noqa: BLE001 - vai para a tabela coleta
                    log.error("%s: %s", nome, erro)
                    coleta.erros.append(f"{nome}: {erro}")
                    continue
                coleta.linhas += linhas or 0
                log.info("%s: %s", nome, "pulado" if linhas is None else f"{linhas} horas")
    return coleta.erros
