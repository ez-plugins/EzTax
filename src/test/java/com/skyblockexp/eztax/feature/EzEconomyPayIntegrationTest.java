package com.skyblockexp.eztax.feature;

import com.skyblockexp.ezeconomy.api.events.PlayerPayPlayerEvent;
import com.skyblockexp.ezeconomy.api.events.PostTransactionEvent;
import com.skyblockexp.ezeconomy.api.events.TransactionType;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class EzEconomyPayIntegrationTest extends AbstractEzTaxTest {

    private void configure() {
        plugin.getConfig().set("transaction-tax.enabled", true);
        plugin.getConfig().set("transaction-tax.apply-on-withdraw", true);
        plugin.getConfig().set("transaction-tax.percentage", 10.0);
        plugin.getConfig().set("transaction-tax.minimum-fee", 0.0);
        plugin.saveConfig();
        plugin.reloadEzTax();
    }

    private double recorded() {
        return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "stats.yml"))
                .getDouble("eztax_stats.stats.sink_transaction", 0.0);
    }

    @Test
    public void payment_getsFeeOnce_evenAfterReload_andIsRecordedAfterSuccess() {
        var payer = server.addPlayer("payer");
        var payee = server.addPlayer("payee");
        configure();
        plugin.reloadEzTax();

        var pay = new PlayerPayPlayerEvent(payer.getUniqueId(), payee.getUniqueId(), BigDecimal.valueOf(200), null);
        server.getPluginManager().callEvent(pay);
        assertEquals(20.0, pay.getFee().doubleValue(), 0.001);
        assertEquals(0.0, recorded(), 0.001, "Nothing is recorded before the transfer succeeds");

        server.getPluginManager().callEvent(new PostTransactionEvent(payer.getUniqueId(), payee.getUniqueId(),
                BigDecimal.valueOf(200), TransactionType.PAY, true, null, null, null, null,
                null, pay.getFee(), null));
        assertEquals(20.0, recorded(), 0.001);
    }

    @Test
    public void cancelledPayment_getsNoFee() {
        var payer = server.addPlayer("payer2");
        var payee = server.addPlayer("payee2");
        configure();

        var pay = new PlayerPayPlayerEvent(payer.getUniqueId(), payee.getUniqueId(), BigDecimal.valueOf(200), null);
        pay.setCancelled(true);
        server.getPluginManager().callEvent(pay);
        assertEquals(0, pay.getFee().signum());
    }

    @Test
    public void theTaxAccountPaysNoFee_butPayingItIsTaxed() {
        var bank = server.addPlayer("bank");
        var other = server.addPlayer("other");
        plugin.getConfig().set("tax-sink.destination", "player");
        plugin.getConfig().set("tax-sink.target-player", "bank");
        configure();

        var fromBank = new PlayerPayPlayerEvent(bank.getUniqueId(), other.getUniqueId(), BigDecimal.valueOf(200), null);
        server.getPluginManager().callEvent(fromBank);
        var toBank = new PlayerPayPlayerEvent(other.getUniqueId(), bank.getUniqueId(), BigDecimal.valueOf(200), null);
        server.getPluginManager().callEvent(toBank);

        assertEquals(0, fromBank.getFee().signum());
        assertEquals(20.0, toBank.getFee().doubleValue(), 0.001);
    }
}
