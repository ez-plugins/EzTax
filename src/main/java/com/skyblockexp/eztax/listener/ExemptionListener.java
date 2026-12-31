package com.skyblockexp.eztax.listener;

import com.skyblockexp.eztax.service.ExemptionService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Keeps track of who has {@code eztax.exempt}, so it still applies after they log off. */
public class ExemptionListener implements Listener {
    private final ExemptionService exemptions;

    public ExemptionListener(ExemptionService exemptions) {
        this.exemptions = exemptions;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        exemptions.rememberPermission(event.getPlayer());
    }

    // As early as possible: permission plugins may drop the player's permissions while handling the quit.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        exemptions.rememberPermission(event.getPlayer());
    }
}
