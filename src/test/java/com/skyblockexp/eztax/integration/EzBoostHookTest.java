package com.skyblockexp.eztax.integration;

import com.skyblockexp.ezboost.api.EzBoostAPI;
import com.skyblockexp.ezboost.boost.CustomBoostEffect;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

public class EzBoostHookTest extends AbstractEzTaxTest {

    @Override
    protected void onBeforePluginLoad() {
        EzBoostAPI.EFFECTS.clear();
        MockBukkit.createMockPlugin("EzBoost");
    }

    private PlayerMock rich() {
        PlayerMock player = server.addPlayer("rich");
        server.getServicesManager().getRegistration(Economy.class).getProvider().depositPlayer(player, 1_000_000);
        return player;
    }

    private CustomBoostEffect effect() {
        return EzBoostAPI.EFFECTS.get("tax_reduction");
    }

    @Test
    public void anActiveBoostLowersTaxesAndRemovingItRestoresThem() {
        enableAllTaxes();
        PlayerMock player = rich();
        double wealth = plugin.getTaxEngine().previewWealthTax(player);
        double transaction = plugin.getTaxEngine().calculateTransactionTaxForPlayer(player, 1_000);

        effect().apply(player, 50);

        assertEquals(wealth / 2, plugin.getTaxEngine().previewWealthTax(player), 0.001);
        assertEquals(transaction / 2, plugin.getTaxEngine().calculateTransactionTaxForPlayer(player, 1_000), 0.001);
        effect().remove(player);
        assertEquals(wealth, plugin.getTaxEngine().previewWealthTax(player), 0.001);
    }

    @Test
    public void theEffectRegisteredFirstStillWorksAfterAReload() {
        enableAllTaxes();
        PlayerMock player = rich();
        CustomBoostEffect first = effect();
        plugin.reloadEzTax();

        first.apply(player, 100);

        assertEquals(0.0, plugin.getTaxEngine().previewWealthTax(player), 0.001);
        first.remove(player);
    }

    @Test
    public void leavingEndsTheDiscount() {
        enableAllTaxes();
        PlayerMock player = rich();
        double wealth = plugin.getTaxEngine().previewWealthTax(player);
        effect().apply(player, 50);

        player.disconnect();

        assertEquals(wealth, plugin.getTaxEngine().previewWealthTax(player), 0.001);
    }
}
