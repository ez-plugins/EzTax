package com.skyblockexp.eztax.command.subcommand.eztax;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.MessageManager;
import com.skyblockexp.eztax.command.Subcommand;
import com.skyblockexp.eztax.config.Messages;
import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.SinkDestination;
import com.skyblockexp.eztax.service.TaxAccount;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/** {@code /tax account [set <name>|disable]}: the player account that collected tax is paid into. */
public class AccountSubcommand implements Subcommand {
    private final EzTaxPlugin plugin;
    private final TaxConfig config;
    private final TaxAccount account;
    private final MessageManager messageManager;

    public AccountSubcommand(EzTaxPlugin plugin, TaxConfig config, Messages messages) {
        this.plugin = plugin;
        this.config = config;
        this.account = new TaxAccount(config);
        this.messageManager = new MessageManager(plugin, messages);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("eztax.command.account")) {
            messageManager.send(sender, "no-permission");
            return true;
        }
        String action = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (args.length == 1) {
            showStatus(sender);
        } else if (action.equals("set") && args.length == 3) {
            set(sender, args[2]);
        } else if (action.equals("disable") && args.length == 2) {
            disable(sender);
        } else {
            messageManager.send(sender, "account-usage");
        }
        return true;
    }

    private void showStatus(CommandSender sender) {
        if (account.isActive()) {
            messageManager.send(sender, "account-status", Placeholder.unparsed("player", account.name()));
        } else {
            messageManager.send(sender, "account-off", Placeholder.unparsed("destination", destination()));
        }
    }

    @SuppressWarnings("deprecation")
    private void set(CommandSender sender, String name) {
        OfflinePlayer target = Bukkit.getPlayerExact(name);
        if (target == null) {
            target = Bukkit.getOfflinePlayer(name);
        }
        // Bukkit returns a player for any name, so a typo would send the money to an account nobody uses.
        if (!target.isOnline() && !target.hasPlayedBefore()) {
            messageManager.send(sender, "account-player-not-found", Placeholder.unparsed("player", name));
            return;
        }
        String canonical = target.getName() != null ? target.getName() : name;
        SinkDestination previous = SinkDestination.fromString(config.getSinkDestination());

        Map<String, String> values = new LinkedHashMap<>();
        values.put("tax-sink.destination", "player");
        values.put("tax-sink.target-player", canonical);
        values.put("tax-sink.target-uuid", target.getUniqueId().toString());
        values.put("tax-sink.target-uuid-name", canonical);
        if (!save(sender, values)) {
            return;
        }
        messageManager.send(sender, "account-set", Placeholder.unparsed("player", canonical));
        if (previous == SinkDestination.BANK || previous == SinkDestination.POOL || previous == SinkDestination.COMMAND) {
            messageManager.send(sender, "account-replaced",
                    Placeholder.unparsed("destination", previous.name().toLowerCase(Locale.ROOT)));
        }
    }

    private void disable(CommandSender sender) {
        if (SinkDestination.fromString(config.getSinkDestination()) != SinkDestination.PLAYER) {
            messageManager.send(sender, "account-off", Placeholder.unparsed("destination", destination()));
            return;
        }
        if (save(sender, Map.of("tax-sink.destination", "burn"))) {
            messageManager.send(sender, "account-disabled");
        }
    }

    private String destination() {
        return SinkDestination.fromString(config.getSinkDestination()).name().toLowerCase(Locale.ROOT);
    }

    /**
     * Write only these keys to {@code config.yml} and apply them, without a reload: other edits in the file
     * are neither lost nor applied.
     */
    private boolean save(CommandSender sender, Map<String, String> values) {
        plugin.saveDefaultConfig();
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.WARNING, "config.yml could not be read; the tax account was not changed.", e);
            messageManager.send(sender, "reload-failed");
            return false;
        }
        values.forEach(yaml::set);
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "config.yml could not be saved; the tax account was not changed.", e);
            messageManager.send(sender, "account-save-failed");
            return false;
        }
        values.forEach(plugin.getConfig()::set);
        config.reload();
        return true;
    }
}
