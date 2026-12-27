package com.skyblockexp.eztax.integration;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.function.Function;

/**
 * Sends {@code /pay} to EzEconomy when another plugin owns the plain command, so every payment goes
 * through EzEconomy's pay events and is taxed there.
 */
public class EzEconomyPayRedirect implements Listener {
    private static final String PAY = "/pay";
    private static final String EZECONOMY_PAY = "/ezeconomy:pay";

    /** Command label to the name of the plugin that owns it, or {@code null}. */
    private final Function<String, String> commandOwner;

    public EzEconomyPayRedirect() {
        this(label -> {
            PluginCommand command = Bukkit.getPluginCommand(label);
            return command == null ? null : command.getPlugin().getName();
        });
    }

    public EzEconomyPayRedirect(Function<String, String> commandOwner) {
        this.commandOwner = commandOwner;
    }

    // Before EzTax's own command capture, which then sees a command it leaves alone.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage();
        if (!message.regionMatches(true, 0, PAY, 0, PAY.length())
                || (message.length() > PAY.length() && message.charAt(PAY.length()) != ' ')) {
            return;
        }
        if ("EzEconomy".equals(commandOwner.apply("pay")) || !"EzEconomy".equals(commandOwner.apply("ezeconomy:pay"))) {
            return;
        }
        event.setMessage(EZECONOMY_PAY + message.substring(PAY.length()));
    }
}
