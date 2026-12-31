package com.skyblockexp.eztax.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TaxConfig {
    private final JavaPlugin plugin;

    private boolean debug;
    
    // Group-based taxes
    private boolean groupTaxesEnabled;
    private double groupTaxesFallbackRate;
    private Map<String, GroupTaxRates> groupTaxRates;

    private boolean transactionTaxEnabled;
    private boolean transactionTaxApplyOnDeposit;
    private boolean transactionTaxApplyOnWithdraw;
    private double transactionTaxPercent;
    private double transactionTaxMinimumFee;
    private java.util.List<String> transactionChatCommands;
    private boolean transactionTaxCaptureCommands;

    private boolean wealthTaxEnabled;
    private double wealthTaxThreshold;
    private double wealthTaxPercent;
    private TaxInterval wealthTaxInterval;
    private java.util.List<WealthBracket> wealthTaxBrackets;
    private java.util.List<WealthBracket> transactionTaxBrackets = new java.util.ArrayList<>();
    private double transactionTaxTopRate;

    private boolean inactivityFeeEnabled;
    private int inactivityDays;
    private double inactivityFlatFee;
    private double inactivityPercentage;

    private boolean deathFeeEnabled;
    private double deathFeePercent;
    private double deathFeeMaxLoss;
    private List<String> deathFeeDisabledWorlds;

    private boolean treasuryEnabled;

    // Notifications
    private boolean notifyPlayers;
    private boolean warningsEnabled;
    private boolean warningsBroadcast;
    private boolean warningsOnJoin;
    private List<Long> warningLeadTimes = Collections.emptyList();
    private boolean broadcastWealthTax;
    private boolean broadcastInactivityFee;
    private double broadcastMinimumTotal;

    // Sink destination
    private String sinkDestination;
    private String sinkTargetPlayer;
    private java.util.UUID sinkTargetUuid;
    private String sinkCommand;

    // Storage configuration
    private String storageType; // yml | mysql
    private String storageFile; // filename for YML provider

    // MySQL specific
    private String mysqlHost;
    private int mysqlPort;
    private String mysqlDatabase;
    private String mysqlUser;
    private String mysqlPassword;
    private String mysqlTable;

    public TaxConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();
        this.debug = config.getBoolean("debug", false);
        
        // Load group-based taxes
        this.groupTaxesEnabled = config.getBoolean("group-taxes.enabled", false);
        // Use a sentinel default so callers can fall back to global tax percents when not set
        this.groupTaxesFallbackRate = config.getDouble("group-taxes.fallback-rate", -1.0);
        this.groupTaxRates = new HashMap<>();
        
        ConfigurationSection groupsSection = config.getConfigurationSection("group-taxes.groups");
        if (groupsSection != null) {
            for (String groupName : groupsSection.getKeys(false)) {
                double transactionTax = groupsSection.getDouble(groupName + ".transaction-tax", -1.0);
                double wealthTax = groupsSection.getDouble(groupName + ".wealth-tax", -1.0);
                groupTaxRates.put(groupName.toLowerCase(), new GroupTaxRates(transactionTax, wealthTax));
            }
        }

        this.transactionTaxEnabled = config.getBoolean("transaction-tax.enabled", true);
        this.transactionTaxApplyOnDeposit = config.getBoolean("transaction-tax.apply-on-deposit", false);
        this.transactionTaxApplyOnWithdraw = config.getBoolean("transaction-tax.apply-on-withdraw", true);
        this.transactionTaxPercent = config.getDouble("transaction-tax.percentage", 0.0D);
        this.transactionTaxMinimumFee = config.getDouble("transaction-tax.minimum-fee", 0.0D);
        this.transactionChatCommands = config.getStringList("transaction-tax.commands");
        if (this.transactionChatCommands == null || this.transactionChatCommands.isEmpty()) {
            this.transactionChatCommands = java.util.List.of("pay");
        }
        this.transactionTaxCaptureCommands = config.getBoolean("transaction-tax.capture-commands", false);

        this.wealthTaxEnabled = config.getBoolean("wealth-tax.enabled", false);
        this.wealthTaxThreshold = config.getDouble("wealth-tax.threshold", 0.0D);
        this.wealthTaxPercent = config.getDouble("wealth-tax.percentage", 0.0D);
        this.wealthTaxIncludeBanks = config.getBoolean("wealth-tax.include-banks", false);
        this.wealthTaxInterval = TaxInterval.fromString(config.getString("wealth-tax.interval", "DAILY"));
        ParsedBrackets wealth = parseBrackets(config, "wealth-tax.brackets");
        this.wealthTaxBrackets = wealth.brackets;
        if (wealth.topRate != null) {
            // Tier-list format: the last tier is open-ended and applies above the highest threshold.
            this.wealthTaxPercent = wealth.topRate;
        }
        ParsedBrackets txn = parseBrackets(config, "transaction-tax.brackets");
        this.transactionTaxBrackets = txn.brackets;
        if (txn.topRate != null) {
            this.transactionTaxPercent = txn.topRate; // single open-ended tier behaves like a flat rate
        }
        this.transactionTaxTopRate = this.transactionTaxPercent;

        if (config.getBoolean("wealth-tax.enabled", false) && wealthTaxBrackets.isEmpty() && wealthTaxPercent <= 0) {
            plugin.getLogger().warning("Wealth tax is enabled but has no valid brackets and 'wealth-tax.percentage' is 0: nothing will be collected.");
        }
        if (this.transactionTaxEnabled && this.transactionTaxPercent <= 0 && this.transactionTaxMinimumFee <= 0 && transactionTaxBrackets.isEmpty()) {
            plugin.getLogger().warning("Transaction tax is enabled but 'percentage' and 'minimum-fee' are 0: nothing will be collected.");
        }

        this.inactivityFeeEnabled = config.getBoolean("inactivity-fee.enabled", false);
        this.inactivityDays = config.getInt("inactivity-fee.days-inactive", 30);
        this.inactivityFlatFee = config.getDouble("inactivity-fee.flat-fee", 0.0D);
        this.inactivityPercentage = config.getDouble("inactivity-fee.percentage", 0.0D);

        this.deathFeeEnabled = config.getBoolean("death-fee.enabled", false);
        this.deathFeePercent = config.getDouble("death-fee.percentage", 0.0D);
        this.deathFeeMaxLoss = config.getDouble("death-fee.max-loss", 0.0D);
        this.deathFeeDisabledWorlds = config.getStringList("death-fee.disabled-worlds");
        if (this.deathFeeDisabledWorlds == null) {
            this.deathFeeDisabledWorlds = Collections.emptyList();
        }

        this.treasuryEnabled = config.getBoolean("server-treasury.enabled", true);
        this.shortMoney = "short".equalsIgnoreCase(config.getString("money-format.style", "economy"));
        this.moneySymbol = config.getString("money-format.symbol", "");

        this.notifyPlayers = config.getBoolean("notifications.player-message", true);
        this.offlineSummaryEnabled = config.getBoolean("notifications.offline-summary", true);
        this.alertSeconds = Math.max(1, config.getInt("notifications.alerts.seconds", 5));
        java.util.Set<String> displays = new java.util.LinkedHashSet<>();
        for (String display : config.getStringList("notifications.alerts.displays")) {
            String name = display.trim().toLowerCase(java.util.Locale.ROOT).replace("_", "").replace("-", "");
            if (name.equals("bossbar") || name.equals("title") || name.equals("actionbar")) {
                displays.add(name);
            } else {
                plugin.getLogger().warning("Unknown alert display '" + display + "'. Use bossbar, title or actionbar.");
            }
        }
        this.alertDisplays = java.util.Collections.unmodifiableSet(displays);
        if (!displays.isEmpty() && plugin.getServer().getPluginManager().getPlugin("EzCountdown") == null) {
            plugin.getLogger().warning("notifications.alerts.displays needs the EzCountdown plugin, which is not installed.");
        }
        this.warningsEnabled = config.getBoolean("notifications.warnings.enabled", true);
        this.warningsBroadcast = config.getBoolean("notifications.warnings.broadcast", false);
        this.warningsOnJoin = config.getBoolean("notifications.warnings.on-join", true);
        this.warningLeadTimes = parseLeadTimes(config.getList("notifications.warnings.lead-times"));
        this.broadcastWealthTax = config.getBoolean("notifications.broadcast.wealth-tax", false);
        this.broadcastInactivityFee = config.getBoolean("notifications.broadcast.inactivity-fee", false);
        this.broadcastMinimumTotal = Math.max(0.0D, config.getDouble("notifications.broadcast.minimum-total", 0.0D));

        // Sink destination
        // The destination is assigned last, so a concurrent payment never sees it without its target.
        this.sinkTargetPlayer = config.getString("tax-sink.target-player", "");
        this.sinkTargetUuid = parseTargetUuid(config);
        this.sinkTargetBank = config.getString("tax-sink.target-bank", "").trim();
        this.sinkDestination = config.getString("tax-sink.destination", "burn").toLowerCase();
        this.sinkCommand = config.getString("tax-sink.command", "");

        // Storage configuration
        this.storageType = config.getString("storage.type", "yml").toLowerCase();
        this.storageFile = config.getString("storage.file", "stats.yml");
        this.mysqlHost = config.getString("storage.mysql.host", "localhost");
        this.mysqlPort = config.getInt("storage.mysql.port", 3306);
        this.mysqlDatabase = config.getString("storage.mysql.database", "eztax");
        this.mysqlUser = config.getString("storage.mysql.user", "root");
        this.mysqlPassword = config.getString("storage.mysql.password", "");
        this.mysqlTable = config.getString("storage.mysql.table", "eztax_stats");
    }
    
    /** The UUID stored for {@code tax-sink.target-player}, or {@code null} when it belongs to another name. */
    private java.util.UUID parseTargetUuid(FileConfiguration config) {
        String uuid = config.getString("tax-sink.target-uuid", "");
        if (uuid.isEmpty() || !config.getString("tax-sink.target-uuid-name", "").equalsIgnoreCase(sinkTargetPlayer)) {
            return null;
        }
        try {
            return java.util.UUID.fromString(uuid);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Ignoring invalid 'tax-sink.target-uuid': " + uuid);
            return null;
        }
    }

    public JavaPlugin getPlugin() {
        return plugin;
    }

    public boolean isDebug() {
        return debug;
    }
    
    public boolean isGroupTaxesEnabled() {
        return groupTaxesEnabled;
    }
    
    public double getGroupTaxesFallbackRate() {
        return groupTaxesFallbackRate;
    }
    
    public GroupTaxRates getGroupTaxRates(String group) {
        if (group == null) {
            return null;
        }
        return groupTaxRates.get(group.toLowerCase());
    }
    
    public double getTransactionTaxPercentForGroup(String group) {
        if (!groupTaxesEnabled || group == null) {
            return transactionTaxPercent;
        }
        GroupTaxRates rates = getGroupTaxRates(group);
        if (rates != null && rates.transactionTax >= 0) {
            return rates.transactionTax;
        }
        // If a group fallback is explicitly configured and non-negative, use it; otherwise use the global transaction percent
        return groupTaxesFallbackRate >= 0 ? groupTaxesFallbackRate : transactionTaxPercent;
    }
    
    public double getWealthTaxPercentForGroup(String group) {
        if (!groupTaxesEnabled || group == null) {
            return wealthTaxPercent;
        }
        GroupTaxRates rates = getGroupTaxRates(group);
        if (rates != null && rates.wealthTax >= 0) {
            return rates.wealthTax;
        }
        return groupTaxesFallbackRate >= 0 ? groupTaxesFallbackRate : wealthTaxPercent;
    }

    public boolean isTransactionTaxEnabled() {
        return transactionTaxEnabled;
    }

    public boolean isTransactionTaxApplyOnDeposit() {
        return transactionTaxApplyOnDeposit;
    }

    public boolean isTransactionTaxApplyOnWithdraw() {
        return transactionTaxApplyOnWithdraw;
    }

    public double getTransactionTaxPercent() {
        return transactionTaxPercent;
    }

    public double getTransactionTaxMinimumFee() {
        return transactionTaxMinimumFee;
    }

    /**
     * Commands to intercept from chat for applying transaction tax. These are command names without leading '/'.
     */
    public java.util.List<String> getTransactionChatCommands() {
        return new java.util.ArrayList<>(transactionChatCommands);
    }

    /**
     * If true, EzTax will intercept commands (chat) listed in `transaction-tax.commands`
     * and apply transaction tax there instead of registering the taxed Vault economy wrapper.
     */
    public boolean isTransactionTaxCaptureCommands() {
        return transactionTaxCaptureCommands;
    }

    public boolean isWealthTaxEnabled() {
        return wealthTaxEnabled;
    }

    public double getWealthTaxThreshold() {
        return wealthTaxThreshold;
    }

    public double getWealthTaxPercent() {
        return wealthTaxPercent;
    }

    public TaxInterval getWealthTaxInterval() {
        return wealthTaxInterval;
    }

    /**
     * Returns wealth tax brackets. Each bracket defines an upper limit and the percent
     * applied to amounts within that bracket. If empty, flat percent is used.
     */
    public java.util.List<Object> getWealthTaxBrackets() {
        return new java.util.ArrayList<>(wealthTaxBrackets);
    }

    /** Progressive transaction tax brackets (empty = flat {@code percentage}). */
    public java.util.List<Object> getTransactionTaxBrackets() {
        return new java.util.ArrayList<>(transactionTaxBrackets);
    }

    /** Rate applied above the highest transaction bracket. */
    public double getTransactionTaxTopRate() {
        return transactionTaxTopRate;
    }

    private static final class ParsedBrackets {
        final java.util.List<WealthBracket> brackets = new java.util.ArrayList<>();
        Double topRate; // only set for the tier-list format
    }

    /**
     * Parses brackets in either supported format:
     * <ul>
     *   <li>map: {@code name: {limit: <upper bound>, percent: <rate>}}</li>
     *   <li>list: {@code - {threshold: <lower bound>, rate: <rate>}}; the last tier is open-ended</li>
     * </ul>
     * Both are normalised to upper-limit brackets.
     */
    private ParsedBrackets parseBrackets(FileConfiguration config, String path) {
        ParsedBrackets out = new ParsedBrackets();
        if (config.isList(path)) {
            java.util.List<double[]> tiers = new java.util.ArrayList<>();
            for (Map<?, ?> m : config.getMapList(path)) {
                Object t = m.get("threshold");
                Object r = m.containsKey("rate") ? m.get("rate") : m.get("percent");
                if (!(t instanceof Number) || !(r instanceof Number)
                        || ((Number) t).doubleValue() < 0 || ((Number) r).doubleValue() < 0) {
                    plugin.getLogger().warning("Ignoring invalid entry in '" + path + "': " + m + " (needs numeric 'threshold' and 'rate').");
                    continue;
                }
                tiers.add(new double[] {((Number) t).doubleValue(), ((Number) r).doubleValue()});
            }
            if (tiers.isEmpty()) {
                return out;
            }
            tiers.sort((x, y) -> Double.compare(x[0], y[0]));
            if (tiers.get(0)[0] > 0) {
                out.brackets.add(new WealthBracket(tiers.get(0)[0], 0.0));
            }
            for (int i = 0; i < tiers.size() - 1; i++) {
                if (tiers.get(i + 1)[0] > tiers.get(i)[0]) {
                    out.brackets.add(new WealthBracket(tiers.get(i + 1)[0], tiers.get(i)[1]));
                }
            }
            out.topRate = tiers.get(tiers.size() - 1)[1];
            return out;
        }
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection b = section.getConfigurationSection(key);
                if (b == null) continue;
                double limit = b.getDouble("limit", -1.0);
                double percent = b.getDouble("percent", -1.0);
                if (limit >= 0 && percent >= 0) {
                    out.brackets.add(new WealthBracket(limit, percent));
                }
            }
            out.brackets.sort((x, y) -> Double.compare(x.limit, y.limit));
        }
        return out;
    }

    public boolean isInactivityFeeEnabled() {
        return inactivityFeeEnabled;
    }

    public int getInactivityDays() {
        return inactivityDays;
    }

    public double getInactivityFlatFee() {
        return inactivityFlatFee;
    }

    public double getInactivityPercentage() {
        return inactivityPercentage;
    }

    public boolean isDeathFeeEnabled() {
        return deathFeeEnabled;
    }

    public double getDeathFeePercent() {
        return deathFeePercent;
    }

    public double getDeathFeeMaxLoss() {
        return deathFeeMaxLoss;
    }

    public List<String> getDeathFeeDisabledWorlds() {
        return deathFeeDisabledWorlds;
    }

    public boolean isTreasuryEnabled() {
        return treasuryEnabled;
    }

    /** Tell a player in chat when a tax or fee was taken from them while they are online. */
    public boolean isNotifyPlayers() {
        return notifyPlayers;
    }

    public boolean isWarningsEnabled() {
        return warningsEnabled;
    }

    /** Also announce the upcoming wealth tax to the whole server, without amounts. */
    public boolean isWarningsBroadcast() {
        return warningsBroadcast;
    }

    /** Remind players who log in shortly before a wealth tax run. */
    public boolean isWarningsOnJoin() {
        return warningsOnJoin;
    }

    /** Seconds before the wealth tax run at which to warn, longest first. Never empty or non-positive. */
    public List<Long> getWarningLeadTimes() {
        return warningLeadTimes;
    }

    public boolean isBroadcastWealthTax() {
        return broadcastWealthTax;
    }

    public boolean isBroadcastInactivityFee() {
        return broadcastInactivityFee;
    }

    /** A run summary is only broadcast when it collected at least this much. */
    public double getBroadcastMinimumTotal() {
        return broadcastMinimumTotal;
    }

    private List<Long> parseLeadTimes(List<?> raw) {
        List<Long> out = new java.util.ArrayList<>();
        if (raw == null) {
            out.add(3600L);
            out.add(300L);
            out.add(60L);
        } else {
            for (Object o : raw) {
                if (o instanceof Number && ((Number) o).longValue() > 0) {
                    long seconds = ((Number) o).longValue();
                    if (!out.contains(seconds)) {
                        out.add(seconds);
                    }
                } else {
                    plugin.getLogger().warning("Ignoring invalid entry in 'notifications.warnings.lead-times': " + o + " (needs a positive number of seconds).");
                }
            }
        }
        out.sort(java.util.Collections.reverseOrder());
        return Collections.unmodifiableList(out);
    }

    // --- storage getters ---
    public String getStorageType() {
        return storageType == null ? "yml" : storageType;
    }

    public String getStorageFile() {
        return storageFile == null || storageFile.isEmpty() ? "stats.yml" : storageFile;
    }

    public String getMysqlHost() { return mysqlHost; }
    public int getMysqlPort() { return mysqlPort; }
    public String getMysqlDatabase() { return mysqlDatabase; }
    public String getMysqlUser() { return mysqlUser; }
    public String getMysqlPassword() { return mysqlPassword; }
    public String getMysqlTable() { return mysqlTable; }

    public String getSinkDestination() { return sinkDestination; }
    public String getSinkTargetPlayer() { return sinkTargetPlayer; }
    public java.util.UUID getSinkTargetUuid() { return sinkTargetUuid; }
    public String getSinkCommand() { return sinkCommand; }

    public static class GroupTaxRates {
        private final double transactionTax;
        private final double wealthTax;
        
        public GroupTaxRates(double transactionTax, double wealthTax) {
            this.transactionTax = transactionTax;
            this.wealthTax = wealthTax;
        }
        
        public double getTransactionTax() {
            return transactionTax;
        }
        
        public double getWealthTax() {
            return wealthTax;
        }
    }
    public static class WealthBracket {
        private final double limit;
        private final double percent;

        public WealthBracket(double limit, double percent) {
            this.limit = limit;
            this.percent = percent;
        }

        public double getLimit() {
            return limit;
        }

        public double getPercent() {
            return percent;
        }
    }

    private volatile boolean offlineSummaryEnabled = true;

    public boolean isOfflineSummaryEnabled() {
        return offlineSummaryEnabled;
    }

    private volatile java.util.Set<String> alertDisplays = java.util.Set.of();
    private volatile int alertSeconds = 5;

    public java.util.Set<String> getAlertDisplays() {
        return alertDisplays;
    }

    public int getAlertSeconds() {
        return alertSeconds;
    }

    private volatile boolean wealthTaxIncludeBanks;
    private volatile String sinkTargetBank = "";

    public boolean isWealthTaxIncludeBanks() {
        return wealthTaxIncludeBanks;
    }

    public String getSinkTargetBank() {
        return sinkTargetBank;
    }

    private volatile boolean shortMoney;
    private volatile String moneySymbol = "";

    /** {@code true} for {@code money-format.style: short}: EzTax writes 1.25K instead of asking the economy. */
    public boolean isShortMoney() {
        return shortMoney;
    }

    /** An amount for screens that show a bare number: {@code 1250.00}, or {@code $1.25K} in the short style. */
    public String formatAmount(double amount) {
        return shortMoney
                ? moneySymbol + com.skyblockexp.eztax.util.MoneyFormat.compact(amount)
                : String.format(java.util.Locale.US, "%.2f", amount);
    }
}
