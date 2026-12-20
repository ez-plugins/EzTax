package com.skyblockexp.eztax.bootstrap.component;

import com.skyblockexp.eztax.bootstrap.Component;
import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.listener.JoinReminderListener;
import com.skyblockexp.eztax.service.NotificationService;
import com.skyblockexp.eztax.service.SchedulerService;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.config.TaxConfig;

public class SchedulerComponent implements Component {
    private final EzTaxPlugin plugin;
    private final TaxConfig taxConfig;
    private final TaxEngine taxEngine;
    private SchedulerService schedulerService;
    private NotificationService notificationService;

    public SchedulerComponent(EzTaxPlugin plugin, TaxConfig taxConfig, TaxEngine taxEngine) {
        this.plugin = plugin;
        this.taxConfig = taxConfig;
        this.taxEngine = taxEngine;
    }

    @Override
    public void start() {
        this.notificationService = new NotificationService(plugin, taxConfig, taxEngine);
        this.taxEngine.setCollectionListener(notificationService);
        this.schedulerService = new SchedulerService(plugin, taxConfig, taxEngine);
        this.schedulerService.setNotificationService(notificationService);
        this.schedulerService.start();
        plugin.getServer().getPluginManager().registerEvents(
                new JoinReminderListener(taxConfig, schedulerService, notificationService), plugin);
    }

    @Override
    public void stop() {
        if (schedulerService != null) schedulerService.stop();
        taxEngine.setCollectionListener(null);
    }

    @Override
    public void reload() {
        // nothing
    }

    public SchedulerService getSchedulerService() { return schedulerService; }
    public NotificationService getNotificationService() { return notificationService; }
}
