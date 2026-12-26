package com.caio.observa.rio.recife.dto;

import com.caio.observa.rio.recife.entity.Bairro;

public record BairroResposta(Integer id, String nome) {

	public static BairroResposta de(Bairro bairro) {
		return new BairroResposta(bairro.getId(), bairro.getNome());
	}

}
