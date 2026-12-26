package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.Bairro;
import java.util.List;
import org.springframework.data.repository.Repository;

public interface BairroRepository extends Repository<Bairro, Integer> {

	List<Bairro> findAllByOrderByNome();

}
