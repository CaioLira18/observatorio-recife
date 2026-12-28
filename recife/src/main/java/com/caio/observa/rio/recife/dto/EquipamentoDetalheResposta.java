package com.caio.observa.rio.recife.dto;

import com.caio.observa.rio.recife.entity.Equipamento;

/** Só id, código e tipo estão sempre preenchidos. Velocidades em km/h. */
public record EquipamentoDetalheResposta(Integer id, String codigo, String tipo, String endereco,
		BairroResposta bairro, Double latitude, Double longitude, Short limiteKmh, Float velocidadeLivre) {

	public static EquipamentoDetalheResposta de(Equipamento e) {
		var bairro = e.getBairro() == null ? null : BairroResposta.de(e.getBairro());
		return new EquipamentoDetalheResposta(e.getId(), e.getCodigo(), e.getTipo().getValor(), e.getEndereco(),
				bairro, e.getLatitude(), e.getLongitude(), e.getLimiteKmh(), e.getVelocidadeLivre());
	}

}
