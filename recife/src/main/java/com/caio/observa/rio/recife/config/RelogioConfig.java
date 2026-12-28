package com.caio.observa.rio.recife.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** O servidor roda em UTC. "Hoje" precisa ser o dia no Recife. */
@Configuration
public class RelogioConfig {

	@Bean
	Clock relogio() {
		return Clock.system(ZoneId.of("America/Recife"));
	}

}
