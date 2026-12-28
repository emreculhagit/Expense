package com.harcama.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Türkçe sayı biçimi: 1.234,50 */
final class Fmt {

    private Fmt() {
    }

    static String num(BigDecimal v, int scale) {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.forLanguageTag("tr-TR"));
        StringBuilder pattern = new StringBuilder("#,##0");
        if (scale > 0) {
            pattern.append('.').append("0".repeat(scale));
        }
        DecimalFormat f = new DecimalFormat(pattern.toString(), sym);
        f.setRoundingMode(RoundingMode.HALF_UP);
        return f.format(v);
    }

    static String money(BigDecimal v) {
        return "₺ " + num(v, 2);
    }

    static String signedMoney(BigDecimal v) {
        String sign = v.signum() < 0 ? "-" : (v.signum() > 0 ? "+" : "");
        return sign + "₺ " + num(v.abs(), 2);
    }

    static String signedPercent(BigDecimal v) {
        String sign = v.signum() < 0 ? "-" : (v.signum() > 0 ? "+" : "");
        return sign + "%" + num(v.abs(), 2);
    }
}
