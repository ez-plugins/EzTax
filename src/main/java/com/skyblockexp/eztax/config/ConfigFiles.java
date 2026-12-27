package com.skyblockexp.eztax.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

public final class ConfigFiles {
    private ConfigFiles() {
    }

    /**
     * Re-read {@code config.yml} from disk.
     *
     * @return {@code false}, keeping the current settings, when the file cannot be read or is not valid YAML
     */
    public static boolean reloadFromDisk(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "config.yml");
        if (file.exists()) {
            try {
                new YamlConfiguration().load(file);
            } catch (IOException | InvalidConfigurationException e) {
                plugin.getLogger().log(Level.WARNING, "config.yml could not be read; keeping the current settings.", e);
                return false;
            }
        }
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        return true;
    }
}
