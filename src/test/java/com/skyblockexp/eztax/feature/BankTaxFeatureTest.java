package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.economy.InternalEconomy;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class BankTaxFeatureTest extends AbstractEzTaxTest {

    private class Banks extends InternalEconomy {
        final Map<String, Double> money = new HashMap<>();
        final Map<String, UUID> owners = new HashMap<>();
        boolean refuseWithdrawals;

        Banks() {
            super(plugin);
        }

        void bank(String name, OfflinePlayer owner, double balance) {
            owners.put(name, owner.getUniqueId());
            money.put(name, balance);
        }

        private EconomyResponse result(String name, boolean ok) {
            return new EconomyResponse(0, money.getOrDefault(name, 0.0),
                    ok ? EconomyResponse.ResponseType.SUCCESS : EconomyResponse.ResponseType.FAILURE, ok ? null : "no");
        }

        @Override public boolean hasBankSupport() { return true; }
        @Override public List<String> getBanks() { return new ArrayList<>(money.keySet()); }
        @Override public EconomyResponse bankBalance(String name) { return result(name, money.containsKey(name)); }
        @Override public EconomyResponse isBankOwner(String name, OfflinePlayer player) {
            return result(name, player.getUniqueId().equals(owners.get(name)));
        }
        @Override public EconomyResponse bankWithdraw(String name, double amount) {
            if (refuseWithdrawals || money.getOrDefault(name, 0.0) < amount) return result(name, false);
            money.merge(name, -amount, Double::sum);
            return result(name, true);
        }
        @Override public EconomyResponse bankDeposit(String name, double amount) {
            if (!money.containsKey(name)) return result(name, false);
            money.merge(name, amount, Double::sum);
            return result(name, true);
        }
    }

    private Banks start(Map<String, Object> settings) {
        settings.forEach((path, value) -> plugin.getConfig().set(path, value));
        enableAllTaxes();
        Banks banks = new Banks();
        plugin.getTaxEngine().setEconomy(banks);
        return banks;
    }

    /** Threshold 250,000 at 2%: 1,000,000 in total is taxed 15,000. */
    @Test
    public void ownedBanksCountAndCoverWhatTheWalletCannot() {
        Banks banks = start(Map.of("wealth-tax.include-banks", true));
        PlayerMock player = server.addPlayer("saver");
        banks.depositPlayer(player, 10_000);
        banks.bank("mine", player, 990_000);
        banks.bank("other", server.addPlayer("someone"), 500_000);

        plugin.getTaxEngine().applyWealthTax(player);

        assertEquals(0.0, banks.getBalance(player), 0.001);
        assertEquals(985_000.0, banks.money.get("mine"), 0.001);
        assertEquals(500_000.0, banks.money.get("other"), 0.001);
    }

    @Test
    public void refusedBankWithdrawalReturnsTheWalletPart() {
        Banks banks = start(Map.of("wealth-tax.include-banks", true));
        PlayerMock player = server.addPlayer("saver");
        banks.depositPlayer(player, 10_000);
        banks.bank("mine", player, 990_000);
        banks.refuseWithdrawals = true;

        plugin.getTaxEngine().applyWealthTax(player);

        assertEquals(10_000.0, banks.getBalance(player), 0.001);
        assertEquals(990_000.0, banks.money.get("mine"), 0.001);
    }

    @Test
    public void banksAreIgnoredByDefault() {
        Banks banks = start(Map.of());
        PlayerMock player = server.addPlayer("saver");
        banks.depositPlayer(player, 10_000);
        banks.bank("mine", player, 990_000);

        plugin.getTaxEngine().applyWealthTax(player);

        assertEquals(10_000.0, banks.getBalance(player), 0.001);
    }

    @Test
    public void taxCanBePaidIntoABankThatIsNotItselfTaxed() {
        Banks banks = start(Map.of("wealth-tax.include-banks", true,
                "tax-sink.destination", "bank", "tax-sink.target-bank", "treasury"));
        PlayerMock owner = server.addPlayer("owner");
        banks.bank("treasury", owner, 2_000_000);
        PlayerMock player = server.addPlayer("rich");
        banks.depositPlayer(player, 1_000_000);

        plugin.getTaxEngine().applyWealthTax(player);
        plugin.getTaxEngine().applyWealthTax(owner);

        assertEquals(2_015_000.0, banks.money.get("treasury"), 0.001);
    }
}
