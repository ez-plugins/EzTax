package com.skyblockexp.eztax.bootstrap.component;

import com.skyblockexp.eztax.bootstrap.Component;
import com.skyblockexp.eztax.EzTaxPlugin;
import com.skyblockexp.eztax.listener.ExemptionListener;
import com.skyblockexp.eztax.service.ExemptionService;
import org.bukkit.event.HandlerList;

public class ExemptionComponent implements Component {
    private final EzTaxPlugin plugin;
    private ExemptionService exemptionService;
    private ExemptionListener listener;

    public ExemptionComponent(EzTaxPlugin plugin) { this.plugin = plugin; }

    @Override
    public void start() {
        this.exemptionService = new ExemptionService(plugin);
        // Registered here rather than with the tax listeners so it also runs in standby mode.
        this.listener = new ExemptionListener(exemptionService);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        rememberOnlinePlayers();
    }

    @Override
    public void stop() {
        // Players are not kicked before plugins are disabled, so no quit event covers a shutdown.
        rememberOnlinePlayers();
        if (listener != null) {
            HandlerList.unregisterAll(listener);
            listener = null;
        }
    }

    @Override
    public void reload() {
        // nothing
    }

    private void rememberOnlinePlayers() {
        if (exemptionService != null) {
            plugin.getServer().getOnlinePlayers().forEach(exemptionService::rememberPermission);
        }
    }

    public ExemptionService getExemptionService() { return exemptionService; }
}
