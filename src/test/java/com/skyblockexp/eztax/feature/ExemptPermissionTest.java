package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.economy.TaxedEconomy;
import com.skyblockexp.eztax.service.ExemptionService;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/** {@code eztax.exempt} keeps a player out of every tax and fee, online or not. */
public class ExemptPermissionTest extends AbstractEzTaxTest {

    private TaxEngine engine;
    private Economy econ;

    @BeforeEach
    public void allTaxes() {
        plugin.getConfig().set("wealth-tax.threshold", 0.0);
        plugin.getConfig().set("wealth-tax.percentage", 10.0);
        plugin.getConfig().set("wealth-tax.brackets", null);
        plugin.getConfig().set("inactivity-fee.days-inactive", 0);
        plugin.getConfig().set("inactivity-fee.flat-fee", 50.0);
        plugin.getConfig().set("tax-sink.destination", "burn");
        enableAllTaxes();
        refresh();
    }

    /** The engine and economy wrapper are rebuilt whenever the plugin restarts. */
    private void refresh() {
        engine = plugin.getTaxEngine();
        econ = engine.getEconomy();
    }

    private PlayerMock richPlayer(String name) {
        PlayerMock player = server.addPlayer(name);
        TaxedEconomy.withoutTax(() -> econ.depositPlayer(player, 1000.0));
        return player;
    }

    /**
     * A player whose {@code eztax.exempt} is set directly. MockBukkit clears permission attachments before it
     * fires the quit event, which a real server does afterwards.
     */
    private static class RankedPlayer extends PlayerMock {
        private boolean exempt = true;

        RankedPlayer(ServerMock server, String name) {
            super(server, name);
        }

        @Override
        public boolean hasPermission(String name) {
            return ExemptionService.PERMISSION.equals(name) ? exempt : super.hasPermission(name);
        }
    }

    private RankedPlayer richHolder(String name) {
        RankedPlayer player = new RankedPlayer(server, name);
        server.addPlayer(player);
        TaxedEconomy.withoutTax(() -> econ.depositPlayer(player, 1000.0));
        return player;
    }

    private ExemptionService exemptions() {
        return plugin.getExemptionService();
    }

    @Test
    public void operatorsAreNotExemptByDefault() {
        PlayerMock op = richPlayer("an_op");
        op.setOp(true);

        engine.applyWealthTax(op);

        assertEquals(900.0, econ.getBalance(op), 0.001);
    }

    @Test
    public void onlineHolderPaysNoWealthDeathOrTransactionTax() {
        PlayerMock player = richPlayer("holder");
        player.addAttachment(plugin, ExemptionService.PERMISSION, true);

        engine.applyWealthTax(player);
        engine.applyDeathFee(player);
        econ.withdrawPlayer(player, 100.0);

        assertEquals(900.0, econ.getBalance(player), 0.001, "only the withdrawal itself");
        assertEquals(0.0, engine.getTaxDue(player.getUniqueId()), 0.001);
    }

    @Test
    public void holderStaysExemptAfterLoggingOff() {
        PlayerMock player = richHolder("away_holder");
        PlayerMock control = richPlayer("away_control");
        player.disconnect();
        control.disconnect();

        engine.handleTaxPayment(control);
        engine.handleTaxPayment(player);

        assertTrue(econ.getBalance(control) < 900.0, "both taxes apply to an offline player");
        assertEquals(1000.0, econ.getBalance(player), 0.001);
    }

    @Test
    public void rememberedPermissionSurvivesARestart() {
        PlayerMock player = richHolder("restart_holder");
        player.disconnect();

        plugin.reloadEzTax();

        assertTrue(exemptions().isExempt(player.getUniqueId()));
    }

    @Test
    public void permissionGivenWhileOnlineIsRememberedAtShutdown() {
        PlayerMock player = richHolder("late_holder");

        server.getPluginManager().disablePlugin(plugin);
        ExemptionService afterShutdown = new ExemptionService(plugin);

        assertTrue(afterShutdown.hasStoredExemptions());
    }

    @Test
    public void losingThePermissionEndsTheExemption() {
        RankedPlayer player = richHolder("demoted");
        player.disconnect();
        assertTrue(exemptions().isExempt(player.getUniqueId()));

        player.reconnect();
        player.exempt = false;
        player.disconnect();

        assertFalse(exemptions().isExempt(player.getUniqueId()));
    }

    @Test
    public void theExemptCommandsManageOnlyTheirOwnList() {
        PlayerMock admin = server.addPlayer("admin");
        admin.setOp(true);
        PlayerMock player = richHolder("ranked");

        admin.performCommand("tax unexempt ranked");
        assertTrue(exemptions().isExempt(player.getUniqueId()), "unexempt cannot take a permission away");

        admin.performCommand("tax exempt ranked");
        assertTrue(exemptions().isListed(player.getUniqueId()), "can be listed as well, to outlast the rank");
    }

    @Test
    public void exemptRecipientOfACapturedPayIsNotTaxed() {
        plugin.getConfig().set("transaction-tax.capture-commands", true);
        plugin.getConfig().set("transaction-tax.apply-on-withdraw", false);
        plugin.getConfig().set("transaction-tax.apply-on-deposit", true);
        plugin.saveConfig();
        plugin.reloadEzTax();
        refresh();
        PlayerMock sender = richPlayer("payer");
        PlayerMock target = richPlayer("payee");
        exemptions().addExemption(target.getUniqueId());

        server.getPluginManager().callEvent(new PlayerCommandPreprocessEvent(sender, "/pay payee 100"));

        assertEquals(1100.0, econ.getBalance(target), 0.001);
    }

    @Test
    public void exemptOfflinePlayerPaysNoTransactionTaxByObjectOrName() {
        PlayerMock player = richPlayer("listed_away");
        exemptions().addExemption(player.getUniqueId());
        player.disconnect();

        econ.withdrawPlayer(server.getOfflinePlayer(player.getUniqueId()), 100.0);
        econ.withdrawPlayer("listed_away", 100.0);
        econ.depositPlayer("listed_away", 100.0);

        assertEquals(900.0, econ.getBalance(player), 0.001);
    }
}
