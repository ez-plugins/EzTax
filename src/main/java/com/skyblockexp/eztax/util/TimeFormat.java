package com.skyblockexp.eztax.util;

/** Formats durations for chat messages and placeholders. */
public final class TimeFormat {
    private TimeFormat() {
    }

    /**
     * Compact duration using at most the two largest non-zero units, for example
     * {@code 2d 3h}, {@code 1h 5m}, {@code 45s}. Zero or negative input gives {@code 0s}.
     */
    public static String compact(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0s";
        }
        long[] values = {totalSeconds / 86400, (totalSeconds % 86400) / 3600, (totalSeconds % 3600) / 60, totalSeconds % 60};
        String[] units = {"d", "h", "m", "s"};
        StringBuilder out = new StringBuilder();
        int parts = 0;
        for (int i = 0; i < values.length && parts < 2; i++) {
            if (values[i] > 0) {
                if (out.length() > 0) {
                    out.append(' ');
                }
                out.append(values[i]).append(units[i]);
                parts++;
            }
        }
        return out.toString();
    }
}
