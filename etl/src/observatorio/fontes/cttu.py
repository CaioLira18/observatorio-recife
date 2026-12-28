"""Leitura dos arquivos da CTTU. Só transforma dados, sem rede nem banco."""

import io
import logging
import re
from html import unescape

import pandas as pd

log = logging.getLogger(__name__)

FUSO = "America/Recife"

# Valor usado para cada faixa de velocidade. Regra em docs/05-modelo-de-dados.md.
PONTO_MEDIO = {
    "qtd_0a10km": 5.0,
    "qtd_11a20km": 15.5,
    "qtd_21a30km": 25.5,
    "qtd_31a40km": 35.5,
    "qtd_41a50km": 45.5,
    "qtd_51a60km": 55.5,
    "qtd_61a70km": 65.5,
    "qtd_71a80km": 75.5,
    "qtd_81a90km": 85.5,
    "qtd_91a100km": 95.5,
    "qtd_acimade100km": 105.0,
}
QUANTIDADES = list(PONTO_MEDIO)
CHAVE = ["equipamento", "faixa", "data", "hora", "minutos_intervalo"]
# Os fotossensores de 2025 não têm a coluna "ano", que é conferida pela data.
COLUNAS_VELOCIDADE = ["mes", *CHAVE, *QUANTIDADES]
COLUNAS_EQUIPAMENTO = [
    "identificacao_equipamento",
    "local_instalacao",
    "latitude",
    "longitude",
    "velocidade_fiscalizada",
]


class ArquivoInvalido(ValueError):
    """O arquivo não tem o formato esperado e não deve ser carregado."""


def tipo_do_codigo(codigo: str) -> str:
    return "fotossensor" if codigo.startswith("FC") else "lombada"


def corrigir_texto(texto: str) -> str:
    """Desfaz a troca de codificação da origem: 'JOS\\x90' vira 'JOSÉ'.

    O texto estava em cp850 e foi lido como cp1252. Se o resultado não for só letra
    ou ordinal, a origem já estava correta e o texto volta como veio.
    """
    corrigido = ""
    for letra in texto:
        if letra.isascii():
            corrigido += letra
            continue
        try:
            byte = letra.encode("cp1252")
        except UnicodeEncodeError:
            try:
                byte = letra.encode("latin-1")
            except UnicodeEncodeError:
                return texto
        nova = byte.decode("cp850")
        if not (nova.isalpha() or nova in "ºª"):
            return texto
        corrigido += nova
    return corrigido


def _ler_csv(conteudo: bytes, colunas: list[str]) -> pd.DataFrame:
    try:
        dados = pd.read_csv(
            io.BytesIO(conteudo), sep=";", dtype=str, encoding="utf-8-sig", keep_default_na=False
        )
    except (ValueError, UnicodeDecodeError) as erro:
        raise ArquivoInvalido(f"CSV ilegível: {erro}") from erro
    # Lombadas de janeiro de 2025 trazem "hour" no lugar de "hora".
    if "hora" not in dados.columns:
        dados = dados.rename(columns={"hour": "hora"})
    faltando = [c for c in colunas if c not in dados.columns]
    if faltando:
        raise ArquivoInvalido(f"Colunas ausentes: {', '.join(faltando)}")
    if dados.empty:
        raise ArquivoInvalido("Arquivo sem linhas")
    return dados[colunas]


