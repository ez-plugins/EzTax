package com.skyblockexp.eztax.service;

import com.skyblockexp.eztax.MessageManager;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

import java.util.Locale;
import java.util.Map;

/** Writes an {@link OfflineTaxLog} total as chat messages. */
public final class OfflineSummary {
    private OfflineSummary() {
    }

    public static void send(MessageManager messages, TaxEngine engine, CommandSender to, Map<TaxSink, Double> totals) {
        messages.send(to, "offline-summary-header");
        double total = 0.0;
        for (Map.Entry<TaxSink, Double> entry : totals.entrySet()) {
            messages.send(to, "offline-summary-" + entry.getKey().name().toLowerCase(Locale.ROOT),
                    Placeholder.unparsed("amount", engine.format(entry.getValue())));
            total += entry.getValue();
        }
        messages.send(to, "offline-summary-total", Placeholder.unparsed("amount", engine.format(total)));
    }
}
