package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.service.TaxSink;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class OfflineSummaryFeatureTest extends AbstractEzTaxTest {

    private Economy economy() {
        return server.getServicesManager().getRegistration(Economy.class).getProvider();
    }

    private PlayerMock richOffline(String name) {
        PlayerMock player = server.addPlayer(name);
        economy().depositPlayer(player, 1_000_000);
        player.disconnect();
        return player;
    }

    private static List<String> messages(PlayerMock player) {
        List<String> all = new ArrayList<>();
        for (String line = player.nextMessage(); line != null; line = player.nextMessage()) {
            all.add(line.replaceAll("\u00a7.", ""));
        }
        return all;
    }

    @Test
    public void joiningShowsWhatWasTakenAndSummaryRepeatsIt() {
        enableAllTaxes();
        PlayerMock away = richOffline("away");
        plugin.getTaxEngine().applyWealthTax(away);
        messages(away);

        away.reconnect();

        List<String> onJoin = messages(away);
        assertTrue(onJoin.stream().anyMatch(l -> l.contains("Wealth tax: ") && l.contains("15")), onJoin.toString());
        away.performCommand("tax summary");
        assertTrue(messages(away).stream().anyMatch(l -> l.contains("Total: ")));
    }

    @Test
    public void isNotRepeatedOnTheNextJoin() {
        enableAllTaxes();
        PlayerMock away = richOffline("away");
        plugin.getTaxEngine().applyWealthTax(away);
        away.reconnect();
        away.disconnect();
        messages(away);

        away.reconnect();

        assertTrue(messages(away).stream().noneMatch(l -> l.contains("Wealth tax: ")));
    }

    @Test
    public void survivesARestart() {
        enableAllTaxes();
        PlayerMock away = richOffline("away");
        plugin.getTaxEngine().applyWealthTax(away);

        plugin.reloadEzTax();

        assertEquals(15_000.0, plugin.getTaxEngine().getOfflineTaxLog().take(away.getUniqueId()).get(TaxSink.WEALTH), 0.001);
    }

    @Test
    public void onlineChargesAreNotListed() {
        enableAllTaxes();
        PlayerMock here = server.addPlayer("here");
        economy().depositPlayer(here, 1_000_000);

        plugin.getTaxEngine().applyWealthTax(here);

        assertTrue(plugin.getTaxEngine().getOfflineTaxLog().take(here.getUniqueId()).isEmpty());
    }
}
