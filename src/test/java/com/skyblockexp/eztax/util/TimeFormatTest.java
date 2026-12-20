package com.skyblockexp.eztax.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TimeFormatTest {
    @Test
    public void formatsUpToTwoLargestUnits() {
        assertEquals("45s", TimeFormat.compact(45));
        assertEquals("5m", TimeFormat.compact(300));
        assertEquals("1h 5m", TimeFormat.compact(3900));
        assertEquals("1h 1s", TimeFormat.compact(3601));
        assertEquals("2d 3h", TimeFormat.compact(2 * 86400 + 3 * 3600 + 59 * 60));
    }

    @Test
    public void zeroAndNegativeAreZeroSeconds() {
        assertEquals("0s", TimeFormat.compact(0));
        assertEquals("0s", TimeFormat.compact(-5));
    }
}
