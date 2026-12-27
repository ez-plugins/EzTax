package com.skyblockexp.eztax.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Locale;

/**
 * Ready-made tax setups for {@code /tax preset}. A preset replaces the tax rules only; the tax sink,
 * storage, notifications and death fee worlds are the server's own and stay as they are.
 */
public enum TaxPreset {
    PAY_ONLY("pay-only", 1.0, true, false, 250000, 2.0, "DAILY", false, false),
    GENTLE("gentle", 1.0, true, true, 250000, 1.0, "WEEKLY", false, false),
    HARDCORE("hardcore", 3.0, false, true, 100000, 2.0, "DAILY", true, true);

    private final String id;
    private final double transactionPercent;
    private final boolean captureCommands;
    private final boolean wealth;
    private final double wealthThreshold;
    private final double wealthPercent;
    private final String wealthInterval;
    private final boolean inactivity;
    private final boolean death;

    TaxPreset(String id, double transactionPercent, boolean captureCommands, boolean wealth, double wealthThreshold,
              double wealthPercent, String wealthInterval, boolean inactivity, boolean death) {
        this.id = id;
        this.transactionPercent = transactionPercent;
        this.captureCommands = captureCommands;
        this.wealth = wealth;
        this.wealthThreshold = wealthThreshold;
        this.wealthPercent = wealthPercent;
        this.wealthInterval = wealthInterval;
        this.inactivity = inactivity;
        this.death = death;
    }

    public String id() {
        return id;
    }

    /** The preset with this id, or {@code null}. */
    public static TaxPreset byId(String id) {
        for (TaxPreset preset : values()) {
            if (preset.id.equals(id.toLowerCase(Locale.ROOT))) {
                return preset;
            }
        }
        return null;
    }

    public void applyTo(FileConfiguration config) {
        // Group rates and brackets would override the preset's rates.
        config.set("group-taxes.enabled", false);
        config.set("transaction-tax.enabled", true);
        config.set("transaction-tax.apply-on-withdraw", true);
        config.set("transaction-tax.apply-on-deposit", false);
        config.set("transaction-tax.percentage", transactionPercent);
        config.set("transaction-tax.minimum-fee", 0.0);
        config.set("transaction-tax.capture-commands", captureCommands);
        config.set("transaction-tax.brackets", null);
        config.set("wealth-tax.enabled", wealth);
        config.set("wealth-tax.threshold", wealthThreshold);
        config.set("wealth-tax.percentage", wealthPercent);
        config.set("wealth-tax.interval", wealthInterval);
        config.set("wealth-tax.brackets", null);
        config.set("inactivity-fee.enabled", inactivity);
        config.set("inactivity-fee.days-inactive", 30);
        config.set("inactivity-fee.flat-fee", 500.0);
        config.set("inactivity-fee.percentage", 0.0);
        config.set("death-fee.enabled", death);
        config.set("death-fee.percentage", death ? 1.0 : 0.5);
        config.set("death-fee.max-loss", 5000.0);
    }
}
