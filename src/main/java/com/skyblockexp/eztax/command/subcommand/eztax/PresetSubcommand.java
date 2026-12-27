package com.skyblockexp.eztax.command.subcommand.eztax;

import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.MessageManager;
import com.skyblockexp.eztax.command.Subcommand;
import com.skyblockexp.eztax.config.ConfigFiles;
import com.skyblockexp.eztax.config.Messages;
import com.skyblockexp.eztax.config.TaxPreset;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;

/** {@code /tax preset [name] [confirm]}: switch the tax rules to a ready-made setup, keeping a backup. */
public class PresetSubcommand implements Subcommand {
    private final EzTaxPlugin plugin;
    private final MessageManager messageManager;

    public PresetSubcommand(EzTaxPlugin plugin, Messages messages) {
        this.plugin = plugin;
        this.messageManager = new MessageManager(plugin, messages);
    }

    @Override
    public boolean execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("eztax.command.preset")) {
            messageManager.send(sender, "no-permission");
            return true;
        }
        TaxPreset preset = args.length > 1 ? TaxPreset.byId(args[1]) : null;
        if (preset == null) {
            messageManager.send(sender, "preset-list");
            for (TaxPreset option : TaxPreset.values()) {
                messageManager.send(sender, "preset-" + option.id());
            }
            return true;
        }
        if (args.length < 3 || !args[2].equalsIgnoreCase("confirm")) {
            messageManager.send(sender, "preset-" + preset.id());
            messageManager.send(sender, "preset-confirm", Placeholder.unparsed("preset", preset.id()));
            return true;
        }
        // Start from the file, so edits that were not reloaded yet are not overwritten.
        if (!ConfigFiles.reloadFromDisk(plugin)) {
            messageManager.send(sender, "reload-failed");
            return true;
        }
        String backup = "config-backup-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")) + ".yml";
        try {
            Files.copy(new File(plugin.getDataFolder(), "config.yml").toPath(), new File(plugin.getDataFolder(), backup).toPath());
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not back up config.yml; preset not applied.", e);
            messageManager.send(sender, "preset-failed");
            return true;
        }
        preset.applyTo(plugin.getConfig());
        plugin.saveConfig();
        plugin.reloadEzTax();
        messageManager.send(sender, "preset-applied",
                Placeholder.unparsed("preset", preset.id()),
                Placeholder.unparsed("file", backup));
        return true;
    }
}
