package com.harcama.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class InstallmentCalculator {

    private InstallmentCalculator() {
    }

    /**
     * Toplam tutari n parcaya boler. Kurus farki son taksite eklenir,
     * boylece parcalarin toplami her zaman toplam tutara esit olur.
     */
    public static List<BigDecimal> split(BigDecimal total, int n) {
        if (n < 1) {
            throw new IllegalArgumentException("Taksit sayısı en az 1 olmalı");
        }
        BigDecimal base = total.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);
        List<BigDecimal> parts = new ArrayList<>(n);
        for (int i = 0; i < n - 1; i++) {
            parts.add(base);
        }
        BigDecimal last = total.subtract(base.multiply(BigDecimal.valueOf(n - 1L)));
        parts.add(last);
        return parts;
    }
}
