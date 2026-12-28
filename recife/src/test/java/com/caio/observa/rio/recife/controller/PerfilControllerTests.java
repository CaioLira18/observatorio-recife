package com.caio.observa.rio.recife.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.caio.observa.rio.recife.entity.Bairro;
import com.caio.observa.rio.recife.entity.Equipamento;
import com.caio.observa.rio.recife.entity.FaixaChuva;
import com.caio.observa.rio.recife.entity.PerfilTrafego;
import com.caio.observa.rio.recife.entity.TipoDia;
import com.caio.observa.rio.recife.entity.TipoEquipamento;
import com.caio.observa.rio.recife.repository.EquipamentoRepository;
import com.caio.observa.rio.recife.repository.FeriadoRepository;
import com.caio.observa.rio.recife.repository.PerfilTrafegoRepository;
import com.caio.observa.rio.recife.repository.TrafegoHorarioRepository;
import com.caio.observa.rio.recife.service.PerfilService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Detalhe e perfil de um ponto. */
@WebMvcTest(EquipamentoController.class)
@Import(PerfilService.class)
class PerfilControllerTests {

	/** Segunda, 23h30 no Recife. Em UTC já é terça. */
	private static final Instant AGORA = Instant.parse("2026-12-29T02:30:00Z");

	private static final LocalDate HOJE = LocalDate.of(2026, 12, 28);

	@TestConfiguration
	static class RelogioFixo {

		@Bean
		Clock relogio() {
			return Clock.fixed(AGORA, ZoneId.of("America/Recife"));
		}

	}

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private EquipamentoRepository equipamentos;

	@MockitoBean
	private PerfilTrafegoRepository perfis;

	@MockitoBean
	private TrafegoHorarioRepository trafego;

	@MockitoBean
	private FeriadoRepository feriados;

	@BeforeEach
	void cadastraPonto() {
		var bairro = mock(Bairro.class);
		given(bairro.getId()).willReturn(7);
		given(bairro.getNome()).willReturn("Boa Viagem");
		var ponto = mock(Equipamento.class);
		given(ponto.getId()).willReturn(12);
		given(ponto.getCodigo()).willReturn("9111");
		given(ponto.getTipo()).willReturn(TipoEquipamento.LOMBADA);
		given(ponto.getBairro()).willReturn(bairro);
		given(ponto.getLimiteKmh()).willReturn((short) 60);
		given(ponto.getVelocidadeLivre()).willReturn(48f);
		given(equipamentos.findById(12)).willReturn(Optional.of(ponto));
		given(trafego.buscarPeriodoDoPerfil(12)).willReturn(new TrafegoHorarioRepository.Periodo(null, null));
	}

	@Test
	void detalhaPonto() throws Exception {
		mvc.perform(get("/api/v1/equipamentos/12"))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "max-age=86400, public"))
			.andExpect(jsonPath("$.codigo").value("9111"))
			.andExpect(jsonPath("$.bairro.nome").value("Boa Viagem"))
			.andExpect(jsonPath("$.limiteKmh").value(60))
			.andExpect(jsonPath("$.velocidadeLivre").value(48.0));
	}

	@Test
	void devolvePerfilFiltrado() throws Exception {
		var seteHoras = hora(7, 78);
		var oitoHoras = hora(8, 9);
		var noveHoras = hora(9, 10);
		given(perfis.findByEquipamentoIdAndTipoDiaAndFaixaChuvaOrderByHoraLocal(12, TipoDia.SEXTA, FaixaChuva.FORTE))
			.willReturn(List.of(seteHoras, oitoHoras, noveHoras));
		// 23h do dia 31 no Recife é 2h do dia 1º em UTC.
		given(trafego.buscarPeriodoDoPerfil(12)).willReturn(new TrafegoHorarioRepository.Periodo(
				Instant.parse("2025-01-01T03:00:00Z"), Instant.parse("2026-08-01T02:00:00Z")));

		mvc.perform(get("/api/v1/equipamentos/12/perfil?tipoDia=sex&chuva=forte"))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "max-age=86400, public"))
			.andExpect(jsonPath("$.equipamentoId").value(12))
			.andExpect(jsonPath("$.tipoDia").value("sex"))
			.andExpect(jsonPath("$.chuva").value("forte"))
			.andExpect(jsonPath("$.velocidadeLivre").value(48.0))
			.andExpect(jsonPath("$.periodo.de").value("2025-01-01"))
			.andExpect(jsonPath("$.periodo.ate").value("2026-07-31"))
			.andExpect(jsonPath("$.horas[0].hora").value(7))
			.andExpect(jsonPath("$.horas[0].velocidade").value(29.5))
			.andExpect(jsonPath("$.horas[0].veiculos").value(1320))
			.andExpect(jsonPath("$.horas[0].horasObservadas").value(78))
			.andExpect(jsonPath("$.horas[0].amostraPequena").value(false))
			.andExpect(jsonPath("$.horas[1].amostraPequena").value(true))
			.andExpect(jsonPath("$.horas[2].amostraPequena").value(false));
	}

	@Test
	void usaDiaAtualDoRecifeComCacheCurto() throws Exception {
		mvc.perform(get("/api/v1/equipamentos/12/perfil"))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "max-age=600, public"))
			.andExpect(jsonPath("$.tipoDia").value("seg"))
			.andExpect(jsonPath("$.chuva").value("todas"))
			.andExpect(jsonPath("$.periodo").value(nullValue()))
			.andExpect(jsonPath("$.horas").isEmpty());
	}

	@Test
	void feriadoContaComoDomingo() throws Exception {
		given(feriados.existsByData(HOJE)).willReturn(true);

		mvc.perform(get("/api/v1/equipamentos/12/perfil"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.tipoDia").value("dom_feriado"));
	}

	@Test
	void pontoInexistenteDevolve404() throws Exception {
		for (var caminho : List.of("99", "99/perfil")) {
			mvc.perform(get("/api/v1/equipamentos/" + caminho))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value(containsString("99")));
		}
	}

	@Test
	void recusaParametrosInvalidos() throws Exception {
		for (var caminho : List.of("abc", "12/perfil?tipoDia=segunda", "12/perfil?chuva=garoa")) {
			mvc.perform(get("/api/v1/equipamentos/" + caminho))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
		}
	}

	private static PerfilTrafego hora(int hora, int observadas) {
		var perfil = mock(PerfilTrafego.class);
		given(perfil.getHoraLocal()).willReturn((short) hora);
		given(perfil.getVelocidadeMediana()).willReturn(29.5f);
		given(perfil.getVeiculosMediana()).willReturn(1319.5f);
		given(perfil.getHorasObservadas()).willReturn(observadas);
		return perfil;
	}

}
