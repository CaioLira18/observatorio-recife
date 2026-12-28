package com.caio.observa.rio.recife.config;

import com.caio.observa.rio.recife.entity.TipoDia;
import java.util.Arrays;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Aceita na URL o mesmo valor do banco e do JSON: {@code ?tipoDia=seg}. */
@Component
public class TipoDiaConverter implements Converter<String, TipoDia> {

	@Override
	public TipoDia convert(String valor) {
		return Arrays.stream(TipoDia.values())
			.filter(item -> item.getValor().equals(valor))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Tipo de dia desconhecido: " + valor));
	}

}
