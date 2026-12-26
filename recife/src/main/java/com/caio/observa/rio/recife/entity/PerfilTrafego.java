package com.caio.observa.rio.recife.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Comportamento típico de um equipamento por tipo de dia, hora e faixa de chuva. */
@Entity
@Immutable
@Table(name = "perfil_trafego")
@IdClass(PerfilTrafego.Chave.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PerfilTrafego {

	@Id
	@Column(name = "equipamento_id")
	private Integer equipamentoId;

	@Id
	@Enumerated(EnumType.STRING)
	@Column(name = "tipo_dia")
	private TipoDia tipoDia;

	/** De 0 a 23, no fuso America/Recife. */
	@Id
	@Column(name = "hora_local")
	private Short horaLocal;

	@Id
	@Enumerated(EnumType.STRING)
	@Column(name = "faixa_chuva")
	private FaixaChuva faixaChuva;

	@Column(name = "velocidade_mediana", nullable = false)
	private Float velocidadeMediana;

	@Column(name = "veiculos_mediana", nullable = false)
	private Float veiculosMediana;

	/** Tamanho da amostra. O site avisa quando for pequena. */
	@Column(name = "horas_observadas", nullable = false)
	private Integer horasObservadas;

	public record Chave(Integer equipamentoId, TipoDia tipoDia, Short horaLocal, FaixaChuva faixaChuva)
			implements Serializable {
	}

}
