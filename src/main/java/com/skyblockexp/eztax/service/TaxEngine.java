package com.skyblockexp.eztax.service;

import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.economy.VaultHook;
import com.skyblockexp.eztax.repository.TaxHistoryRepository;
import com.skyblockexp.eztax.repository.TrackedPlayerRepository;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public class TaxEngine {
    private final TaxConfig config;
    private final StatsService statsService;
    private final VaultHook vaultHook;
    private Economy economy;
    private final Logger logger;
    private ExemptionService exemptionService;
    private TaxHistoryRepository taxHistoryRepository;
    private TrackedPlayerRepository trackedPlayerRepository;
    private PrepaymentService prepaymentService;
    private TaxCollectionListener collectionListener;
    private final TaxAccount taxAccount;
    private boolean warnedUnknownAccount;
    private boolean warnedNoBanks;
    private final BankBalances bankBalances = new BankBalances();

    /** The tax account is never charged: its own money would only come straight back to it. */
    public boolean isTaxAccount(OfflinePlayer player) {
        return taxAccount.is(player);
    }

    public boolean isTaxAccount(String playerName) {
        return taxAccount.is(playerName);
    }

    public void setPrepaymentService(PrepaymentService prepaymentService) {
        this.prepaymentService = prepaymentService;
    }

    private OfflineTaxLog offlineTaxLog;

    public void setOfflineTaxLog(OfflineTaxLog offlineTaxLog) {
        this.offlineTaxLog = offlineTaxLog;
    }

    public OfflineTaxLog getOfflineTaxLog() {
        return offlineTaxLog;
    }

    /** {@code true} when nothing may be charged to this player. */
    public boolean isExempt(UUID playerId) {
        return exemptionService != null && exemptionService.isExempt(playerId);
    }

    /** As {@link #isExempt(UUID)}, for economy calls that only pass a name. */
    public boolean isExempt(String playerName) {
        if (exemptionService == null || playerName == null || playerName.isEmpty()) {
            return false;
        }
        Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return exemptionService.isExempt(online.getUniqueId());
        }
        if (!exemptionService.hasStoredExemptions()) {
            return false;
        }
        @SuppressWarnings("deprecation")
        OfflinePlayer offline = Bukkit.getOfflinePlayer(playerName);
        return exemptionService.isExempt(offline.getUniqueId());
    }

    public void setCollectionListener(TaxCollectionListener collectionListener) {
        this.collectionListener = collectionListener;
    }

    /** Wealth tax and inactivity fee for one player, as the scheduled runs apply them. */
    public void handleTaxPayment(OfflinePlayer player) {
        applyWealthTax(player);
        applyInactivityFee(player);
    }

    /**
     * Fines that will be charged to the player at the next scheduled run.
     *
     * <p>Death fees are taken the moment the player dies, so there is never one outstanding;
     * the {@code death} entry is always {@code 0}.</p>
     */
    public Map<String, Double> getFineBreakdown(UUID playerId) {
        Map<String, Double> breakdown = new LinkedHashMap<>();
        OfflinePlayer player = Bukkit.getOfflinePlayer(playerId);
        breakdown.put("inactivity", Math.max(0.0, calculateInactivityFee(player) - credit(playerId, TaxSink.INACTIVITY)));
        breakdown.put("death", 0.0);
        return breakdown;
    }

    public double getFineDue(UUID playerId) {
        return sum(getFineBreakdown(playerId));
    }

    /**
     * Taxes that will be charged to the player at the next scheduled run.
     *
     * <p>Transaction tax is taken at the moment of each payment, so the {@code transaction}
     * entry is always {@code 0}.</p>
     */
    public Map<String, Double> getTaxBreakdown(UUID playerId) {
        Map<String, Double> breakdown = new LinkedHashMap<>();
        OfflinePlayer player = Bukkit.getOfflinePlayer(playerId);
        breakdown.put("wealth", Math.max(0.0, calculateWealthTax(player) - credit(playerId, TaxSink.WEALTH)));
        breakdown.put("transaction", 0.0);
        return breakdown;
    }

    public double getTaxDue(UUID playerId) {
        return sum(getTaxBreakdown(playerId));
    }

    /**
     * Pay wealth tax ahead of the next scheduled run. At most {@link #getTaxDue(UUID)} is taken;
     * the next run then charges that much less.
     *
     * @return {@code true} when money was collected
     */
    public boolean payTax(UUID playerId, double amount) {
        return payInAdvance(playerId, amount, getTaxDue(playerId), TaxSink.WEALTH);
    }

    /**
     * Pay fines ahead of the next scheduled run. At most {@link #getFineDue(UUID)} is taken;
     * the next run then charges that much less.
     *
     * @return {@code true} when money was collected
     */
    public boolean payFine(UUID playerId, double amount) {
        return payInAdvance(playerId, amount, getFineDue(playerId), TaxSink.INACTIVITY);
    }

    private boolean payInAdvance(UUID playerId, double requested, double due, TaxSink sink) {
        if (economy == null || requested <= 0 || due <= 0) {
            return false;
        }
        double amount = roundCurrency(Math.min(requested, due));
        OfflinePlayer player = Bukkit.getOfflinePlayer(playerId);
        if (!collect(player, amount, sink, false)) {
            return false;
        }
        if (prepaymentService != null) {
            prepaymentService.addCredit(playerId, sink, amount);
        }
        return true;
    }

    private double credit(UUID playerId, TaxSink sink) {
        return prepaymentService == null ? 0.0 : prepaymentService.getCredit(playerId, sink);
    }

    private static double sum(Map<String, Double> breakdown) {
        return breakdown.values().stream().mapToDouble(Double::doubleValue).sum();
    }

        public double calculateProgressiveTax(double taxableAmount, java.util.List<Object> brackets, double defaultPercent, String type) {
            if (taxableAmount <= 0) return 0.0;
            if (brackets == null || brackets.isEmpty()) {
                return roundCurrency(taxableAmount * (defaultPercent / 100.0));
            }

            // Brackets expected to be instances of TaxConfig.WealthBracket (or maps).
            double remaining = taxableAmount;
            double prevLimit = 0.0;
            double tax = 0.0;

            for (Object o : brackets) {
                if (o == null) continue;
                double limit;
                double percent;
                if (o instanceof com.skyblockexp.eztax.config.TaxConfig.WealthBracket) {
                    com.skyblockexp.eztax.config.TaxConfig.WealthBracket wb = (com.skyblockexp.eztax.config.TaxConfig.WealthBracket) o;
                    limit = wb.getLimit();
                    percent = wb.getPercent();
                } else if (o instanceof java.util.Map) {
                    java.util.Map<?,?> m = (java.util.Map<?,?>) o;
                    Object l = m.get("limit");
                    Object p = m.get("percent");
                    limit = l instanceof Number ? ((Number) l).doubleValue() : -1.0;
                    percent = p instanceof Number ? ((Number) p).doubleValue() : defaultPercent;
                } else {
                    continue;
                }

                if (limit <= prevLimit) continue; // skip invalid

                double upper = Math.min(limit, taxableAmount);
                double inBracket = Math.max(0.0, upper - prevLimit);
                if (inBracket > 0) {
                    tax += inBracket * (percent / 100.0);
                    remaining -= inBracket;
                }
                prevLimit = limit;
                if (remaining <= 0) break;
            }

            // Any remaining amount above highest bracket is taxed at defaultPercent
            if (remaining > 0) {
                tax += remaining * (defaultPercent / 100.0);
            }

            return roundCurrency(tax);
        }

    public TaxEngine(TaxConfig config, StatsService statsService, VaultHook vaultHook, Logger logger) {
        this.config = config;
        this.statsService = statsService;
        this.vaultHook = vaultHook;
        this.economy = vaultHook != null ? vaultHook.getEconomy() : null;
        this.logger = logger;
        this.taxAccount = new TaxAccount(config);
    }

    /**
     * Update the underlying economy implementation (used to switch to the taxed wrapper after
     * registration in testing/runtime initialization).
     */
    public void setEconomy(Economy economy) {
        this.economy = economy;
    }
    
    public void setExemptionService(ExemptionService exemptionService) {
        this.exemptionService = exemptionService;
    }

    public void setTaxHistoryRepository(TaxHistoryRepository taxHistoryRepository) {
        this.taxHistoryRepository = taxHistoryRepository;
    }

    public void setTrackedPlayerRepository(TrackedPlayerRepository trackedPlayerRepository) {
        this.trackedPlayerRepository = trackedPlayerRepository;
    }

    public Economy getEconomy() {
        return economy;
    }

    public void recordTransactionTax(String playerName, double amount) {
        if (amount <= 0) {
            return;
        }
        statsService.recordTax(TaxSink.TRANSACTION, amount);
        // The tax was already withdrawn from the player; route it to the configured sink.
        distributeTax(amount);
        noteIfOffline(playerName, amount);
        debug(String.format(Locale.US, "Transaction tax recorded for %s: %.2f", playerName, amount));
    }

    public void recordTransactionTax(UUID playerId, double amount) {
        recordTransactionTax(playerId.toString(), amount);
    }

    /**
     * Only payers identified by UUID are noted: finding the player behind a bare name can mean a web
     * lookup on the server thread.
     */
    private void noteIfOffline(String who, double amount) {
        if (offlineTaxLog == null || who == null || who.length() != 36) {
            return;
        }
        UUID id;
        try {
            id = UUID.fromString(who);
        } catch (IllegalArgumentException notAnId) {
            return;
        }
        if (!Bukkit.getOfflinePlayer(id).isOnline()) {
            offlineTaxLog.record(id, TaxSink.TRANSACTION, amount);
        }
    }

    public void applyWealthTax(OfflinePlayer player) {
        if (!config.isWealthTaxEnabled()) {
            debug("Wealth tax disabled, skipping");
            return;
        }
        double tax = calculateWealthTax(player);
        if (tax <= 0) {
            return;
        }
        tax = afterPrepayment(player, TaxSink.WEALTH, tax);
        if (tax <= 0) {
            debug("Wealth tax for " + player.getName() + " was already paid in advance");
            return;
        }
        collect(player, tax, TaxSink.WEALTH, true);
    }

    public void applyInactivityFee(OfflinePlayer player) {
        if (!config.isInactivityFeeEnabled()) {
            return;
        }
        double fee = calculateInactivityFee(player);
        if (fee <= 0) {
            return;
        }
        fee = afterPrepayment(player, TaxSink.INACTIVITY, fee);
        if (fee <= 0) {
            debug("Inactivity fee for " + player.getName() + " was already paid in advance");
            return;
        }
        collect(player, fee, TaxSink.INACTIVITY, true);
    }

    public void applyDeathFee(Player player) {
        if (!config.isDeathFeeEnabled()) {
            return;
        }
        
        // Check exemption
        if (exemptionService != null && exemptionService.isExempt(player.getUniqueId())) {
            debug("Death fee skipped for " + player.getName() + " (exempt)");
            return;
        }
        
        if (isTaxAccount(player)) {
            return;
        }

        if (config.getDeathFeeDisabledWorlds().contains(player.getWorld().getName())) {
            return;
        }
        double balance = economy.getBalance(player);
        if (balance <= 0) {
            return;
        }
        double fee = roundCurrency(balance * (config.getDeathFeePercent() / 100.0D));
        if (config.getDeathFeeMaxLoss() > 0) {
            fee = Math.min(fee, config.getDeathFeeMaxLoss());
        }
        if (fee <= 0) {
            return;
        }
        collect(player, TaxReductions.apply(player.getUniqueId(), fee), TaxSink.DEATH, true);
    }

    /** Takes whatever the player already paid in advance off {@code amount} and returns what is left to collect. */
    private double afterPrepayment(OfflinePlayer player, TaxSink sink, double amount) {
        if (prepaymentService == null) {
            return amount;
        }
        double used = prepaymentService.consume(player.getUniqueId(), sink, amount);
        return roundCurrency(amount - used);
    }

    /** What the player would be charged by the next scheduled wealth tax run, ignoring prepayments. */
    private double calculateWealthTax(OfflinePlayer player) {
        return config.isWealthTaxEnabled() ? wealthTaxAmount(player) : 0.0;
    }

    /**
     * What a run of {@code sink} would take from this player, even when that tax is switched off.
     * Nothing is charged and prepayments are not used up.
     */
    public double previewCharge(OfflinePlayer player, TaxSink sink) {
        double amount = sink == TaxSink.WEALTH ? wealthTaxAmount(player) : inactivityFeeAmount(player);
        return Math.max(0.0, roundCurrency(amount - credit(player.getUniqueId(), sink)));
    }

    private double wealthTaxAmount(OfflinePlayer player) {
        if (economy == null) {
            return 0.0;
        }
        
        // Check exemption
        if (exemptionService != null && exemptionService.isExempt(player.getUniqueId())) {
            debug("Wealth tax skipped for " + player.getName() + " (exempt)");
            return 0.0;
        }
        if (isTaxAccount(player)) {
            return 0.0;
        }
        
        double balance = economy.getBalance(player) + sum(countedBanks(player));
        if (balance <= config.getWealthTaxThreshold()) {
            return 0.0;
        }
        double taxableAmount = balance - config.getWealthTaxThreshold();
        
        // Get tax percentage based on group if enabled
        double taxPercent = config.getWealthTaxPercent();
        if (config.isGroupTaxesEnabled() && player.isOnline() && player.getPlayer() != null) {
            String group = vaultHook.getPrimaryGroup(player.getPlayer());
            taxPercent = config.getWealthTaxPercentForGroup(group);
            if (group != null) {
                debug(String.format(Locale.US, "Using group '%s' wealth tax rate: %.2f%%", group, taxPercent));
            } else {
                debug("No group found for player, using fallback wealth tax rate: " + taxPercent + "%");
            }
        }
        
        java.util.List<Object> brackets = config.getWealthTaxBrackets();
        double tax = brackets != null && !brackets.isEmpty()
                ? calculateProgressiveTax(taxableAmount, brackets, taxPercent, "wealth")
                : roundCurrency(taxableAmount * (taxPercent / 100.0D));
        return TaxReductions.apply(player.getUniqueId(), tax);
    }

    /** What the player would be charged by the next inactivity fee run, ignoring prepayments. */
    private double calculateInactivityFee(OfflinePlayer player) {
        return config.isInactivityFeeEnabled() ? inactivityFeeAmount(player) : 0.0;
    }

    private double inactivityFeeAmount(OfflinePlayer player) {
        if (economy == null) {
            return 0.0;
        }
        
        // Check exemption
        if (exemptionService != null && exemptionService.isExempt(player.getUniqueId())) {
            return 0.0;
        }

        if (isTaxAccount(player) || !isInactive(player)) {
            return 0.0;
        }
        
        double balance = economy.getBalance(player);
        if (balance <= 0) {
            return 0.0;
        }
        double fee;
        if (config.getInactivityPercentage() > 0) {
            fee = roundCurrency(balance * (config.getInactivityPercentage() / 100.0D));
        } else {
            fee = config.getInactivityFlatFee();
        }
        return fee;
    }

    /** {@code true} when the player has been offline for at least {@code inactivity-fee.days-inactive} days. */
    public boolean isInactive(OfflinePlayer player) {
        if (player.isOnline()) {
            return false;
        }
        long lastPlayed = player.getLastPlayed();
        if (lastPlayed <= 0) {
            return false;
        }
        long days = java.time.Duration.between(java.time.Instant.ofEpochMilli(lastPlayed), java.time.Instant.now()).toDays();
        return days >= config.getInactivityDays();
    }

    /** Amount the next wealth tax run would take from this player; used by warnings and placeholders. */
    public double previewWealthTax(OfflinePlayer player) {
        double tax = calculateWealthTax(player);
        return Math.max(0.0, tax - credit(player.getUniqueId(), TaxSink.WEALTH));
    }

    public String format(double amount) {
        if (config.isShortMoney()) {
            return config.formatAmount(amount);
        }
        return economy != null ? economy.format(amount) : String.format(Locale.US, "%.2f", amount);
    }

    public double calculateTransactionTax(double withdrawalAmount) {
        java.util.List<Object> brackets = config.getTransactionTaxBrackets();
        if (!brackets.isEmpty()) {
            double progressive = calculateProgressiveTax(withdrawalAmount, brackets, config.getTransactionTaxTopRate(), "transaction");
            // Amounts that fall entirely in a 0% tier stay untaxed; the minimum fee only applies once tax is due.
            return progressive <= 0 ? 0.0 : roundCurrency(Math.max(progressive, config.getTransactionTaxMinimumFee()));
        }
        double percentFee = withdrawalAmount * (config.getTransactionTaxPercent() / 100.0D);
        double tax = Math.max(percentFee, config.getTransactionTaxMinimumFee());
        return roundCurrency(tax);
    }
    
    public double calculateTransactionTaxForPlayer(Player player, double withdrawalAmount) {
        // Check exemption
        if (exemptionService != null && exemptionService.isExempt(player.getUniqueId())) {
            debug("Transaction tax skipped for " + player.getName() + " (exempt)");
            return 0.0;
        }
        
        if (!config.isGroupTaxesEnabled() || player == null) {
            return TaxReductions.apply(player.getUniqueId(), calculateTransactionTax(withdrawalAmount));
        }
        
        String group = vaultHook.getPrimaryGroup(player);
        double taxPercent = config.getTransactionTaxPercentForGroup(group);
        
        if (group != null) {
            debug(String.format(Locale.US, "Using group '%s' transaction tax rate: %.2f%%", group, taxPercent));
        } else {
            debug("No group found for player, using fallback transaction tax rate: " + taxPercent + "%");
        }
        
        double percentFee = withdrawalAmount * (taxPercent / 100.0D);
        double tax = Math.max(percentFee, config.getTransactionTaxMinimumFee());
        return TaxReductions.apply(player.getUniqueId(), roundCurrency(tax));
    }

    /**
     * Withdraw {@code amount} from the player and record, route and announce it.
     *
     * @param notify whether to tell the {@link TaxCollectionListener}; manual payments are
     *               already answered by their own command message
     * @return {@code true} when the money was collected
     */
    private boolean collect(OfflinePlayer player, double amount, TaxSink sink, boolean notify) {
        if (economy == null || amount <= 0) {
            return false;
        }
        double wallet = economy.getBalance(player);
        Map<String, Double> banks = sink == TaxSink.WEALTH ? countedBanks(player) : Map.of();
        double balance = wallet + sum(banks);
        if (amount > balance) {
            debug(String.format(Locale.US, "%s tax skipped for %s (insufficient balance).", sink.name(), player.getUniqueId()));
            return false;
        }
        if (!withdraw(player, amount, banks.isEmpty() ? amount : Math.min(amount, Math.max(0.0, wallet)), banks, sink)) {
            return false;
        }
        statsService.recordTax(sink, amount);
        if (taxHistoryRepository != null) {
            try {
                taxHistoryRepository.record(player.getUniqueId(), player.getName(), sink, amount, balance);
            } catch (Exception e) {
                logger.warning("[EzTax] Failed to record tax history: " + e.getMessage());
            }
        }
        if (trackedPlayerRepository != null) {
            try {
                trackedPlayerRepository.upsert(player.getUniqueId(), player.getName(), amount);
            } catch (Exception e) {
                logger.warning("[EzTax] Failed to update tracked player: " + e.getMessage());
            }
        }
        distributeTax(amount);
        if (offlineTaxLog != null && !player.isOnline()) {
            offlineTaxLog.record(player.getUniqueId(), sink, amount);
        }
        debug(String.format(Locale.US, "%s tax applied to %s: %.2f", sink.name(), player.getUniqueId(), amount));
        if (notify && collectionListener != null) {
            try {
                collectionListener.onCollected(player, sink, amount);
            } catch (Exception e) {
                logger.warning("[EzTax] Failed to announce " + sink.name() + " collection: " + e.getMessage());
            }
        }
        return true;
    }

    private Map<String, Double> countedBanks(OfflinePlayer player) {
        if (!config.isWealthTaxIncludeBanks() || economy == null) {
            return Map.of();
        }
        if (!economy.hasBankSupport()) {
            if (!warnedNoBanks) {
                warnedNoBanks = true;
                logger.warning("[EzTax] wealth-tax.include-banks is on, but the economy plugin has no banks.");
            }
            return Map.of();
        }
        String sinkBank = SinkDestination.fromString(config.getSinkDestination()) == SinkDestination.BANK
                ? config.getSinkTargetBank() : null;
        return bankBalances.of(economy, player, sinkBank);
    }

    /**
     * Take {@code fromWallet} from the player and the rest of {@code amount} from their banks. When any
     * part fails, what was already taken is returned, so a tax is never half collected.
     */
    private boolean withdraw(OfflinePlayer player, double amount, double fromWallet, Map<String, Double> banks, TaxSink sink) {
        return com.skyblockexp.eztax.economy.TaxedEconomy.withoutTax(() -> {
            if (fromWallet > 0) {
                EconomyResponse response = economy.withdrawPlayer(player, fromWallet);
                if (!response.transactionSuccess()) {
                    debug(String.format(Locale.US, "%s tax failed for %s (%s).", sink.name(), player.getUniqueId(), response.errorMessage));
                    return false;
                }
            }
            double remaining = roundCurrency(amount - fromWallet);
            Map<String, Double> taken = new LinkedHashMap<>();
            for (Map.Entry<String, Double> bank : banks.entrySet()) {
                if (remaining <= 0) {
                    break;
                }
                double part = Math.min(remaining, bank.getValue());
                if (!economy.bankWithdraw(bank.getKey(), part).transactionSuccess()) {
                    continue;
                }
                taken.put(bank.getKey(), part);
                remaining = roundCurrency(remaining - part);
            }
            if (remaining <= 0) {
                return true;
            }
            taken.forEach(economy::bankDeposit);
            if (fromWallet > 0) {
                economy.depositPlayer(player, fromWallet);
            }
            debug(String.format(Locale.US, "%s tax failed for %s (bank withdrawal refused).", sink.name(), player.getUniqueId()));
            return false;
        });
    }

    /**
     * Route the collected {@code amount} to the configured {@link SinkDestination}.
     *
     * <ul>
     *   <li>{@code burn}    — money is already removed; nothing extra happens.</li>
     *   <li>{@code player}  — money is deposited into the named player's account.</li>
     *   <li>{@code bank}    — money is deposited into a Vault bank.</li>
     *   <li>{@code pool}    — money is split equally among all currently online players.</li>
     *   <li>{@code command} — a console command is executed with {@code %amount%} replaced.</li>
     * </ul>
     */
    private void distributeTax(double amount) {
        if (amount <= 0 || economy == null) {
            return;
        }
        com.skyblockexp.eztax.economy.TaxedEconomy.withoutTax(() -> { distributeTaxUntaxed(amount); return null; });
    }

    private void distributeTaxUntaxed(double amount) {
        SinkDestination dest = SinkDestination.fromString(config.getSinkDestination());
        switch (dest) {
            case BURN:
                // Money is already withdrawn; nothing else to do.
                break;
            case PLAYER:
                payTaxAccount(amount);
                break;
            case BANK:
                payTaxBank(amount);
                break;
            case POOL: {
                java.util.Collection<? extends Player> online = Bukkit.getOnlinePlayers();
                if (!online.isEmpty()) {
                    double share = roundCurrency(amount / online.size());
                    for (Player p : online) {
                        economy.depositPlayer(p, share);
                    }
                    debug(String.format(Locale.US, "Tax sink POOL: distributed %.2f across %d players (%.2f each)",
                            amount, online.size(), share));
                }
                break;
            }
            case COMMAND: {
                String cmd = config.getSinkCommand();
                if (cmd != null && !cmd.isEmpty()) {
                    String formatted = cmd.replace("%amount%", String.format(Locale.US, "%.2f", amount));
                    // Payments are taxed on region threads in Folia, which may not dispatch console commands.
                    new com.skyblockexp.eztax.scheduler.PluginScheduler(config.getPlugin())
                            .runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), formatted));
                    debug(String.format(Locale.US, "Tax sink COMMAND: executed '%s'", formatted));
                }
                break;
            }
            default:
                break;
        }
    }

    private void payTaxAccount(double amount) {
        if (!taxAccount.isActive()) {
            return;
        }
        OfflinePlayer target = taxAccount.recipient();
        String name = taxAccount.name();
        // Still paid: some economies keep accounts that no player owns.
        if (config.getSinkTargetUuid() == null && !warnedUnknownAccount && !target.isOnline() && !target.hasPlayedBefore()) {
            warnedUnknownAccount = true;
            logger.warning("[EzTax] No player called '" + name + "' has joined this server. Check tax-sink.target-player.");
        }
        if (!economy.hasAccount(target)) {
            economy.createPlayerAccount(target);
        }
        EconomyResponse response = economy.depositPlayer(target, amount);
        if (response == null || !response.transactionSuccess()) {
            logger.warning(String.format(Locale.US, "[EzTax] Could not pay %.2f to the tax account %s (%s); the money was removed.",
                    amount, name, response == null ? "no response" : response.errorMessage));
            return;
        }
        debug(String.format(Locale.US, "Tax sink PLAYER: deposited %.2f to %s", amount, name));
    }

    private void payTaxBank(double amount) {
        String bank = config.getSinkTargetBank();
        EconomyResponse response = bank.isEmpty() || !economy.hasBankSupport() ? null : economy.bankDeposit(bank, amount);
        if (response == null || !response.transactionSuccess()) {
            logger.warning(String.format(Locale.US, "[EzTax] Could not pay %.2f to the tax bank '%s' (%s); the money was removed.",
                    amount, bank, response == null ? "no bank name or no bank support" : response.errorMessage));
            return;
        }
        debug(String.format(Locale.US, "Tax sink BANK: deposited %.2f to %s", amount, bank));
    }

    private double roundCurrency(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private void debug(String message) {
        if (config.isDebug()) {
            logger.info("[EzTax/debug] " + message);
        }
    }
}
