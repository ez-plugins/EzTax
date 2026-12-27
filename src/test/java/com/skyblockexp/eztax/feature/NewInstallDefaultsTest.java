package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/** What a server gets from an untouched config.yml. */
public class NewInstallDefaultsTest extends AbstractEzTaxTest {

    @Test
    public void onlyPayIsTaxed() {
        PlayerMock sender = server.addPlayer("alice");
        PlayerMock target = server.addPlayer("bob");
        Economy econ = plugin.getTaxEngine().getEconomy();
        econ.depositPlayer(sender, 100.0);

        econ.withdrawPlayer(sender, 10.0);
        assertEquals(90.0, econ.getBalance(sender), 0.001, "Other plugins' withdrawals are not taxed");

        server.getPluginManager().callEvent(new PlayerCommandPreprocessEvent(sender.getPlayer(), "/pay bob 10"));
        assertEquals(79.9, econ.getBalance(sender), 0.001, "1% on /pay, without a minimum fee");
        assertEquals(10.0, econ.getBalance(target), 0.001);
    }

    @Test
    public void otherTaxesAreOff() {
        assertFalse(plugin.getConfig().getBoolean("wealth-tax.enabled"));
        assertFalse(plugin.getConfig().getBoolean("inactivity-fee.enabled"));
        assertFalse(plugin.getConfig().getBoolean("death-fee.enabled"));
    }

    @Test
    public void nonFiniteAmountsAreRejected() {
        PlayerMock sender = server.addPlayer("carol");
        PlayerMock target = server.addPlayer("dave");
        Economy econ = plugin.getTaxEngine().getEconomy();
        econ.depositPlayer(sender, 100.0);

        for (String amount : new String[] {"NaN", "Infinity"}) {
            PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(sender.getPlayer(), "/pay dave " + amount);
            server.getPluginManager().callEvent(event);
            assertTrue(event.isCancelled(), amount);
        }
        assertEquals(100.0, econ.getBalance(sender), 0.001);
        assertEquals(0.0, econ.getBalance(target), 0.001);
    }

    @Test
    public void cancelledPayCommandIsLeftAlone() {
        PlayerMock sender = server.addPlayer("erin");
        PlayerMock target = server.addPlayer("frank");
        Economy econ = plugin.getTaxEngine().getEconomy();
        econ.depositPlayer(sender, 100.0);

        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(sender.getPlayer(), "/pay frank 10");
        event.setCancelled(true);
        server.getPluginManager().callEvent(event);

        assertEquals(100.0, econ.getBalance(sender), 0.001);
        assertEquals(0.0, econ.getBalance(target), 0.001);
    }
}
