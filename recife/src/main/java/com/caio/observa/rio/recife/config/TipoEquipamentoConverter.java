package com.caio.observa.rio.recife.config;

import com.caio.observa.rio.recife.entity.TipoEquipamento;
import java.util.Arrays;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Aceita na URL o mesmo valor do banco e do JSON: {@code ?tipo=lombada}. */
@Component
public class TipoEquipamentoConverter implements Converter<String, TipoEquipamento> {

	@Override
	public TipoEquipamento convert(String valor) {
		return Arrays.stream(TipoEquipamento.values())
			.filter(tipo -> tipo.getValor().equals(valor))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Tipo de equipamento desconhecido: " + valor));
	}

}
