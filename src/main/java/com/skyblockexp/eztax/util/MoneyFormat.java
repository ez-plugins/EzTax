package com.skyblockexp.eztax.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Amounts as {@code 950}, {@code 1.25K}, {@code 3M} or {@code 7.5B}. */
public final class MoneyFormat {
    private static final String[] SUFFIXES = {"", "K", "M", "B", "T", "Q"};
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private MoneyFormat() {
    }

    public static String compact(double amount) {
        if (!Double.isFinite(amount)) {
            return String.valueOf(amount);
        }
        BigDecimal value = BigDecimal.valueOf(Math.abs(amount)).setScale(2, RoundingMode.HALF_UP);
        int index = 0;
        // Compare after rounding, so 999999 reads as 1M and not as 1000K.
        while (value.compareTo(THOUSAND) >= 0 && index < SUFFIXES.length - 1) {
            value = value.divide(THOUSAND, 2, RoundingMode.HALF_UP);
            index++;
        }
        String number = value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString();
        return (amount < 0 && value.signum() != 0 ? "-" : "") + number + SUFFIXES[index];
    }
}
