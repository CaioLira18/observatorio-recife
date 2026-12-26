package com.caio.observa.rio.recife.entity;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Dia da semana usado nos perfis. Feriados contam como domingo. */
@Getter
@RequiredArgsConstructor
public enum TipoDia {

	SEGUNDA("seg"),
	TERCA("ter"),
	QUARTA("qua"),
	QUINTA("qui"),
	SEXTA("sex"),
	SABADO("sab"),
	DOMINGO_OU_FERIADO("dom_feriado");

	/** Valor gravado no banco. */
	@EnumeratedValue
	private final String valor;

}
