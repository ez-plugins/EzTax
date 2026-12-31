package com.skyblockexp.eztax.integration;

import com.skyblockexp.ezeconomy.api.events.PlayerPayPlayerEvent;
import com.skyblockexp.ezeconomy.api.events.PostTransactionEvent;
import com.skyblockexp.ezeconomy.api.events.TransactionType;
import com.skyblockexp.ezeconomy.core.EzEconomyPlugin;
import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.economy.TaxedEconomy;
import com.skyblockexp.eztax.service.TaxEngine;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Taxes EzEconomy player payments through its pay events: the command, the pay GUI and pay-all.
 * Only load this class through {@link EzEconomyPayIntegration}, as EzEconomy is optional.
 */
class EzEconomyPayListener implements Listener {
    private final TaxConfig config;
    private final TaxEngine taxEngine;
    /** Fees added in the pay event, waiting for the payment to succeed. */
    private final Map<String, Double> pendingFees = new ConcurrentHashMap<>();

    EzEconomyPayListener(TaxConfig config, TaxEngine taxEngine) {
        this.config = config;
        this.taxEngine = taxEngine;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPay(PlayerPayPlayerEvent event) {
        String key = event.getSource() + ":" + event.getTarget();
        pendingFees.remove(key);
        if (!config.isTransactionTaxEnabled() || !config.isTransactionTaxApplyOnWithdraw()) return;
        if (taxedByVaultWrapper(event.getCurrency())) return;
        if (taxEngine.isTaxAccount(Bukkit.getOfflinePlayer(event.getSource()))) return;

        double tax = tax(event.getSource(), event.getAmount().doubleValue());
        if (tax <= 0) return;
        event.setFee(event.getFee().add(BigDecimal.valueOf(tax)));
        pendingFees.put(key, tax);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPaid(PostTransactionEvent event) {
        if (event.getType() != TransactionType.PAY || !event.isSuccess()) return;
        Double pending = pendingFees.remove(event.getSource() + ":" + event.getTarget());

        // Statistics and the tax sink work in the default currency; other currencies' tax is removed.
        if (!isDefaultCurrency(event.getCurrency())) return;

        if (pending != null) {
            double charged = Math.min(pending, event.getFee().doubleValue());
            if (charged <= 0) return;
            taxEngine.recordTransactionTax(event.getSource(), charged);
            Player player = Bukkit.getPlayer(event.getSource());
            if (player != null) player.sendMessage("Transaction tax: " + taxEngine.format(charged));
        } else if (config.isTransactionTaxEnabled() && !config.isTransactionTaxApplyOnWithdraw()
                && config.isTransactionTaxApplyOnDeposit() && !taxedByVaultWrapper(event.getCurrency())) {
            taxRecipient(event.getSource(), event.getTarget(), event.getAmount().doubleValue());
        }
    }

    /** Deposit-side tax: the pay event cannot lower what is received, so collect it afterwards. */
    private void taxRecipient(UUID payer, UUID payee, double amount) {
        Economy economy = taxEngine.getEconomy();
        double tax = tax(payer, amount);
        if (economy == null || tax <= 0 || tax >= amount || taxEngine.isExempt(payee)) return;
        if (taxEngine.isTaxAccount(Bukkit.getOfflinePlayer(payee))) return;
        boolean withdrawn = TaxedEconomy.withoutTax(() ->
                economy.withdrawPlayer(Bukkit.getOfflinePlayer(payee), tax).transactionSuccess());
        if (withdrawn) taxEngine.recordTransactionTax(payee, tax);
    }

    private double tax(UUID payer, double amount) {
        Player player = Bukkit.getPlayer(payer);
        if (player != null) {
            return taxEngine.calculateTransactionTaxForPlayer(player, amount);
        }
        return taxEngine.isExempt(payer) ? 0.0 : taxEngine.calculateTransactionTax(amount);
    }

    /** With EzEconomy's {@code pay.use_vault}, payments pass through our wrapper and are taxed there. */
    private boolean taxedByVaultWrapper(String currency) {
        Plugin ezEconomy = Bukkit.getPluginManager().getPlugin("EzEconomy");
        if (ezEconomy == null || !ezEconomy.getConfig().getBoolean("pay.use_vault", false) || !isDefaultCurrency(currency)) {
            return false;
        }
        RegisteredServiceProvider<Economy> registration = Bukkit.getServicesManager().getRegistration(Economy.class);
        return registration != null && registration.getProvider() instanceof TaxedEconomy;
    }

    private boolean isDefaultCurrency(String currency) {
        Plugin ezEconomy = Bukkit.getPluginManager().getPlugin("EzEconomy");
        return currency == null
                || !(ezEconomy instanceof EzEconomyPlugin)
                || currency.equalsIgnoreCase(((EzEconomyPlugin) ezEconomy).getDefaultCurrency());
    }
}
