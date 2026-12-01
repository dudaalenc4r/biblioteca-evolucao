package br.ucsal.biblioteca.service;

import br.ucsal.biblioteca.config.LoanProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Regras de prazo e multa herdadas do sistema legado: prazo de 15 dias e multa de 1,00 por dia de atraso
 * (valores configuráveis em {@code app.loan}).
 */
@Component
public class LoanPolicy {

    private final LoanProperties properties;

    public LoanPolicy(LoanProperties properties) {
        this.properties = properties;
    }

    public LocalDate dueDateFor(LocalDate borrowedDate) {
        return borrowedDate.plusDays(properties.days());
    }

    /** Multa devida se o livro for devolvido em {@code returnDate}. Zero quando não há atraso. */
    public BigDecimal fineFor(LocalDate dueDate, LocalDate returnDate) {
        long daysLate = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (daysLate <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        }
        return properties.finePerDay().multiply(BigDecimal.valueOf(daysLate)).setScale(2, RoundingMode.HALF_UP);
    }

    public boolean isOverdue(LocalDate dueDate, LocalDate today) {
        return today.isAfter(dueDate);
    }
}
