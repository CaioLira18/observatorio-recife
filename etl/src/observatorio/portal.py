"""Acesso ao portal de dados abertos, no ritmo que o robots.txt pede."""

import time

import httpx

BASE = "https://dados.recife.pe.gov.br/dataset"
PAGINA_VELOCIDADE = BASE + "/velocidade-das-vias-quantitativo-por-velocidade-media-{ano}"
CSV_EQUIPAMENTOS = (
    BASE + "/9acffb30-ed06-4b16-84ff-710478f18760/resource/36c2b47b-f439-4895-8b65-3f3dda36a4a7"
    "/download/lista-de-equipamentos-de-fiscalizacao-de-transito.csv"
)
INTERVALO_S = 10
TENTATIVAS = 3


class Portal:
    def __init__(self, cliente: httpx.Client | None = None, dormir=time.sleep):
        self._cliente = cliente or httpx.Client(
            follow_redirects=True, timeout=120, headers={"User-Agent": "observatorio-etl"}
        )
        self._dormir = dormir
        self._acessou = False

    def baixar(self, url: str) -> bytes:
        """Falha temporária ganha nova tentativa. Erro 4xx, como link morto, não."""
        for tentativa in range(1, TENTATIVAS + 1):
            if self._acessou:
                self._dormir(INTERVALO_S * tentativa)
            self._acessou = True
            try:
                resposta = self._cliente.get(url)
                resposta.raise_for_status()
                return resposta.content
            except httpx.HTTPStatusError as erro:
                if erro.response.status_code < 500 or tentativa == TENTATIVAS:
                    raise
            except httpx.TransportError:
                if tentativa == TENTATIVAS:
                    raise
        raise AssertionError("inalcançável")
