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

/** Condição do tempo em uma hora. Medida ausente é nula, nunca zero. */
@Entity
@Immutable
@Table(name = "clima_horario")
@IdClass(ClimaHorario.Chave.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClimaHorario {

	/** Por exemplo, "inmet:A301" ou "openweather". */
	@Id
	private String fonte;

	@Id
	private Instant hora;

	@Column(name = "chuva_mm")
	private Float chuvaMm;

	private Float temperatura;

	private Float umidade;

	@Column(name = "vento_ms")
	private Float ventoMs;

	public record Chave(String fonte, Instant hora) implements Serializable {
	}

}
