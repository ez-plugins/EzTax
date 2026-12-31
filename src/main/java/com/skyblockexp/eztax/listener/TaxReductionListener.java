package com.skyblockexp.eztax.listener;

import com.skyblockexp.eztax.service.TaxReductions;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** EzBoost does not remove effects on quit; it applies them again when the player returns in time. */
public class TaxReductionListener implements Listener {
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        TaxReductions.clear(event.getPlayer().getUniqueId());
    }
}
