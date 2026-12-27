package com.skyblockexp.eztax.integration;

import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.TaxEngine;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/** Registers {@link EzEconomyPayListener} when a compatible EzEconomy is installed. */
public final class EzEconomyPayIntegration {

    private EzEconomyPayIntegration() {}

    /**
     * @return true if EzEconomy payments are now taxed through its events
     */
    public static boolean register(Plugin plugin, TaxConfig config, TaxEngine taxEngine) {
        try {
            // Fee support on the pay event was added in EzEconomy 3.3.0.
            Class.forName("com.skyblockexp.ezeconomy.api.events.PlayerPayPlayerEvent", false,
                    plugin.getClass().getClassLoader()).getMethod("setFee", java.math.BigDecimal.class);
        } catch (ClassNotFoundException | NoSuchMethodException e) {
            return false;
        }
        Bukkit.getPluginManager().registerEvents(new EzEconomyPayListener(config, taxEngine), plugin);
        Bukkit.getPluginManager().registerEvents(new EzEconomyPayRedirect(), plugin);
        plugin.getLogger().info("Transaction taxes: EzEconomy payment integration active.");
        return true;
    }
}
