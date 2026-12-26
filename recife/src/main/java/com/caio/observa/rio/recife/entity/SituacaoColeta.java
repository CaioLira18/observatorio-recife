package com.caio.observa.rio.recife.entity;

import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Resultado de uma execução do ETL. */
@Getter
@RequiredArgsConstructor
public enum SituacaoColeta {

	EM_ANDAMENTO("em_andamento"),
	OK("ok"),
	ERRO("erro");

	/** Valor gravado no banco. */
	@EnumeratedValue
	private final String valor;

}
