package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.ClimaHorario;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ClimaHorarioRepository extends Repository<ClimaHorario, ClimaHorario.Chave> {

	Optional<ClimaHorario> findFirstByFonteOrderByHoraDesc(String fonte);

	/** Inclui {@code de} e exclui {@code ate}. */
	@Query("""
			select c from ClimaHorario c
			where c.fonte = :fonte and c.hora >= :de and c.hora < :ate
			order by c.hora
			""")
	List<ClimaHorario> buscarPeriodo(String fonte, Instant de, Instant ate);

}
