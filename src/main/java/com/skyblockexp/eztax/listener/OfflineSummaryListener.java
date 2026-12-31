package com.skyblockexp.eztax.listener;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.MessageManager;
import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.OfflineSummary;
import com.skyblockexp.eztax.service.OfflineTaxLog;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.service.TaxSink;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Map;

/** Tells a joining player what was taken while they were away. */
public class OfflineSummaryListener implements Listener {
    private final EzTaxPlugin plugin;
    private final TaxConfig config;
    private final TaxEngine engine;
    private final OfflineTaxLog log;

    public OfflineSummaryListener(EzTaxPlugin plugin, TaxConfig config, TaxEngine engine, OfflineTaxLog log) {
        this.plugin = plugin;
        this.config = config;
        this.engine = engine;
        this.log = log;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Taken even when the message is off, so turning it on later does not replay old collections.
        Map<TaxSink, Double> totals = log.take(event.getPlayer().getUniqueId());
        if (totals.isEmpty() || !config.isOfflineSummaryEnabled()) {
            return;
        }
        MessageManager messages = new MessageManager(plugin, plugin.getMessages());
        OfflineSummary.send(messages, engine, event.getPlayer(), totals);
        messages.send(event.getPlayer(), "offline-summary-hint");
    }
}
