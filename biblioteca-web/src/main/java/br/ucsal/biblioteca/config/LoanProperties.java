package br.ucsal.biblioteca.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/** Regras de empréstimo configuráveis (padrões iguais aos do legado: 15 dias, multa de 1 por dia). */
@Validated
@ConfigurationProperties(prefix = "app.loan")
public record LoanProperties(@Min(1) int days, @DecimalMin("0.00") BigDecimal finePerDay) {
}
