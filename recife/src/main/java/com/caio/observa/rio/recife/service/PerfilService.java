package com.caio.observa.rio.recife.service;

import com.caio.observa.rio.recife.dto.PerfilResposta;
import com.caio.observa.rio.recife.entity.Equipamento;
import com.caio.observa.rio.recife.entity.FaixaChuva;
import com.caio.observa.rio.recife.entity.TipoDia;
import com.caio.observa.rio.recife.repository.FeriadoRepository;
import com.caio.observa.rio.recife.repository.PerfilTrafegoRepository;
import com.caio.observa.rio.recife.repository.TrafegoHorarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PerfilService {

	private final PerfilTrafegoRepository perfis;

	private final TrafegoHorarioRepository trafego;

	private final FeriadoRepository feriados;

	private final Clock relogio;

	public PerfilResposta montar(Equipamento equipamento, TipoDia tipoDia, FaixaChuva chuva) {
		var horas = perfis
			.findByEquipamentoIdAndTipoDiaAndFaixaChuvaOrderByHoraLocal(equipamento.getId(), tipoDia, chuva)
			.stream()
			.map(PerfilResposta.Hora::de)
			.toList();
		return new PerfilResposta(equipamento.getId(), tipoDia.getValor(), chuva.getValor(),
				equipamento.getVelocidadeLivre(), periodo(equipamento.getId()), horas);
	}

	public TipoDia tipoDeHoje() {
		var hoje = LocalDate.now(relogio);
		if (feriados.existsByData(hoje)) {
			return TipoDia.DOMINGO_OU_FERIADO;
		}
		// O enum segue a ordem de DayOfWeek: de segunda a domingo.
		return TipoDia.values()[hoje.getDayOfWeek().ordinal()];
	}

	private PerfilResposta.Periodo periodo(Integer equipamentoId) {
		var periodo = trafego.buscarPeriodoDoPerfil(equipamentoId);
		return periodo.de() == null ? null : new PerfilResposta.Periodo(dia(periodo.de()), dia(periodo.ate()));
	}

	private LocalDate dia(Instant hora) {
		return LocalDate.ofInstant(hora, relogio.getZone());
	}

}
