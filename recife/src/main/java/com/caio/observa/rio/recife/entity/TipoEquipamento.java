package com.caio.observa.rio.recife.entity;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Tipo do ponto de monitoramento da CTTU. */
@Getter
@RequiredArgsConstructor
public enum TipoEquipamento {

	LOMBADA("lombada"),
	FOTOSSENSOR("fotossensor");

	/** Valor gravado no banco. */
	@EnumeratedValue
	private final String valor;

}
