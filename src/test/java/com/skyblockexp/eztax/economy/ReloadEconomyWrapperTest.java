package com.skyblockexp.eztax.economy;

import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

/** Plugins look the economy up once, so the wrapper they hold must follow a reload. */
public class ReloadEconomyWrapperTest extends AbstractEzTaxTest {

    private Economy provider() {
        return server.getServicesManager().getRegistration(Economy.class).getProvider();
    }

    private void set(String path, Object value) {
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
    }

    private PlayerMock richPlayer(Economy economy) {
        PlayerMock payer = server.addPlayer("payer");
        economy.depositPlayer(payer, 1_000_000);
        return payer;
    }

    @Test
    public void cachedProviderUsesTheNewSettingsAndStats() {
        enableAllTaxes();
        Economy cached = provider();
        PlayerMock payer = richPlayer(cached);

        set("transaction-tax.percentage", 5.0);
        plugin.reloadEzTax();

        assertSame(cached, provider());
        cached.withdrawPlayer(payer, 1_000);
        assertEquals(998_950.0, cached.getBalance(payer), 0.001);
        provider().withdrawPlayer(payer, 1_000);
        cached.withdrawPlayer(payer, 1_000);
        double recorded = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "stats.yml"))
                .getDouble("eztax_stats.stats.sink_transaction");
        assertEquals(150.0, recorded, 0.001);
    }

    @Test
    public void cachedProviderStopsTaxingInCaptureModeAndResumes() {
        enableAllTaxes();
        Economy cached = provider();
        PlayerMock payer = richPlayer(cached);

        set("transaction-tax.capture-commands", true);
        plugin.reloadEzTax();
        assertNotSame(cached, provider());
        cached.withdrawPlayer(payer, 1_000);
        assertEquals(999_000.0, cached.getBalance(payer), 0.001);

        set("transaction-tax.capture-commands", false);
        plugin.reloadEzTax();
        assertSame(cached, provider());
        cached.withdrawPlayer(payer, 1_000);
        assertEquals(997_990.0, cached.getBalance(payer), 0.001);
    }

    @Test
    public void cachedProviderStopsTaxingWhenThePluginIsDisabled() {
        enableAllTaxes();
        Economy cached = provider();
        PlayerMock payer = richPlayer(cached);

        server.getPluginManager().disablePlugin(plugin);

        cached.withdrawPlayer(payer, 1_000);
        assertEquals(999_000.0, cached.getBalance(payer), 0.001);
    }
}
