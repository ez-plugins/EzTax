package com.skyblockexp.eztax.service;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.MessageManager;
import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.util.TimeFormat;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import com.skyblockexp.eztax.scheduler.PluginScheduler;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Map;

/**
 * Tells players and the server about taxes: a message to the player who was charged, a warning
 * before the next wealth tax run, and a summary broadcast once a run has finished.
 *
 * <p>Call these on the main thread (the global region thread on Folia).</p>
 */
public class NotificationService implements TaxCollectionListener {

    private static final class RunTotals {
        int players;
        double amount;
    }

    private final EzTaxPlugin plugin;
    private final TaxConfig config;
    private final TaxEngine engine;
    private final Map<TaxSink, RunTotals> runs = new EnumMap<>(TaxSink.class);

    public NotificationService(EzTaxPlugin plugin, TaxConfig config, TaxEngine engine) {
        this.plugin = plugin;
        this.config = config;
        this.engine = engine;
    }

    private MessageManager messages() {
        return new MessageManager(plugin, plugin.getMessages());
    }

    @Override
    public void onCollected(OfflinePlayer player, TaxSink sink, double amount) {
        synchronized (runs) {
            RunTotals totals = runs.get(sink);
            if (totals != null) {
                totals.players++;
                totals.amount += amount;
            }
        }
        Player online = player.getPlayer();
        if (online == null || !online.isOnline()) {
            return;
        }
        String key;
        switch (sink) {
            case WEALTH:
                key = "wealth-tax";
                break;
            case INACTIVITY:
                key = "inactivity-fee";
                break;
            case DEATH:
                key = "death-fee";
                break;
            default:
                return;
        }
        TagResolver tax = Placeholder.parsed("tax", engine.format(amount));
        if (config.isNotifyPlayers()) {
            messages().send(online, key, tax);
        }
        alert(online, key, tax);
    }

    /** The same message on screen, for {@code notifications.alerts.displays}. */
    private void alert(Player player, String key, TagResolver... placeholders) {
        java.util.Set<String> displays = config.getAlertDisplays();
        if (displays.isEmpty() || Bukkit.getPluginManager().getPlugin("EzCountdown") == null) {
            return;
        }
        // '&' codes: EzCountdown reads the text as MiniMessage, which rejects the section sign.
        String text = LegacyComponentSerializer.legacyAmpersand()
                .serialize(new com.skyblockexp.eztax.config.Messages(plugin).message(key, placeholders));
        // Collections also run off the server thread, which EzCountdown does not allow.
        new PluginScheduler(plugin).runGlobal(() -> {
            try {
                com.skyblockexp.eztax.integration.EzCountdownAlerts.show(player, text, displays, config.getAlertSeconds());
            } catch (Exception | LinkageError e) {
                plugin.getLogger().warning("[EzTax] EzCountdown could not show a tax alert: " + e);
            }
        });
    }

    /** Start counting what a scheduled or manual run collects, for {@link #finishRun}. */
    public void beginRun(TaxSink sink) {
        synchronized (runs) {
            runs.put(sink, new RunTotals());
        }
    }

    /** Broadcast what the run collected, when that is enabled and anything was collected. */
    public void finishRun(TaxSink sink) {
        RunTotals totals;
        synchronized (runs) {
            totals = runs.remove(sink);
        }
        if (totals == null || totals.players == 0 || totals.amount <= 0) {
            return;
        }
        boolean enabled = sink == TaxSink.WEALTH ? config.isBroadcastWealthTax()
                : sink == TaxSink.INACTIVITY && config.isBroadcastInactivityFee();
        if (!enabled || totals.amount < config.getBroadcastMinimumTotal()) {
            return;
        }
        String key = sink == TaxSink.WEALTH ? "broadcast-wealth-tax" : "broadcast-inactivity-fee";
        messages().broadcast(key,
                Placeholder.parsed("amount", engine.format(totals.amount)),
                Placeholder.parsed("count", String.valueOf(totals.players)));
    }

    /**
     * Warn that the wealth tax is about to be collected. Only players who would actually be
     * charged get a message, with the amount they should expect.
     */
    public void sendWarning(long secondsLeft) {
        MessageManager messages = messages();
        String time = TimeFormat.compact(secondsLeft);
        for (Player player : Bukkit.getOnlinePlayers()) {
            sendPersonalWarning(messages, player, time);
        }
        if (config.isWarningsBroadcast()) {
            messages.broadcast("wealth-tax-warning-broadcast", Placeholder.parsed("time", time));
        }
    }

    /** Remind a player who just joined that the wealth tax is coming, if it will charge them. */
    public void sendJoinReminder(Player player, long secondsLeft) {
        sendPersonalWarning(messages(), player, TimeFormat.compact(secondsLeft));
    }

    private void sendPersonalWarning(MessageManager messages, Player player, String time) {
        double amount = engine.previewWealthTax(player);
        if (amount <= 0) {
            return;
        }
        TagResolver[] details = {
                Placeholder.parsed("amount", engine.format(amount)),
                Placeholder.parsed("time", time)};
        messages.send(player, "wealth-tax-warning", details);
        alert(player, "wealth-tax-warning", details);
    }
}
