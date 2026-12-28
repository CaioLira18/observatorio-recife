package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.Equipamento;
import com.caio.observa.rio.recife.entity.TipoEquipamento;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Estende {@link Repository}, e não JpaRepository, para não expor escrita. */
public interface EquipamentoRepository extends Repository<Equipamento, Integer> {

	@EntityGraph(attributePaths = "bairro")
	Optional<Equipamento> findById(Integer id);

	/** Filtros nulos são ignorados. O bairro vem junto para evitar uma consulta por ponto. */
	@Query("""
			select e from Equipamento e
			left join fetch e.bairro b
			where (:bairroId is null or b.id = :bairroId)
			  and (:tipo is null or e.tipo = :tipo)
			order by e.codigo
			""")
	List<Equipamento> buscar(Integer bairroId, TipoEquipamento tipo);

}