def ler_equipamentos(conteudo: bytes) -> pd.DataFrame:
    """Uma linha por equipamento: codigo, tipo, endereco, limite_kmh, latitude e longitude."""
    dados = _ler_csv(conteudo, COLUNAS_EQUIPAMENTO)
    codigo = dados["identificacao_equipamento"].str.strip()
    # "40 km/h e 60 Km/h" tem dois limites, um por sentido. Sem saber qual vale, fica nulo.
    limites = dados["velocidade_fiscalizada"].str.findall(r"\d+")
    try:
        saida = pd.DataFrame(
            {
                "codigo": codigo,
                "tipo": codigo.map(tipo_do_codigo),
                "endereco": dados["local_instalacao"].str.strip().map(corrigir_texto),
                "limite_kmh": [int(v[0]) if len(v) == 1 else None for v in limites],
                "latitude": pd.to_numeric(dados["latitude"]),
                "longitude": pd.to_numeric(dados["longitude"]),
            }
        )
    except ValueError as erro:
        raise ArquivoInvalido(f"Valor inválido na lista de equipamentos: {erro}") from erro
    if (codigo == "").any():
        raise ArquivoInvalido("Equipamento sem código")
    # O mesmo equipamento aparece uma vez por sentido.
    return saida.drop_duplicates("codigo").reset_index(drop=True)


def ler_velocidade(conteudo: bytes, ano: int) -> pd.DataFrame:
    """Agrega o CSV mensal por equipamento e hora, somando faixas da via e intervalos."""
    dados = _ler_csv(conteudo, COLUNAS_VELOCIDADE).apply(lambda coluna: coluna.str.strip())
    # Lombadas de abril de 2025 vêm com qtd_91a100km vazia no mês todo. Vazio só em
    # parte das linhas continua sendo erro.
    vazias = [c for c in QUANTIDADES if (dados[c] == "").all()]
    if vazias:
        log.warning("Colunas sem nenhum valor, contadas como zero: %s", ", ".join(vazias))
        dados[vazias] = "0"
    try:
        numeros = dados[["mes", "hora", *QUANTIDADES]].astype("int64")
        dia = pd.to_datetime(dados["data"], format="%Y-%m-%d")
    except ValueError as erro:
        raise ArquivoInvalido(f"Valor inválido: {erro}") from erro

    if (numeros[QUANTIDADES] < 0).any(axis=None):
        raise ArquivoInvalido("Quantidade negativa")
    if not numeros["hora"].between(0, 23).all():
        raise ArquivoInvalido("Hora fora de 0 a 23")
    if numeros["mes"].nunique() != 1:
        raise ArquivoInvalido("Mais de um mês no arquivo")
    if ((dia.dt.year != ano) | (dia.dt.month != numeros["mes"])).any():
        raise ArquivoInvalido("Data fora do mês do arquivo")
    if dados.duplicated(CHAVE).any():
        raise ArquivoInvalido("Registros repetidos")

    quantidades = numeros[QUANTIDADES]
    linhas = pd.DataFrame(
        {
            # A lista de equipamentos usa "9111" e "FC004", sem "CTTU-" nem "REC".
            "codigo": dados["equipamento"].str.removeprefix("CTTU-").str.removesuffix("REC"),
            "hora": (dia + pd.to_timedelta(numeros["hora"], unit="h")).dt.tz_localize(FUSO),
            "minutos": dados["minutos_intervalo"],
            "veiculos": quantidades.sum(axis=1),
            "veiculos_ate_20": quantidades["qtd_0a10km"] + quantidades["qtd_11a20km"],
            "soma_velocidade": quantidades.mul(pd.Series(PONTO_MEDIO)).sum(axis=1),
        }
    )
    horas = linhas.groupby(["codigo", "hora"], as_index=False).agg(
        veiculos=("veiculos", "sum"),
        veiculos_ate_20=("veiculos_ate_20", "sum"),
        soma_velocidade=("soma_velocidade", "sum"),
        intervalos=("minutos", "nunique"),
    )
    if (horas["intervalos"] > 4).any():
        raise ArquivoInvalido("Hora com mais de 4 intervalos")
    # Sem veículos, a divisão dá NaN, que vira nulo no banco.
    horas["velocidade_media"] = horas.pop("soma_velocidade") / horas["veiculos"]
    return horas


def listar_csvs(pagina: str) -> list[str]:
    """Links de CSV da página do conjunto, sem repetição e na ordem em que aparecem."""
    links = re.findall(r'href="(https://[^"]+/download/[^"]+\.csv)"', pagina)
    return list(dict.fromkeys(unescape(link).replace(":443/", "/", 1) for link in links))
