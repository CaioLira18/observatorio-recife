package com.caio.observa.rio.recife.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * Bairro do Recife. A coluna {@code limite} (PostGIS) não é mapeada, porque só o
 * ETL a usa, para descobrir o bairro de cada equipamento.
 */
@Entity
@Immutable
@Table(name = "bairro")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bairro {

	@Id
	private Integer id;

	@Column(nullable = false, unique = true)
	private String nome;

	/** Região Político-Administrativa. */
	private Short rpa;

}
