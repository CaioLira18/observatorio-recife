package com.caio.observa.rio.recife.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Lombada eletrônica ou fotossensor da CTTU. */
@Entity
@Immutable
@Table(name = "equipamento")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Equipamento {

	@Id
	private Integer id;

	/** Código da CTTU sem prefixo: "9111", não "CTTU-9111". */
	@Column(nullable = false, unique = true)
	private String codigo;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoEquipamento tipo;

	private String endereco;

	@Column(name = "limite_kmh")
	private Short limiteKmh;

	/** Nula em equipamentos antigos, fora da lista atual. */
	private Double latitude;

	/** Nula em equipamentos antigos, fora da lista atual. */
	private Double longitude;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "bairro_id")
	private Bairro bairro;

	/** Referência em km/h para medir lentidão, calculada pelo ETL. */
	@Column(name = "velocidade_livre")
	private Float velocidadeLivre;

}
