package com.skyblockexp.ezboost.boost;

import org.bukkit.entity.Player;

/** Test stand-in with the signatures of EzBoost's interface; EzBoost publishes no artifact to test against. */
public interface CustomBoostEffect {
    void apply(Player player, int amplifier);

    void remove(Player player);

    String getName();

    default int getCooldownSeconds() {
        return 0;
    }
}
