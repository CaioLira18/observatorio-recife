import pandas as pd
import pytest

from observatorio.fontes import cttu


def test_agrega_faixas_e_intervalos_da_hora(csv):
    horas = cttu.ler_velocidade(
        csv(
            {"qtd_0a10km": 1, "qtd_31a40km": 1},
            {"faixa": "B", "qtd_11a20km": 2},
            {"minutos_intervalo": "00:15-00:30", "qtd_acimade100km": 1},
            {"hora": 8, "qtd_51a60km": 3},
        ),
        2026,
    )
    sete, oito = horas.to_dict("records")
    assert sete["codigo"] == "9111"
    assert sete["veiculos"] == 5
    assert sete["veiculos_ate_20"] == 3
    assert sete["intervalos"] == 2
    assert sete["velocidade_media"] == pytest.approx((5 + 35.5 + 2 * 15.5 + 105) / 5)
    assert oito["velocidade_media"] == pytest.approx(55.5)


def test_hora_fica_no_fuso_do_recife(csv):
    horas = cttu.ler_velocidade(csv({"hora": 23, "qtd_0a10km": 1}), 2026)
    assert horas["hora"][0] == pd.Timestamp("2026-01-06T02:00:00Z")


def test_hora_sem_veiculos_nao_tem_velocidade(csv):
    horas = cttu.ler_velocidade(csv({}), 2026)
    assert horas["veiculos"][0] == 0
    assert pd.isna(horas["velocidade_media"][0])


@pytest.mark.parametrize(
    ("linhas", "motivo"),
    [
        ([{"qtd_0a10km": -1}], "negativa"),
        ([{"qtd_0a10km": "x"}], "Valor inválido"),
        ([{"hora": 24}], "Hora fora"),
        ([{"data": "2026-02-01"}], "fora do mês"),
        ([{"data": "2025-01-05"}], "fora do mês"),
        ([{}, {"faixa": "B", "qtd_91a100km": ""}], "Valor inválido"),
        ([{}, {"mes": 2, "data": "2026-02-01"}], "Mais de um mês"),
        ([{}, {}], "repetidos"),
        ([{"minutos_intervalo": str(i)} for i in range(5)], "mais de 4"),
        ([], "sem linhas"),
    ],
)
def test_recusa_arquivo_invalido(csv, linhas, motivo):
    with pytest.raises(cttu.ArquivoInvalido, match=motivo):
        cttu.ler_velocidade(csv(*linhas), 2026)


def test_le_formato_dos_fotossensores_de_2025(csv):
    linha = {"equipamento": "FC004REC", "faixa": 1, "qtd_31a40km": 1, "qtd_91a100km": ""}
    horas = cttu.ler_velocidade(
        csv({**linha, "minutos_intervalo": "0-15 "}, {**linha, "minutos_intervalo": "16-30"}), 2026
    )
    assert horas["codigo"].tolist() == ["FC004"]
    assert horas["intervalos"][0] == 2
    assert horas["velocidade_media"][0] == pytest.approx(35.5)


def test_aceita_coluna_hour(csv):
    conteudo = csv({"qtd_0a10km": 1}).replace(b";hora;", b";hour;")
    assert cttu.ler_velocidade(conteudo, 2026)["hora"][0].hour == 7


def test_recusa_coluna_faltando(csv):
    with pytest.raises(cttu.ArquivoInvalido, match="qtd_0a10km"):
        cttu.ler_velocidade(csv({}, sem_coluna="qtd_0a10km"), 2026)


@pytest.mark.parametrize(
    ("origem", "certo"),
    [
        ("AV. ENG. JOS\x90 ESTELITA, APàS", "AV. ENG. JOSÉ ESTELITA, APÓS"),
        ("PRA€A DO DERBY, SEMµFORO 516", "PRAÇA DO DERBY, SEMÁFORO 516"),
        ("AV. JOSÉ RUFINO", "AV. JOSÉ RUFINO"),
        ("AV. RECIFE", "AV. RECIFE"),
    ],
)
def test_corrige_acentos(origem, certo):
    assert cttu.corrigir_texto(origem) == certo


def test_le_equipamentos():
    dados = cttu.ler_equipamentos(
        b'"identificacao_equipamento";"local_instalacao";"latitude";"longitude";'
        b'"velocidade_fiscalizada"\n'
        b'"9111";"RUA A";"-8.06";"-34.92";"40 Km/h"\n'
        b'"9449";"RUA B";"-8.06";"-34.92";"40 km/h e 60 Km/h"\n'
        b'"FC042";"RUA C";"-8.03";"-34.89";"60 Km/h"\n'
        b'"FC042";"RUA C";"-8.03";"-34.89";"60 Km/h"\n'
    )
    assert dados["codigo"].tolist() == ["9111", "9449", "FC042"]
    assert dados["tipo"].tolist() == ["lombada", "lombada", "fotossensor"]
    assert dados["limite_kmh"][0] == 40
    assert pd.isna(dados["limite_kmh"][1])


def test_lista_csvs_sem_repetir_e_na_ordem():
    a = "https://x.br:443/dataset/1/resource/2/download/b.csv"
    b = "https://x.br:443/dataset/1/resource/1/download/a.csv"
    pagina = "".join(f'<a href="{u}">' for u in (a, b, a, a.replace(".csv", ".json")))
    assert cttu.listar_csvs(pagina) == [u.replace(":443", "") for u in (a, b)]
