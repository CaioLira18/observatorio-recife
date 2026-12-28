import httpx
import pytest

from observatorio.portal import Portal


def portal(respostas):
    pausas = []
    fila = iter(respostas)
    cliente = httpx.Client(transport=httpx.MockTransport(lambda _: httpx.Response(next(fila))))
    return Portal(cliente, pausas.append), pausas


def test_espera_entre_acessos():
    p, pausas = portal([200, 200])
    p.baixar("https://x.br/a")
    p.baixar("https://x.br/b")
    assert pausas == [10]


def test_tenta_de_novo_com_espera_crescente():
    p, pausas = portal([503, 503, 200])
    p.baixar("https://x.br/a")
    assert pausas == [20, 30]


@pytest.mark.parametrize("respostas", [[404], [503, 503, 503]])
def test_desiste(respostas):
    with pytest.raises(httpx.HTTPStatusError):
        portal(respostas)[0].baixar("https://x.br/a")
