package com.caio.observa.rio.recife.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.caio.observa.rio.recife.entity.Bairro;
import com.caio.observa.rio.recife.entity.Equipamento;
import com.caio.observa.rio.recife.entity.TipoEquipamento;
import com.caio.observa.rio.recife.repository.EquipamentoRepository;
import com.caio.observa.rio.recife.service.PerfilService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(EquipamentoController.class)
class EquipamentoControllerTests {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private EquipamentoRepository equipamentos;

	@MockitoBean
	private PerfilService perfis;

	@Test
	void listaComFiltros() throws Exception {
		var bairro = mock(Bairro.class);
		given(bairro.getId()).willReturn(7);
		given(bairro.getNome()).willReturn("Boa Viagem");
		var ponto = equipamento();
		given(ponto.getBairro()).willReturn(bairro);
		given(ponto.getLatitude()).willReturn(-8.12);
		given(equipamentos.buscar(7, TipoEquipamento.LOMBADA)).willReturn(List.of(ponto));

		mvc.perform(get("/api/v1/equipamentos?bairroId=7&tipo=lombada"))
			.andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", "max-age=86400, public"))
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].tipo").value("lombada"))
			.andExpect(jsonPath("$.itens[0].bairro.nome").value("Boa Viagem"))
			.andExpect(jsonPath("$.itens[0].latitude").value(-8.12));
	}

	@Test
	void semFiltrosMantemCamposNulos() throws Exception {
		var ponto = equipamento();
		given(ponto.getLatitude()).willReturn(null);
		given(equipamentos.buscar(null, null)).willReturn(List.of(ponto));

		mvc.perform(get("/api/v1/equipamentos"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("\"latitude\":null")))
			.andExpect(content().string(containsString("\"bairro\":null")));
	}

	@Test
	void recusaParametrosInvalidos() throws Exception {
		for (var consulta : List.of("tipo=radar", "bairroId=abc")) {
			mvc.perform(get("/api/v1/equipamentos?" + consulta))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400));
		}
	}

	private static Equipamento equipamento() {
		var ponto = mock(Equipamento.class);
		given(ponto.getId()).willReturn(12);
		given(ponto.getCodigo()).willReturn("9111");
		given(ponto.getTipo()).willReturn(TipoEquipamento.LOMBADA);
		return ponto;
	}

}
