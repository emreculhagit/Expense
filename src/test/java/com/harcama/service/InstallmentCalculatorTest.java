package com.harcama.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class InstallmentCalculatorTest {

    @Test
    void evenSplit() {
        List<BigDecimal> parts = InstallmentCalculator.split(new BigDecimal("6000.00"), 6);
        assertThat(parts).hasSize(6).allMatch(p -> p.compareTo(new BigDecimal("1000.00")) == 0);
    }

    @Test
    void remainderGoesToLastInstallment() {
        List<BigDecimal> parts = InstallmentCalculator.split(new BigDecimal("100.00"), 3);
        assertThat(parts.get(0)).isEqualByComparingTo("33.33");
        assertThat(parts.get(1)).isEqualByComparingTo("33.33");
        assertThat(parts.get(2)).isEqualByComparingTo("33.34");
        assertThat(parts.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("100.00");
    }

    @Test
    void singlePaymentKeepsTotal() {
        assertThat(InstallmentCalculator.split(new BigDecimal("249.90"), 1)).containsExactly(new BigDecimal("249.90"));
    }
}
