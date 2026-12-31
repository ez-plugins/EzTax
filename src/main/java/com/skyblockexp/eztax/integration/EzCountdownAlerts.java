package com.skyblockexp.eztax.integration;

import com.skyblockexp.ezcountdown.api.EzCountdownApi;
import com.skyblockexp.ezcountdown.api.model.Notification;
import com.skyblockexp.ezcountdown.display.DisplayType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Shows a tax alert on a player's screen through EzCountdown. Only load this class when EzCountdown is
 * installed: its API classes come from that plugin.
 */
public final class EzCountdownAlerts {
    private EzCountdownAlerts() {
    }

    /**
     * Must run on the server thread.
     *
     * @param displays any of {@code bossbar}, {@code title} and {@code actionbar}
     * @param text     already coloured with legacy codes
     */
    public static void show(Player player, String text, Set<String> displays, int seconds) {
        RegisteredServiceProvider<EzCountdownApi> registration =
                Bukkit.getServicesManager().getRegistration(EzCountdownApi.class);
        EnumSet<DisplayType> types = EnumSet.noneOf(DisplayType.class);
        if (displays.contains("bossbar")) types.add(DisplayType.BOSS_BAR);
        if (displays.contains("title")) types.add(DisplayType.TITLE);
        if (displays.contains("actionbar")) types.add(DisplayType.ACTION_BAR);
        if (registration == null || types.isEmpty() || !player.isOnline()) {
            return;
        }
        Notification notification = Notification.builder()
                .duration(seconds)
                .displays(types)
                .message(text)
                .startMessage(null)
                .endMessage(null)
                .build();
        registration.getProvider().sendNotification(notification, List.of(player));
    }
}
