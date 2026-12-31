package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.economy.InternalEconomy;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

import static org.junit.jupiter.api.Assertions.*;

public class TaxAccountFeatureTest extends AbstractEzTaxTest {

    private class RejectingDeposits extends InternalEconomy {
        RejectingDeposits() {
            super(plugin);
        }

        void fund(OfflinePlayer player) {
            super.depositPlayer(player, 1_000_000);
        }

        @Override
        public EconomyResponse depositPlayer(OfflinePlayer player, double amount) {
            return new EconomyResponse(0, 0, EconomyResponse.ResponseType.FAILURE, "full");
        }
    }

    private Economy economy() {
        return server.getServicesManager().getRegistration(Economy.class).getProvider();
    }

    private void set(String path, Object value) {
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
    }

    private PlayerMock rich(String name) {
        PlayerMock player = server.addPlayer(name);
        economy().depositPlayer(player, 1_000_000);
        return player;
    }

    private void accountNamed(String name) {
        set("tax-sink.destination", "player");
        set("tax-sink.target-player", name);
    }

    private void pay(PlayerMock sender, String target) {
        server.getPluginManager().callEvent(new PlayerCommandPreprocessEvent(sender, "/pay " + target + " 100"));
    }

    private double recorded(String key) {
        return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "stats.yml"))
                .getDouble("eztax_stats.stats." + key, 0.0);
    }

    @Test
    public void collectedTaxReachesTheAccount() {
        PlayerMock bank = server.addPlayer("bank");
        accountNamed("bank");
        enableAllTaxes();
        PlayerMock payer = rich("payer");

        plugin.getTaxEngine().applyWealthTax(payer);

        assertEquals(15_000.0, economy().getBalance(bank), 0.001);
    }

    @Test
    public void theAccountIsNotCharged() {
        PlayerMock bank = server.addPlayer("bank");
        accountNamed("bank");
        enableAllTaxes();
        economy().depositPlayer(bank, 1_000_000);
        double before = economy().getBalance(bank);

        plugin.getTaxEngine().applyWealthTax(bank);
        plugin.getTaxEngine().applyDeathFee(bank);
        economy().withdrawPlayer(bank, 1_000);

        assertEquals(before - 1_000, economy().getBalance(bank), 0.001);
        assertEquals(0.0, plugin.getTaxEngine().previewWealthTax(bank), 0.001);
        assertEquals(0.0, recorded("sink_wealth") + recorded("sink_death") + recorded("sink_transaction"), 0.001);
    }

    @Test
    public void payingFromTheAccountIsNotTaxedWithCommandCapture() {
        PlayerMock bank = rich("bank");
        PlayerMock other = server.addPlayer("other");
        accountNamed("bank");
        set("transaction-tax.percentage", 10.0);
        plugin.reloadEzTax();

        pay(bank, "other");

        assertEquals(999_900.0, economy().getBalance(bank), 0.001);
        assertEquals(100.0, economy().getBalance(other), 0.001);
    }

    @Test
    public void onDepositSideTaxTheRecipientDecides() {
        PlayerMock bank = rich("bank");
        PlayerMock other = rich("other");
        accountNamed("bank");
        set("transaction-tax.percentage", 10.0);
        set("transaction-tax.apply-on-withdraw", false);
        set("transaction-tax.apply-on-deposit", true);
        plugin.reloadEzTax();

        pay(bank, "other");
        assertEquals(1_000_090.0, economy().getBalance(other), 0.001, "the recipient still pays the tax");
        assertEquals(999_910.0, economy().getBalance(bank), 0.001, "which lands on the account");

        pay(other, "bank");
        assertEquals(1_000_010.0, economy().getBalance(bank), 0.001, "the account receives the full amount");
    }

    @Test
    public void theStoredUuidSurvivesARenameButNotAHandEdit() {
        PlayerMock renamed = server.addPlayer("NewName");
        PlayerMock edited = server.addPlayer("edited");
        accountNamed("OldName");
        set("tax-sink.target-uuid", renamed.getUniqueId().toString());
        set("tax-sink.target-uuid-name", "OldName");
        enableAllTaxes();

        assertTrue(plugin.getTaxEngine().isTaxAccount(renamed));
        assertTrue(plugin.getTaxEngine().isTaxAccount("NewName"));

        set("tax-sink.target-player", "edited");
        plugin.reloadEzTax();

        assertTrue(plugin.getTaxEngine().isTaxAccount(edited));
        assertFalse(plugin.getTaxEngine().isTaxAccount(renamed));
    }

    @Test
    public void anInvalidUuidFallsBackToTheName() {
        PlayerMock bank = server.addPlayer("bank");
        accountNamed("bank");
        set("tax-sink.target-uuid", "not-a-uuid");
        set("tax-sink.target-uuid-name", "bank");
        enableAllTaxes();

        assertTrue(plugin.getTaxEngine().isTaxAccount(bank));
    }

    @Test
    public void aFailedDepositAndAnUnknownNameAreLogged() {
        accountNamed("Nobody");
        enableAllTaxes();
        List<String> log = new ArrayList<>();
        Handler handler = new Handler() {
            @Override public void publish(LogRecord record) { log.add(record.getMessage()); }
            @Override public void flush() {}
            @Override public void close() {}
        };
        plugin.getLogger().addHandler(handler);

        PlayerMock payer = rich("payer");
        plugin.getTaxEngine().applyWealthTax(payer);
        assertTrue(log.stream().anyMatch(line -> line.contains("No player called 'Nobody'")), log.toString());

        RejectingDeposits rejecting = new RejectingDeposits();
        rejecting.fund(payer);
        plugin.getTaxEngine().setEconomy(rejecting);
        plugin.getTaxEngine().applyWealthTax(payer);
        assertTrue(log.stream().anyMatch(line -> line.contains("Could not pay")), log.toString());
    }
}
