package br.ucsal.biblioteca.service;

import br.ucsal.biblioteca.config.LoanProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class LoanPolicyTest {

    private final LoanPolicy policy = new LoanPolicy(new LoanProperties(15, new BigDecimal("1.00")));

    @Test
    void prazoDeDevolucaoEhDeQuinzeDias() {
        assertThat(policy.dueDateFor(LocalDate.of(2026, 11, 1))).isEqualTo(LocalDate.of(2026, 11, 16));
    }

    @Test
    void semMultaQuandoDevolveAteOPrazo() {
        LocalDate due = LocalDate.of(2026, 11, 16);
        assertThat(policy.fineFor(due, due)).isEqualByComparingTo("0.00");
        assertThat(policy.fineFor(due, due.minusDays(3))).isEqualByComparingTo("0.00");
    }

    @Test
    void multaDeUmRealPorDiaDeAtraso() {
        LocalDate due = LocalDate.of(2026, 11, 16);
        assertThat(policy.fineFor(due, due.plusDays(4))).isEqualByComparingTo("4.00");
    }

    @Test
    void atrasoSoComecaNoDiaSeguinteAoPrazo() {
        LocalDate due = LocalDate.of(2026, 11, 16);
        assertThat(policy.isOverdue(due, due)).isFalse();
        assertThat(policy.isOverdue(due, due.plusDays(1))).isTrue();
    }
}
