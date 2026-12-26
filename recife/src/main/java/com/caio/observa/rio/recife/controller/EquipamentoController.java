package com.caio.observa.rio.recife.controller;

import com.caio.observa.rio.recife.dto.EquipamentoResposta;
import com.caio.observa.rio.recife.dto.ListaResposta;
import com.caio.observa.rio.recife.entity.TipoEquipamento;
import com.caio.observa.rio.recife.repository.EquipamentoRepository;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/equipamentos")
@RequiredArgsConstructor
public class EquipamentoController {

	private final EquipamentoRepository equipamentos;

	@GetMapping
	public ResponseEntity<ListaResposta<EquipamentoResposta>> listar(
			@RequestParam(required = false) Integer bairroId,
			@RequestParam(required = false) TipoEquipamento tipo) {
		var itens = equipamentos.buscar(bairroId, tipo).stream().map(EquipamentoResposta::de).toList();
		return ResponseEntity.ok()
			.cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
			.body(ListaResposta.de(itens));
	}

}
