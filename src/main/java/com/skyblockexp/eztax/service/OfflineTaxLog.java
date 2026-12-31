package com.skyblockexp.eztax.service;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * What was taken from players while they were offline, kept in {@code offline-taxes.yml}.
 *
 * <p>{@code pending} collects until the player joins, then becomes {@code last}, which
 * {@code /tax summary} shows. Taxes are collected on several threads, so every method is synchronized.</p>
 */
public final class OfflineTaxLog {
    private final File file;
    private final Logger logger;
    private final YamlConfiguration data;
    private boolean dirty;

    public OfflineTaxLog(File dataFolder, Logger logger) {
        this.file = new File(dataFolder, "offline-taxes.yml");
        this.logger = logger;
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void record(UUID player, TaxSink sink, double amount) {
        String path = "pending." + player + "." + sink.name();
        data.set(path, data.getDouble(path) + amount);
        dirty = true;
    }

    /** Totals collected since the player was last told, which now count as seen. Empty when there are none. */
    public synchronized Map<TaxSink, Double> take(UUID player) {
        ConfigurationSection pending = data.getConfigurationSection("pending." + player);
        Map<TaxSink, Double> totals = totals(pending);
        if (!totals.isEmpty()) {
            data.set("last." + player, null);
            totals.forEach((sink, amount) -> data.set("last." + player + "." + sink.name(), amount));
            data.set("pending." + player, null);
            dirty = true;
        }
        return totals;
    }

    /** The totals most recently handed out by {@link #take(UUID)}. */
    public synchronized Map<TaxSink, Double> last(UUID player) {
        return totals(data.getConfigurationSection("last." + player));
    }

    private static Map<TaxSink, Double> totals(ConfigurationSection section) {
        Map<TaxSink, Double> totals = new EnumMap<>(TaxSink.class);
        if (section != null) {
            for (TaxSink sink : TaxSink.values()) {
                double amount = section.getDouble(sink.name());
                if (amount > 0) {
                    totals.put(sink, amount);
                }
            }
        }
        return totals;
    }

    public synchronized void save() {
        if (!dirty) {
            return;
        }
        try {
            data.save(file);
            dirty = false;
        } catch (IOException e) {
            logger.warning("[EzTax] Could not save " + file.getName() + ": " + e.getMessage());
        }
    }
}
