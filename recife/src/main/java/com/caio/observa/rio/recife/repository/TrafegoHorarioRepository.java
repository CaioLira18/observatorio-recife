package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.TrafegoHorario;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface TrafegoHorarioRepository extends Repository<TrafegoHorario, TrafegoHorario.Chave> {

	/** Inclui {@code de} e exclui {@code ate}. */
	@Query("""
			select t from TrafegoHorario t
			where t.equipamentoId = :equipamentoId and t.hora >= :de and t.hora < :ate
			order by t.hora
			""")
	List<TrafegoHorario> buscarPeriodo(Integer equipamentoId, Instant de, Instant ate);

}
