package com.skyblockexp.eztax.service;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The money a player keeps in Vault banks they own, for {@code wealth-tax.include-banks}.
 *
 * <p>Vault can only say whether a player owns a given bank, so every bank is asked about. Which banks a
 * player owns is remembered for a minute, because warnings and placeholders ask on the server thread.
 * Balances are always read fresh.</p>
 */
final class BankBalances {
    private static final long REMEMBER_MILLIS = 60_000L;

    private static final class Owned {
        private final List<String> banks;
        private final long until;

        private Owned(List<String> banks, long until) {
            this.banks = banks;
            this.until = until;
        }
    }

    private final Map<UUID, Owned> owned = new ConcurrentHashMap<>();

    /** Balance per owned bank, leaving out {@code exclude} (the bank that receives the tax). */
    Map<String, Double> of(Economy economy, OfflinePlayer player, String exclude) {
        Map<String, Double> balances = new LinkedHashMap<>();
        for (String bank : banksOf(economy, player)) {
            if (bank.equalsIgnoreCase(exclude)) {
                continue;
            }
            EconomyResponse response = economy.bankBalance(bank);
            if (response != null && response.transactionSuccess() && response.balance > 0) {
                balances.put(bank, response.balance);
            }
        }
        return balances;
    }

    private List<String> banksOf(Economy economy, OfflinePlayer player) {
        long now = System.currentTimeMillis();
        Owned known = owned.get(player.getUniqueId());
        if (known != null && known.until > now) {
            return known.banks;
        }
        List<String> banks = new ArrayList<>();
        for (String bank : economy.getBanks()) {
            EconomyResponse response = economy.isBankOwner(bank, player);
            if (response != null && response.transactionSuccess()) {
                banks.add(bank);
            }
        }
        owned.put(player.getUniqueId(), new Owned(banks, now + REMEMBER_MILLIS));
        return banks;
    }
}
