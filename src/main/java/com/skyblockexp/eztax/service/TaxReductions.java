package com.skyblockexp.eztax.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Temporary percentage discounts on a player's taxes, set by an EzBoost {@code tax_reduction} effect.
 *
 * <p>Static on purpose: EzBoost keeps the effect EzTax registered first, so it has to keep reaching the
 * same discounts after {@code /tax reload}. A discount lasts only while the player is online.</p>
 */
public final class TaxReductions {
    private static final Map<UUID, Integer> PERCENT = new ConcurrentHashMap<>();

    private TaxReductions() {
    }

    public static void set(UUID player, int percent) {
        if (percent <= 0) {
            PERCENT.remove(player);
        } else {
            PERCENT.put(player, Math.min(100, percent));
        }
    }

    public static void clear(UUID player) {
        PERCENT.remove(player);
    }

    /** {@code tax} with the player's discount taken off, rounded to cents. */
    static double apply(UUID player, double tax) {
        Integer percent = PERCENT.get(player);
        if (percent == null || tax <= 0) {
            return tax;
        }
        return BigDecimal.valueOf(tax * (100 - percent) / 100.0).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
