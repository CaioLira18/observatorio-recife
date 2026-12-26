package com.caio.observa.rio.recife.repository;

import com.caio.observa.rio.recife.entity.FaixaChuva;
import com.caio.observa.rio.recife.entity.PerfilTrafego;
import com.caio.observa.rio.recife.entity.TipoDia;
import java.util.List;
import org.springframework.data.repository.Repository;

public interface PerfilTrafegoRepository extends Repository<PerfilTrafego, PerfilTrafego.Chave> {

	List<PerfilTrafego> findByEquipamentoIdAndTipoDiaAndFaixaChuvaOrderByHoraLocal(Integer equipamentoId,
			TipoDia tipoDia, FaixaChuva faixaChuva);

}
