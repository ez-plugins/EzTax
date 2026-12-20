package com.skyblockexp.eztax.integration;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.service.ExemptionService;
import com.skyblockexp.eztax.service.SchedulerService;
import com.skyblockexp.eztax.service.StatsService;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.util.TimeFormat;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Locale;
import java.util.logging.Level;

/**
 * PlaceholderAPI expansion with the identifier {@code eztax}.
 *
 * <p>Only load this class when PlaceholderAPI is installed: its classes come from that plugin.
 * Amounts that depend on a player are calculated from their current balance, so the value is
 * what the next scheduled run would take right now.</p>
 *
 * <table>
 *   <caption>Placeholders</caption>
 *   <tr><td>{@code %eztax_wealth_due%}</td><td>Wealth tax at the next run (number)</td></tr>
 *   <tr><td>{@code %eztax_tax_due%}</td><td>All taxes at the next run (number)</td></tr>
 *   <tr><td>{@code %eztax_fines_due%}</td><td>All fines at the next run (number)</td></tr>
 *   <tr><td>{@code %eztax_*_due_formatted%}</td><td>The same, formatted by the economy plugin</td></tr>
 *   <tr><td>{@code %eztax_next_wealth%}</td><td>Time until the next wealth tax run, e.g. {@code 5h 2m}</td></tr>
 *   <tr><td>{@code %eztax_next_wealth_seconds%}</td><td>The same in seconds, {@code -1} when off</td></tr>
 *   <tr><td>{@code %eztax_next_inactivity%}, {@code %eztax_next_inactivity_seconds%}</td><td>Same for the inactivity fee</td></tr>
 *   <tr><td>{@code %eztax_exempt%}</td><td>{@code true} or {@code false}</td></tr>
 *   <tr><td>{@code %eztax_total_collected%}, {@code _daily_}, {@code _weekly_}, {@code _treasury}</td><td>Server totals (number, or {@code _formatted})</td></tr>
 * </table>
 */
public class EzTaxPlaceholders extends PlaceholderExpansion {
    private final EzTaxPlugin plugin;
    private final TaxEngine engine;
    private final SchedulerService scheduler;
    private final StatsService stats;
    private final ExemptionService exemptions;

    public EzTaxPlaceholders(EzTaxPlugin plugin, TaxEngine engine, SchedulerService scheduler,
                             StatsService stats, ExemptionService exemptions) {
        this.plugin = plugin;
        this.engine = engine;
        this.scheduler = scheduler;
        this.stats = stats;
        this.exemptions = exemptions;
    }

    @Override
    public String getIdentifier() {
        return "eztax";
    }

    @Override
    public String getAuthor() {
        var authors = plugin.getDescription().getAuthors();
        return authors.isEmpty() ? "EzPlugins" : String.join(", ", authors);
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        try {
            return resolve(player, params.toLowerCase(Locale.ROOT));
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to resolve placeholder %eztax_" + params + "%", e);
            return "";
        }
    }

    /** Package-private so tests can resolve placeholders without PlaceholderAPI running. */
    String resolve(OfflinePlayer player, String params) {
        boolean formatted = params.endsWith("_formatted");
        String name = formatted ? params.substring(0, params.length() - "_formatted".length()) : params;
        switch (name) {
            case "wealth_due":
                return player == null ? "" : amount(engine.getTaxBreakdown(player.getUniqueId()).getOrDefault("wealth", 0.0), formatted);
            case "tax_due":
                return player == null ? "" : amount(engine.getTaxDue(player.getUniqueId()), formatted);
            case "fines_due":
                return player == null ? "" : amount(engine.getFineDue(player.getUniqueId()), formatted);
            case "total_collected":
                return amount(stats.getTotalRemoved(), formatted);
            case "daily_collected":
                return amount(stats.getDailyRemoved(), formatted);
            case "weekly_collected":
                return amount(stats.getWeeklyRemoved(), formatted);
            case "treasury":
                return amount(stats.getTreasuryBalance(), formatted);
            default:
                break;
        }
        if (formatted) {
            return null;
        }
        switch (name) {
            case "next_wealth":
                return countdown(scheduler.getSecondsUntilWealthTax());
            case "next_wealth_seconds":
                return String.valueOf(scheduler.getSecondsUntilWealthTax());
            case "next_inactivity":
                return countdown(scheduler.getSecondsUntilInactivityFee());
            case "next_inactivity_seconds":
                return String.valueOf(scheduler.getSecondsUntilInactivityFee());
            case "exempt":
                return player == null ? "false" : String.valueOf(exemptions != null && exemptions.isExempt(player.getUniqueId()));
            default:
                return null;
        }
    }

    private String amount(double value, boolean formatted) {
        return formatted ? engine.format(value) : String.format(Locale.US, "%.2f", value);
    }

    private static String countdown(long seconds) {
        return seconds < 0 ? "-" : TimeFormat.compact(seconds);
    }
}
