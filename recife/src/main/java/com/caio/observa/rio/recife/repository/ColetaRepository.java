package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.Coleta;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ColetaRepository extends Repository<Coleta, Long> {

	/** A coleta mais recente de cada fonte. */
	@Query("""
			select c from Coleta c
			where c.iniciadaEm = (select max(u.iniciadaEm) from Coleta u where u.fonte = c.fonte)
			order by c.fonte
			""")
	List<Coleta> buscarUltimaDeCadaFonte();

}
