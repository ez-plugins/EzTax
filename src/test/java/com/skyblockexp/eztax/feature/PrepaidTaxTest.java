package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.service.PrepaymentService;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.service.TaxSink;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** {@code /eztax pay} and {@code payfine}: what is paid is recorded properly and not charged twice. */
public class PrepaidTaxTest extends AbstractEzTaxTest {

    private TaxEngine engine;
    private Economy econ;

    @BeforeEach
    public void flatWealthTax() {
        plugin.getConfig().set("wealth-tax.enabled", true);
        plugin.getConfig().set("wealth-tax.threshold", 0.0);
        plugin.getConfig().set("wealth-tax.percentage", 10.0);
        plugin.getConfig().set("wealth-tax.brackets", null);
        plugin.getConfig().set("tax-sink.destination", "burn");
        plugin.saveConfig();
        plugin.reloadEzTax();
        engine = plugin.getTaxEngine();
        econ = engine.getEconomy();
    }

    private double recorded(String sink) {
        File statsFile = new File(plugin.getDataFolder(), "stats.yml");
        return YamlConfiguration.loadConfiguration(statsFile).getDouble("eztax_stats.stats.sink_" + sink, 0.0);
    }

    @Test
    public void taxDueIsWhatTheNextRunWouldCharge() {
        PlayerMock player = server.addPlayer("payer_due");
        econ.depositPlayer(player, 1000.0);

        assertEquals(100.0, engine.getTaxDue(player.getUniqueId()), 0.001);
        assertEquals(100.0, engine.getTaxBreakdown(player.getUniqueId()).get("wealth"), 0.001);
    }

    @Test
    public void payTaxIsRecordedAsWealthTaxAndMovesMoney() {
        PlayerMock player = server.addPlayer("payer_wealth");
        econ.depositPlayer(player, 1000.0);

        assertTrue(engine.payTax(player.getUniqueId(), 100.0));

        assertEquals(900.0, econ.getBalance(player), 0.001);
        assertEquals(100.0, recorded("wealth"), 0.001, "paid tax belongs to the wealth sink");
        assertEquals(0.0, recorded("transaction"), 0.001, "it is not transaction tax");
    }

    @Test
    public void paidTaxIsNotChargedAgainAtTheNextRun() {
        PlayerMock player = server.addPlayer("payer_credit");
        econ.depositPlayer(player, 1000.0);
        assertTrue(engine.payTax(player.getUniqueId(), 100.0));
        // 10% of 900 would be 90, which the 100 already paid covers
        assertEquals(0.0, engine.getTaxDue(player.getUniqueId()), 0.001);

        engine.applyWealthTax(player);

        assertEquals(900.0, econ.getBalance(player), 0.001, "nothing more is taken");
        assertEquals(100.0, recorded("wealth"), 0.001);
    }

    @Test
    public void nextRunOnlyChargesWhatTheCreditDoesNotCover() {
        PlayerMock player = server.addPlayer("payer_partial");
        econ.depositPlayer(player, 1000.0);
        assertTrue(engine.payTax(player.getUniqueId(), 40.0));
        // the balance is now 960, so the run would take 10% = 96, minus the 40 already paid
        assertEquals(56.0, engine.getTaxDue(player.getUniqueId()), 0.001);

        engine.applyWealthTax(player);

        assertEquals(960.0 - 56.0, econ.getBalance(player), 0.001);
        assertEquals(90.4, engine.getTaxDue(player.getUniqueId()), 0.001, "the credit is used up: the next cycle charges in full");
    }

    @Test
    public void payingMoreThanDueOnlyTakesWhatIsDue() {
        PlayerMock player = server.addPlayer("payer_cap");
        econ.depositPlayer(player, 1000.0);

        assertTrue(engine.payTax(player.getUniqueId(), 5000.0));

        assertEquals(900.0, econ.getBalance(player), 0.001);
    }

    @Test
    public void nothingToPayFailsWithoutTakingMoney() {
        PlayerMock player = server.addPlayer("payer_none");
        plugin.getConfig().set("wealth-tax.threshold", 5000.0);
        plugin.saveConfig();
        plugin.reloadEzTax();
        engine = plugin.getTaxEngine();
        econ = engine.getEconomy();
        econ.depositPlayer(player, 1000.0);

        assertEquals(0.0, engine.getTaxDue(player.getUniqueId()), 0.001);
        assertFalse(engine.payTax(player.getUniqueId(), 100.0));
        assertEquals(1000.0, econ.getBalance(player), 0.001);
    }

    @Test
    public void exemptPlayersOweNothing() {
        PlayerMock player = server.addPlayer("payer_exempt");
        econ.depositPlayer(player, 1000.0);
        plugin.getExemptionService().addExemption(player.getUniqueId());

        assertEquals(0.0, engine.getTaxDue(player.getUniqueId()), 0.001);
        assertFalse(engine.payTax(player.getUniqueId(), 100.0));
    }

    @Test
    public void activePlayersOweNoInactivityFeeAndDeathFinesAreNeverOutstanding() {
        plugin.getConfig().set("inactivity-fee.enabled", true);
        plugin.getConfig().set("inactivity-fee.days-inactive", 30);
        plugin.getConfig().set("inactivity-fee.flat-fee", 50.0);
        plugin.saveConfig();
        plugin.reloadEzTax();
        engine = plugin.getTaxEngine();
        econ = engine.getEconomy();
        PlayerMock player = server.addPlayer("payer_fines");
        econ.depositPlayer(player, 1000.0);

        var fines = engine.getFineBreakdown(player.getUniqueId());

        assertEquals(0.0, fines.get("inactivity"), 0.001, "an online player is not inactive");
        assertEquals(0.0, fines.get("death"), 0.001, "death fees are taken when the player dies");
        assertEquals(0.0, engine.getFineDue(player.getUniqueId()), 0.001);
        assertFalse(engine.payFine(player.getUniqueId(), 50.0));
        assertEquals(1000.0, econ.getBalance(player), 0.001);
    }

    @Test
    public void creditsSurviveARestart() {
        UUID id = UUID.randomUUID();
        PrepaymentService first = new PrepaymentService(plugin);
        first.addCredit(id, TaxSink.WEALTH, 25.5);

        PrepaymentService second = new PrepaymentService(plugin);

        assertEquals(25.5, second.getCredit(id, TaxSink.WEALTH), 0.001);
        assertEquals(0.0, second.getCredit(id, TaxSink.INACTIVITY), 0.001);
        assertEquals(10.0, second.consume(id, TaxSink.WEALTH, 10.0), 0.001);
        assertEquals(15.5, new PrepaymentService(plugin).getCredit(id, TaxSink.WEALTH), 0.001);
        assertEquals(15.5, second.consume(id, TaxSink.WEALTH, 100.0), 0.001, "cannot use more than the credit");
        assertEquals(0.0, new PrepaymentService(plugin).getCredit(id, TaxSink.WEALTH), 0.001);
    }
}
