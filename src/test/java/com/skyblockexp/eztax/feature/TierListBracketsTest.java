package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class TierListBracketsTest extends AbstractEzTaxTest {

    private static Map<String, Object> tier(double threshold, double rate) {
        return Map.of("threshold", threshold, "rate", rate);
    }

    @Test
    public void transactionTax_tierList_isMarginal() {
        plugin.getConfig().set("transaction-tax.minimum-fee", 0.0);
        plugin.getConfig().set("transaction-tax.brackets", List.of(tier(0, 0.0), tier(1000, 10.0), tier(2000, 20.0)));
        plugin.saveConfig();
        plugin.reloadEzTax();

        assertEquals(0.0, plugin.getTaxEngine().calculateTransactionTax(500), 0.001);
        // 1000 at 0% + 500 at 10%
        assertEquals(50.0, plugin.getTaxEngine().calculateTransactionTax(1500), 0.001);
        // 1000 at 0% + 1000 at 10% + 1000 at 20%
        assertEquals(300.0, plugin.getTaxEngine().calculateTransactionTax(3000), 0.001);
    }

    @Test
    public void transactionTax_zeroTier_ignoresMinimumFee() {
        plugin.getConfig().set("transaction-tax.minimum-fee", 1.0);
        plugin.getConfig().set("transaction-tax.brackets", List.of(tier(0, 0.0), tier(1000, 10.0)));
        plugin.saveConfig();
        plugin.reloadEzTax();

        assertEquals(0.0, plugin.getTaxEngine().calculateTransactionTax(999), 0.001);
        assertEquals(1.0, plugin.getTaxEngine().calculateTransactionTax(1001), 0.001); // 0.1 -> minimum fee
    }

    @Test
    public void wealthTax_tierList_isMarginal() {
        var player = server.addPlayer("tierwealth");
        plugin.getConfig().set("wealth-tax.enabled", true);
        plugin.getConfig().set("wealth-tax.threshold", 0.0);
        plugin.getConfig().set("wealth-tax.percentage", 0.0);
        plugin.getConfig().set("wealth-tax.brackets", List.of(tier(0, 0.0), tier(100, 10.0), tier(200, 50.0)));
        plugin.saveConfig();
        plugin.reloadEzTax();

        var econ = plugin.getTaxEngine().getEconomy();
        econ.depositPlayer(player, 300.0);
        double before = econ.getBalance(player);
        plugin.getTaxEngine().applyWealthTax(player);
        // 100 free, 100 at 10% = 10, 100 above 200 at the open-ended 50% = 50
        assertEquals(60.0, before - econ.getBalance(player), 0.001);
    }
}
