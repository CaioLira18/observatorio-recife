package com.caio.observa.rio.recife.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Tráfego de um equipamento em uma hora. */
@Entity
@Immutable
@Table(name = "trafego_horario")
@IdClass(TrafegoHorario.Chave.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TrafegoHorario {

	@Id
	@Column(name = "equipamento_id")
	private Integer equipamentoId;

	@Id
	private Instant hora;

	@Column(nullable = false)
	private Integer veiculos;

	/** Veículos que passaram a até 20 km/h. */
	@Column(name = "veiculos_ate_20", nullable = false)
	private Integer veiculosAte20;

	/** Em km/h. Nula quando nenhum veículo passou. */
	@Column(name = "velocidade_media")
	private Float velocidadeMedia;

	/** Quantos dos 4 intervalos de 15 minutos existiam no arquivo. */
	@Column(nullable = false)
	private Short intervalos;

	public record Chave(Integer equipamentoId, Instant hora) implements Serializable {
	}

}
