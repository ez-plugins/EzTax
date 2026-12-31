package com.skyblockexp.eztax.service;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who is left out of every tax and fee: players added with {@code /tax exempt}, and players with the
 * {@value #PERMISSION} permission.
 *
 * <p>Offline players have no permissions in Bukkit, so whether a player holds the permission is remembered
 * from when they were last online.</p>
 */
public class ExemptionService {
    public static final String PERMISSION = "eztax.exempt";

    private final JavaPlugin plugin;
    private final File exemptionsFile;
    private FileConfiguration exemptionsConfig;
    private final Set<UUID> exemptPlayers;
    private final Set<UUID> permissionHolders;

    public ExemptionService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.exemptionsFile = new File(plugin.getDataFolder(), "exemptions.yml");
        // Read from several region threads on Folia
        this.exemptPlayers = ConcurrentHashMap.newKeySet();
        this.permissionHolders = ConcurrentHashMap.newKeySet();
        load();
    }

    public synchronized void load() {
        if (!exemptionsFile.exists()) {
            try {
                exemptionsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to create exemptions file: " + e.getMessage());
            }
        }
        exemptionsConfig = YamlConfiguration.loadConfiguration(exemptionsFile);
        read("exempt-players", exemptPlayers);
        read("permission-holders", permissionHolders);
    }

    private void read(String path, Set<UUID> target) {
        target.clear();
        for (String uuidString : exemptionsConfig.getStringList(path)) {
            try {
                target.add(UUID.fromString(uuidString));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid UUID in exemptions: " + uuidString);
            }
        }
    }

    public synchronized void save() {
        exemptionsConfig.set("exempt-players", exemptPlayers.stream()
            .map(UUID::toString)
            .toArray(String[]::new));
        exemptionsConfig.set("permission-holders", permissionHolders.stream()
            .map(UUID::toString)
            .toArray(String[]::new));
        try {
            exemptionsConfig.save(exemptionsFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save exemptions: " + e.getMessage());
        }
    }

    public boolean isExempt(UUID playerId) {
        if (exemptPlayers.contains(playerId)) {
            return true;
        }
        Player online = plugin.getServer().getPlayer(playerId);
        return online != null ? online.hasPermission(PERMISSION) : permissionHolders.contains(playerId);
    }

    public boolean isExempt(Player player) {
        return isExempt(player.getUniqueId());
    }

    /** {@code true} when the player was added with {@code /tax exempt}, whatever their permissions are. */
    public boolean isListed(UUID playerId) {
        return exemptPlayers.contains(playerId);
    }

    /** {@code false} when no offline player can be exempt. */
    public boolean hasStoredExemptions() {
        return !exemptPlayers.isEmpty() || !permissionHolders.isEmpty();
    }

    /** Remember whether this online player has the permission, for while they are offline. */
    public void rememberPermission(Player player) {
        UUID playerId = player.getUniqueId();
        boolean changed = player.hasPermission(PERMISSION)
                ? permissionHolders.add(playerId)
                : permissionHolders.remove(playerId);
        if (changed) {
            save();
        }
    }

    public void addExemption(UUID playerId) {
        exemptPlayers.add(playerId);
        save();
    }

    public void addExemption(Player player) {
        addExemption(player.getUniqueId());
    }

    public boolean removeExemption(UUID playerId) {
        boolean removed = exemptPlayers.remove(playerId);
        if (removed) {
            save();
        }
        return removed;
    }

    public boolean removeExemption(Player player) {
        return removeExemption(player.getUniqueId());
    }

    /** The players added with {@code /tax exempt}; permission holders are not listed. */
    public Set<UUID> getExemptPlayers() {
        return new HashSet<>(exemptPlayers);
    }

    public int getExemptCount() {
        return exemptPlayers.size();
    }
}
