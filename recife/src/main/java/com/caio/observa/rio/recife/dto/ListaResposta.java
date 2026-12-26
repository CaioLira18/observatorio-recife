package com.caio.observa.rio.recife.dto;

import java.util.List;

public record ListaResposta<T>(List<T> itens, int total) {

	public static <T> ListaResposta<T> de(List<T> itens) {
		return new ListaResposta<>(itens, itens.size());
	}

}
