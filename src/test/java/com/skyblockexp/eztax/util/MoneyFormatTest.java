package com.skyblockexp.eztax.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyFormatTest {
    @Test
    void shortensByThousands() {
        assertEquals("0", MoneyFormat.compact(0));
        assertEquals("950.5", MoneyFormat.compact(950.5));
        assertEquals("1K", MoneyFormat.compact(1000));
        assertEquals("1.25K", MoneyFormat.compact(1250));
        assertEquals("3M", MoneyFormat.compact(3_000_000));
        assertEquals("7.5B", MoneyFormat.compact(7_500_000_000d));
        assertEquals("-1.5K", MoneyFormat.compact(-1500));
    }

    @Test
    void roundingUpMovesToTheNextSuffix() {
        assertEquals("1M", MoneyFormat.compact(999_999));
        assertEquals("1K", MoneyFormat.compact(999.999));
    }
}
