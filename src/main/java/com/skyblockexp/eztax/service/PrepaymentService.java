package com.skyblockexp.eztax.service;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Credit a player has built up by paying a tax or fine ahead of its scheduled collection
 * ({@code /eztax pay}, {@code /eztax payfine}, the pay GUI).
 *
 * <p>The next scheduled run takes the credit off what it would have charged, so paying early
 * does not mean paying twice. Credits are kept in {@code prepaid.yml}.</p>
 */
public class PrepaymentService {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<UUID, Map<TaxSink, Double>> credits = new ConcurrentHashMap<>();

    public PrepaymentService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "prepaid.yml");
        load();
    }

    public synchronized double getCredit(UUID player, TaxSink sink) {
        Map<TaxSink, Double> byType = credits.get(player);
        return byType == null ? 0.0D : byType.getOrDefault(sink, 0.0D);
    }

    public synchronized void addCredit(UUID player, TaxSink sink, double amount) {
        if (amount <= 0) {
            return;
        }
        credits.computeIfAbsent(player, id -> new EnumMap<>(TaxSink.class)).merge(sink, amount, Double::sum);
        save();
    }

    /**
     * Use up to {@code amount} of the player's credit for {@code sink}.
     *
     * @return how much credit was used, between 0 and {@code amount}
     */
    public synchronized double consume(UUID player, TaxSink sink, double amount) {
        double available = getCredit(player, sink);
        double used = Math.min(available, amount);
        if (used <= 0) {
            return 0.0D;
        }
        double remaining = Math.round((available - used) * 100.0D) / 100.0D;
        Map<TaxSink, Double> byType = credits.get(player);
        if (remaining <= 0) {
            byType.remove(sink);
            if (byType.isEmpty()) {
                credits.remove(player);
            }
        } else {
            byType.put(sink, remaining);
        }
        save();
        return used;
    }

    private synchronized void load() {
        credits.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            for (TaxSink sink : TaxSink.values()) {
                double value = yaml.getDouble(key + "." + sink.name().toLowerCase(), 0.0D);
                if (value > 0) {
                    credits.computeIfAbsent(id, x -> new EnumMap<>(TaxSink.class)).put(sink, value);
                }
            }
        }
    }

    private synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Map<TaxSink, Double>> entry : credits.entrySet()) {
            for (Map.Entry<TaxSink, Double> credit : entry.getValue().entrySet()) {
                yaml.set(entry.getKey() + "." + credit.getKey().name().toLowerCase(), credit.getValue());
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save prepaid.yml", e);
        }
    }
}
