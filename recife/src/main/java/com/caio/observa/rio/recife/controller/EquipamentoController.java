package com.caio.observa.rio.recife.controller;

import com.caio.observa.rio.recife.dto.EquipamentoDetalheResposta;
import com.caio.observa.rio.recife.dto.EquipamentoResposta;
import com.caio.observa.rio.recife.dto.ListaResposta;
import com.caio.observa.rio.recife.dto.PerfilResposta;
import com.caio.observa.rio.recife.entity.Equipamento;
import com.caio.observa.rio.recife.entity.FaixaChuva;
import com.caio.observa.rio.recife.entity.TipoDia;
import com.caio.observa.rio.recife.entity.TipoEquipamento;
import com.caio.observa.rio.recife.repository.EquipamentoRepository;
import com.caio.observa.rio.recife.service.PerfilService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/equipamentos")
@RequiredArgsConstructor
public class EquipamentoController {

	private static final Duration UM_DIA = Duration.ofDays(1);

	/** Sem tipoDia, a resposta muda à meia-noite e não pode ficar um dia em cache. */
	private static final Duration DIA_ATUAL = Duration.ofMinutes(10);

	private final EquipamentoRepository equipamentos;

	private final PerfilService perfis;

	@GetMapping
	public ResponseEntity<ListaResposta<EquipamentoResposta>> listar(
			@RequestParam(required = false) Integer bairroId,
			@RequestParam(required = false) TipoEquipamento tipo) {
		var itens = equipamentos.buscar(bairroId, tipo).stream().map(EquipamentoResposta::de).toList();
		return comCache(UM_DIA, ListaResposta.de(itens));
	}

	@GetMapping("/{id}")
	public ResponseEntity<EquipamentoDetalheResposta> detalhar(@PathVariable Integer id) {
		return comCache(UM_DIA, EquipamentoDetalheResposta.de(exigir(id)));
	}

	@GetMapping("/{id}/perfil")
	public ResponseEntity<PerfilResposta> perfil(@PathVariable Integer id,
			@RequestParam(required = false) TipoDia tipoDia,
			@RequestParam(defaultValue = "todas") FaixaChuva chuva) {
		var equipamento = exigir(id);
		var dia = tipoDia == null ? perfis.tipoDeHoje() : tipoDia;
		return comCache(tipoDia == null ? DIA_ATUAL : UM_DIA, perfis.montar(equipamento, dia, chuva));
	}

	private Equipamento exigir(Integer id) {
		return equipamentos.findById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
					"Não existe equipamento com id " + id + "."));
	}

	private static <T> ResponseEntity<T> comCache(Duration tempo, T corpo) {
		return ResponseEntity.ok().cacheControl(CacheControl.maxAge(tempo).cachePublic()).body(corpo);
	}

}
