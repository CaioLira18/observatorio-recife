import hashlib

import pytest

from observatorio import carga
from observatorio.banco import migrar
from observatorio.carga import coletar_equipamentos, coletar_trafego
from observatorio.portal import CSV_EQUIPAMENTOS, PAGINA_VELOCIDADE

A, B, C = (f"https://x.br/r/{n}/download/{n}.csv" for n in "abc")


class PortalFalso:
    def __init__(self, arquivos):
        self.arquivos = arquivos
        links = "".join(f'<a href="{u}">' for u in arquivos)
        self.paginas = {PAGINA_VELOCIDADE.format(ano=2026): links.encode()}
        self.baixados = []

    def baixar(self, url):
        self.baixados.append(url)
        return {**self.arquivos, **self.paginas}[url]


def trafego(con):
    return con.execute(
        """SELECT e.codigo, t.hora, t.veiculos, t.velocidade_media, t.intervalos
           FROM trafego_horario t JOIN equipamento e ON e.id = t.equipamento_id ORDER BY 1, 2"""
    ).fetchall()


def coletas(con):
    return con.execute("SELECT situacao, linhas, erro FROM coleta ORDER BY id").fetchall()


def test_migrar_de_novo_nao_faz_nada(con):
    assert migrar(con) == []


def test_migrar_aceita_tabelas_criadas_a_mao(con, csv):
    coletar_trafego(con, PortalFalso({A: csv({})}), [2026])
    con.execute("DROP TABLE migracao")
    assert migrar(con) == ["001_esquema_inicial.sql"]
    assert len(trafego(con)) == 1


def test_carregar_duas_vezes_da_o_mesmo_resultado(con, csv):
    arquivos = {A: csv({"qtd_31a40km": 2}, {"hora": 8})}
    assert coletar_trafego(con, PortalFalso(arquivos), [2026]) == []
    antes = trafego(con)
    portal = PortalFalso(arquivos)
    assert coletar_trafego(con, portal, [2026]) == []
    assert trafego(con) == antes
    assert len(antes) == 2
    assert antes[1][3] is None
    assert A not in portal.baixados
    assert coletas(con) == [("ok", 2, None), ("ok", 0, None)]


def test_mesmo_conteudo_em_outro_link_nao_conta_de_novo(con, csv):
    conteudo = csv({"qtd_31a40km": 2})
    coletar_trafego(con, PortalFalso({A: conteudo, B: conteudo}), [2026])
    assert coletas(con) == [("ok", 1, None)]


def test_versao_nova_do_mes_atualiza_as_linhas(con, csv):
    coletar_trafego(con, PortalFalso({A: csv({"qtd_31a40km": 2})}), [2026])
    coletar_trafego(con, PortalFalso({B: csv({"qtd_31a40km": 9})}), [2026])
    assert [linha[2] for linha in trafego(con)] == [9]


def test_arquivo_ruim_nao_grava_nada_nem_impede_os_outros(con, csv):
    ruim = csv({"equipamento": "CTTU-1"}, {"equipamento": "CTTU-1", "hora": 99})
    erros = coletar_trafego(con, PortalFalso({A: ruim, B: csv({})}), [2026])
    assert len(erros) == 1
    assert [linha[0] for linha in trafego(con)] == ["9111"]
    situacao, linhas, erro = coletas(con)[0]
    assert (situacao, linhas) == ("erro", 1)
    assert "2026/a.csv" in erro


def test_defeito_conhecido_nao_vira_erro(con, csv, monkeypatch):
    ruim = csv({"hora": 99})
    monkeypatch.setitem(carga.DEFEITUOSOS, hashlib.sha256(ruim).hexdigest(), "teste")
    assert coletar_trafego(con, PortalFalso({A: ruim}), [2026]) == []
    assert coletas(con) == [("ok", 0, None)]


def test_pagina_sem_csv_vira_erro(con):
    assert coletar_trafego(con, PortalFalso({}), [2026]) == ["2026: nenhum CSV na página"]


def test_lista_completa_equipamento_criado_pelo_trafego(con, csv):
    coletar_trafego(con, PortalFalso({A: csv({})}), [2026])
    portal = PortalFalso({})
    portal.arquivos[CSV_EQUIPAMENTOS] = (
        b"identificacao_equipamento;local_instalacao;latitude;longitude;velocidade_fiscalizada\n"
        b"9111;RUA A;-8.06;-34.92;40 Km/h\n9449;RUA B;-8.07;-34.93;40 km/h e 60 Km/h\n"
    )
    assert coletar_equipamentos(con, portal) == 2
    assert con.execute(
        "SELECT codigo, endereco, limite_kmh, latitude FROM equipamento ORDER BY codigo"
    ).fetchall() == [("9111", "RUA A", 40, -8.06), ("9449", "RUA B", None, -8.07)]


def test_falha_na_coleta_fica_registrada(con):
    with pytest.raises(KeyError):
        coletar_equipamentos(con, PortalFalso({}))
    assert coletas(con)[0][0] == "erro"
