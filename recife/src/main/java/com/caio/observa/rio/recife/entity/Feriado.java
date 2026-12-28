package com.caio.observa.rio.recife.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** Feriado que vale no Recife. Conta como domingo nos perfis. */
@Entity
@Immutable
@Table(name = "feriado")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Feriado {

	@Id
	private LocalDate data;

	@Column(nullable = false)
	private String nome;

}
