package com.caio.observa.rio.recife.dto;

import com.caio.observa.rio.recife.entity.PerfilTrafego;
import java.time.LocalDate;
import java.util.List;

/** Horas sem observação não aparecem na lista. Período é nulo em ponto sem dados. */
public record PerfilResposta(Integer equipamentoId, String tipoDia, String chuva, Float velocidadeLivre,
		Periodo periodo, List<Hora> horas) {

	public record Periodo(LocalDate de, LocalDate ate) {
	}

	public record Hora(int hora, float velocidade, int veiculos, int horasObservadas, boolean amostraPequena) {

		/** Ponto de partida do projeto, registrado em docs/06-api-rest.md. */
		private static final int AMOSTRA_MINIMA = 10;

		public static Hora de(PerfilTrafego p) {
			return new Hora(p.getHoraLocal(), p.getVelocidadeMediana(), Math.round(p.getVeiculosMediana()),
					p.getHorasObservadas(), p.getHorasObservadas() < AMOSTRA_MINIMA);
		}

	}

}
