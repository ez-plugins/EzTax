package com.skyblockexp.eztax.listener;

import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.NotificationService;
import com.skyblockexp.eztax.service.SchedulerService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Warns players who log in shortly before a wealth tax run, since they missed the broadcast warnings. */
public class JoinReminderListener implements Listener {
    private final TaxConfig config;
    private final SchedulerService scheduler;
    private final NotificationService notifications;

    public JoinReminderListener(TaxConfig config, SchedulerService scheduler, NotificationService notifications) {
        this.config = config;
        this.scheduler = scheduler;
        this.notifications = notifications;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!config.isWealthTaxEnabled() || !config.isWarningsEnabled() || !config.isWarningsOnJoin()) {
            return;
        }
        long window = scheduler.getWarningWindowSeconds();
        long left = scheduler.getSecondsUntilWealthTax();
        if (window > 0 && left > 0 && left <= window) {
            notifications.sendJoinReminder(event.getPlayer(), left);
        }
    }
}
