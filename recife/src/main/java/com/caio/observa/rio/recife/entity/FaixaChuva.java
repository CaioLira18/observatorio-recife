package com.caio.observa.rio.recife.entity;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Intensidade da chuva na hora. Os limites estão em docs/05-modelo-de-dados.md. */
@Getter
@RequiredArgsConstructor
public enum FaixaChuva {

	TODAS("todas"),
	SEM("sem"),
	FRACA("fraca"),
	MODERADA("moderada"),
	FORTE("forte");

	/** Valor gravado no banco. */
	@EnumeratedValue
	private final String valor;

}
