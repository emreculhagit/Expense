package com.harcama.config;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

/** Sunucu UTC'de calissa bile "bugun" Istanbul saatine gore hesaplanir. */
public final class AppTime {
    public static final ZoneId ZONE = ZoneId.of("Europe/Istanbul");

    private AppTime() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static YearMonth thisMonth() {
        return YearMonth.now(ZONE);
    }
}
