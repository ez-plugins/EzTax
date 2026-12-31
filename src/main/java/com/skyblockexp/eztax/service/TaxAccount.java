package com.skyblockexp.eztax.service;

import com.skyblockexp.eztax.config.TaxConfig;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

/**
 * The player account that collected tax is paid into: {@code tax-sink.destination: player}.
 *
 * <p>{@code /tax account set} also stores the player's UUID, so the account follows a name change. The UUID
 * only counts while {@code target-uuid-name} still matches {@code target-player}, so editing the name by hand
 * works as before.</p>
 */
public final class TaxAccount {
    private final TaxConfig config;

    public TaxAccount(TaxConfig config) {
        this.config = config;
    }

    public boolean isActive() {
        String name = config.getSinkTargetPlayer();
        return SinkDestination.fromString(config.getSinkDestination()) == SinkDestination.PLAYER
                && name != null && !name.isEmpty();
    }

    /** The account that receives the money. Only meaningful while {@link #isActive()}. */
    @SuppressWarnings("deprecation")
    public OfflinePlayer recipient() {
        UUID id = config.getSinkTargetUuid();
        return id != null ? Bukkit.getOfflinePlayer(id) : Bukkit.getOfflinePlayer(config.getSinkTargetPlayer());
    }

    /** The account's current name, else the configured one. */
    public String name() {
        UUID id = config.getSinkTargetUuid();
        String current = id != null ? Bukkit.getOfflinePlayer(id).getName() : null;
        return current != null ? current : config.getSinkTargetPlayer();
    }

    /** {@code true} when {@code player} is the active tax account. */
    public boolean is(OfflinePlayer player) {
        if (player == null || !isActive()) {
            return false;
        }
        UUID id = config.getSinkTargetUuid();
        return id != null ? id.equals(player.getUniqueId())
                : config.getSinkTargetPlayer().equalsIgnoreCase(player.getName());
    }

    /** {@link #is(OfflinePlayer)} for the Vault calls that only pass a name. */
    public boolean is(String playerName) {
        return isActive() && name().equalsIgnoreCase(playerName);
    }
}
