package com.skyblockexp.eztax.command;

import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

public class PreviewSubcommandTest extends AbstractEzTaxTest {

    private static String drain(PlayerMock player) {
        StringBuilder out = new StringBuilder();
        String line;
        while ((line = player.nextMessage()) != null) {
            out.append(ChatColor.stripColor(line)).append('\n');
        }
        return out.toString();
    }

    private PlayerMock offlinePlayer(String name, double balance) {
        PlayerMock player = server.addPlayer(name);
        plugin.getTaxEngine().getEconomy().depositPlayer(player, balance);
        player.disconnect();
        return player;
    }

    @Test
    public void showsTotalsForDisabledTaxesWithoutCharging() {
        plugin.getConfig().set("wealth-tax.threshold", 100.0);
        plugin.getConfig().set("wealth-tax.percentage", 10.0);
        plugin.getConfig().set("inactivity-fee.days-inactive", 0);
        plugin.getConfig().set("inactivity-fee.flat-fee", 500.0);
        plugin.saveConfig();
        plugin.reloadEzTax();
        PlayerMock rich = offlinePlayer("rich", 1100.0);
        PlayerMock poor = offlinePlayer("poor", 50.0);
        PlayerMock admin = server.addPlayer("admin");
        admin.setOp(true);
        drain(admin);

        admin.performCommand("tax preview");
        server.getScheduler().performTicks(2);

        Economy econ = plugin.getTaxEngine().getEconomy();
        String out = drain(admin);
        assertTrue(out.contains("Wealth tax: " + plugin.getTaxEngine().format(100.0) + " from 1 players"), out);
        assertTrue(out.contains("rich: "), out);
        assertTrue(out.contains("Inactivity fee: " + plugin.getTaxEngine().format(500.0) + " from 1 players"), out);
        assertTrue(out.contains("1 players would be skipped"), out);
        assertTrue(out.contains("off in config.yml"), out);
        assertEquals(1100.0, econ.getBalance(rich), 0.001);
        assertEquals(50.0, econ.getBalance(poor), 0.001);
    }

    @Test
    public void needsPermission() {
        PlayerMock player = server.addPlayer("someone");
        drain(player);

        player.performCommand("tax preview");
        server.getScheduler().performTicks(2);

        String out = drain(player);
        assertFalse(out.contains("Wealth tax:"), out);
        assertTrue(out.contains("permission"), out);
    }
}
