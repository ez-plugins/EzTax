package com.skyblockexp.eztax.command.subcommand.eztax;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.MessageManager;
import com.skyblockexp.eztax.command.Subcommand;
import com.skyblockexp.eztax.config.Messages;
import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.service.TaxSink;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** {@code /tax preview}: what the next wealth tax and inactivity fee runs would collect, without charging. */
public class PreviewSubcommand implements Subcommand {
    private static final int TOP_PAYERS = 5;

    private final EzTaxPlugin plugin;
    private final TaxConfig config;
    private final TaxEngine taxEngine;
    private final MessageManager messageManager;

    public PreviewSubcommand(EzTaxPlugin plugin, TaxConfig config, TaxEngine taxEngine, Messages messages) {
        this.plugin = plugin;
        this.config = config;
        this.taxEngine = taxEngine;
        this.messageManager = new MessageManager(plugin, messages);
    }

    /** Running totals for one tax. Only touched by tasks on the primary (or Folia global) thread. */
    private static final class Total {
        private final List<Map.Entry<String, Double>> payers = new ArrayList<>();
        private double sum;
        private int tooPoor;
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("eztax.command.preview")) {
            messageManager.send(sender, "no-permission");
            return true;
        }
        if (taxEngine.getEconomy() == null) {
            messageManager.send(sender, "preview-unavailable");
            return true;
        }
        Total wealth = new Total();
        Total inactivity = new Total();
        // One task per player, like the scheduled runs.
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
            if (player == null || !player.hasPlayedBefore()) {
                continue;
            }
            UUID uuid = player.getUniqueId();
            plugin.getPluginScheduler().runSync(() -> {
                OfflinePlayer current = Bukkit.getOfflinePlayer(uuid);
                add(wealth, current, TaxSink.WEALTH);
                add(inactivity, current, TaxSink.INACTIVITY);
            });
        }
        // Queued after every player above, so the totals are complete.
        plugin.getPluginScheduler().runSync(() -> {
            messageManager.send(sender, "preview-header");
            report(sender, "preview-wealth", wealth, config.isWealthTaxEnabled());
            report(sender, "preview-inactivity", inactivity, config.isInactivityFeeEnabled());
        });
        return true;
    }

    private void add(Total total, OfflinePlayer player, TaxSink sink) {
        double amount = taxEngine.previewCharge(player, sink);
        if (amount <= 0) {
            return;
        }
        // A run skips players who cannot afford the full amount.
        if (amount > taxEngine.getEconomy().getBalance(player)) {
            total.tooPoor++;
            return;
        }
        total.sum += amount;
        String name = player.getName() != null ? player.getName() : player.getUniqueId().toString();
        total.payers.add(Map.entry(name, amount));
    }

    private void report(CommandSender sender, String key, Total total, boolean enabled) {
        messageManager.send(sender, key,
                Placeholder.unparsed("amount", taxEngine.format(total.sum)),
                Placeholder.unparsed("count", String.valueOf(total.payers.size())));
        if (!enabled) {
            messageManager.send(sender, "preview-disabled");
        }
        total.payers.sort(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()));
        for (Map.Entry<String, Double> payer : total.payers.subList(0, Math.min(TOP_PAYERS, total.payers.size()))) {
            messageManager.send(sender, "preview-payer",
                    Placeholder.unparsed("player", payer.getKey()),
                    Placeholder.unparsed("amount", taxEngine.format(payer.getValue())));
        }
        if (total.tooPoor > 0) {
            messageManager.send(sender, "preview-skipped", Placeholder.unparsed("count", String.valueOf(total.tooPoor)));
        }
    }
}
