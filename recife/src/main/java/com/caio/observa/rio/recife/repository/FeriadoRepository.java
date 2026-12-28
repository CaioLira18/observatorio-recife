package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.Feriado;
import java.time.LocalDate;
import org.springframework.data.repository.Repository;

public interface FeriadoRepository extends Repository<Feriado, LocalDate> {

	boolean existsByData(LocalDate data);

}
