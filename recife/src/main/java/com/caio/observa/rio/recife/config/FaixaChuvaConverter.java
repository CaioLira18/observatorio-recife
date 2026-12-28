package com.caio.observa.rio.recife.config;

import com.caio.observa.rio.recife.entity.FaixaChuva;
import java.util.Arrays;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Aceita na URL o mesmo valor do banco e do JSON: {@code ?chuva=forte}. */
@Component
public class FaixaChuvaConverter implements Converter<String, FaixaChuva> {

	@Override
	public FaixaChuva convert(String valor) {
		return Arrays.stream(FaixaChuva.values())
			.filter(item -> item.getValor().equals(valor))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Faixa de chuva desconhecida: " + valor));
	}

}
