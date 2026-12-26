package com.caio.observa.rio.recife.dto;

import com.caio.observa.rio.recife.entity.Equipamento;

/** Bairro, latitude e longitude podem ser nulos em equipamentos sem localização. */
public record EquipamentoResposta(Integer id, String codigo, String tipo, String endereco, BairroResposta bairro,
		Double latitude, Double longitude) {

	public static EquipamentoResposta de(Equipamento e) {
		var bairro = e.getBairro() == null ? null : BairroResposta.de(e.getBairro());
		return new EquipamentoResposta(e.getId(), e.getCodigo(), e.getTipo().getValor(), e.getEndereco(), bairro,
				e.getLatitude(), e.getLongitude());
	}

}
