package com.caio.observa.rio.recife.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Registro de uma execução do ETL para uma fonte. */
@Entity
@Immutable
@Table(name = "coleta")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Coleta {

	@Id
	private Long id;

	@Column(nullable = false)
	private String fonte;

	@Column(name = "iniciada_em", nullable = false)
	private Instant iniciadaEm;

	@Column(name = "terminada_em")
	private Instant terminadaEm;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private SituacaoColeta situacao;

	private Integer linhas;

	private String erro;

}
