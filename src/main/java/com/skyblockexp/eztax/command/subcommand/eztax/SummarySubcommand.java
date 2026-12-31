package com.skyblockexp.eztax.command.subcommand.eztax;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.MessageManager;
import com.skyblockexp.eztax.command.Subcommand;
import com.skyblockexp.eztax.config.Messages;
import com.skyblockexp.eztax.service.OfflineSummary;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.service.TaxSink;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

/** {@code /tax summary}: the last "while you were away" totals again. */
public class SummarySubcommand implements Subcommand {
    private final TaxEngine taxEngine;
    private final MessageManager messageManager;

    public SummarySubcommand(EzTaxPlugin plugin, TaxEngine taxEngine, Messages messages) {
        this.taxEngine = taxEngine;
        this.messageManager = new MessageManager(plugin, messages);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("eztax.command.summary")) {
            messageManager.send(sender, "no-permission");
            return true;
        }
        if (!(sender instanceof Player)) {
            messageManager.send(sender, "offline-summary-players-only");
            return true;
        }
        Map<TaxSink, Double> totals = taxEngine == null || taxEngine.getOfflineTaxLog() == null
                ? Map.of()
                : taxEngine.getOfflineTaxLog().last(((Player) sender).getUniqueId());
        if (totals.isEmpty()) {
            messageManager.send(sender, "offline-summary-none");
        } else {
            OfflineSummary.send(messageManager, taxEngine, sender, totals);
        }
        return true;
    }
}
