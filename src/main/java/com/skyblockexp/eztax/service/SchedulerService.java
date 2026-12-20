package com.skyblockexp.eztax.service;

import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.config.TaxInterval;
import com.skyblockexp.eztax.scheduler.PluginScheduler;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class SchedulerService {
    private static final String WEALTH_KEY = "wealth-tax-next-run-ms";
    private static final String INACTIVITY_KEY = "inactivity-fee-next-run-ms";
    /** How often the warning check runs, in ticks (5 seconds). */
    private static final long WARNING_CHECK_TICKS = 100L;

    private final JavaPlugin plugin;
    private final TaxConfig config;
    private final TaxEngine taxEngine;
    private final PluginScheduler scheduler;
    private final File stateFile;

    private Runnable wealthTaskCancel;
    private Runnable inactivityTaskCancel;
    private Runnable warningTaskCancel;

    private NotificationService notifications;
    private volatile long nextWealthTaxMillis;
    private volatile long nextInactivityFeeMillis;
    /** Warning lead times (seconds) already announced for the current wealth tax cycle. */
    private final Set<Long> warnedLeadTimes = ConcurrentHashMap.newKeySet();

    public SchedulerService(JavaPlugin plugin, TaxConfig config, TaxEngine taxEngine) {
        this.plugin = plugin;
        this.config = config;
        this.taxEngine = taxEngine;
        this.scheduler = new PluginScheduler(plugin);
        this.stateFile = new File(plugin.getDataFolder(), "schedule.yml");
    }

    public void setNotificationService(NotificationService notifications) {
        this.notifications = notifications;
    }

    public void start() {
        scheduleWealthTax();
        scheduleInactivityFee();
        scheduleWarnings();
    }

    public void stop() {
        cancelTask(wealthTaskCancel);
        wealthTaskCancel = null;
        cancelTask(inactivityTaskCancel);
        inactivityTaskCancel = null;
        cancelTask(warningTaskCancel);
        warningTaskCancel = null;
    }

    public void reload() {
        stop();
        start();
    }

    /** Epoch milliseconds of the next scheduled wealth tax run, or {@code 0} when it is not scheduled. */
    public long getNextWealthTaxMillis() {
        return nextWealthTaxMillis;
    }

    /** Epoch milliseconds of the next scheduled inactivity fee run, or {@code 0} when it is not scheduled. */
    public long getNextInactivityFeeMillis() {
        return nextInactivityFeeMillis;
    }

    /** Seconds until the next wealth tax run, or {@code -1} when it is not scheduled. */
    public long getSecondsUntilWealthTax() {
        return secondsUntil(nextWealthTaxMillis);
    }

    /** Seconds until the next inactivity fee run, or {@code -1} when it is not scheduled. */
    public long getSecondsUntilInactivityFee() {
        return secondsUntil(nextInactivityFeeMillis);
    }

    /**
     * How long before a wealth tax run the first warning goes out, in seconds; {@code 0} when
     * warnings are off. Players who log in inside this window get a reminder.
     */
    public long getWarningWindowSeconds() {
        List<Long> leads = effectiveLeadTimes();
        return leads.isEmpty() ? 0L : leads.get(0);
    }

    private static long secondsUntil(long millis) {
        if (millis <= 0) {
            return -1L;
        }
        return Math.max(0L, (millis - System.currentTimeMillis() + 999L) / 1000L);
    }

    private void scheduleWealthTax() {
        nextWealthTaxMillis = 0L;
        if (!config.isWealthTaxEnabled()) {
            return;
        }
        TaxInterval interval = config.getWealthTaxInterval();
        long periodMillis = interval.getTicks() * 50L;
        long delayMillis = restoreDelay(WEALTH_KEY, periodMillis);
        nextWealthTaxMillis = System.currentTimeMillis() + delayMillis;
        saveNextRun(WEALTH_KEY, nextWealthTaxMillis);
        resetWarnings();
        wealthTaskCancel = scheduler.runAsyncTimer(() -> {
            nextWealthTaxMillis = System.currentTimeMillis() + periodMillis;
            saveNextRun(WEALTH_KEY, nextWealthTaxMillis);
            warnedLeadTimes.clear();
            try {
                runWealthTaxAsync();
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Wealth tax run failed; skipping this cycle.", ex);
            }
        }, Math.max(1L, delayMillis / 50L), interval.getTicks());
    }

    private void scheduleInactivityFee() {
        nextInactivityFeeMillis = 0L;
        if (!config.isInactivityFeeEnabled()) {
            return;
        }
        long dailyTicks = TaxInterval.DAILY.getTicks();
        long periodMillis = dailyTicks * 50L;
        long delayMillis = restoreDelay(INACTIVITY_KEY, periodMillis);
        nextInactivityFeeMillis = System.currentTimeMillis() + delayMillis;
        saveNextRun(INACTIVITY_KEY, nextInactivityFeeMillis);
        inactivityTaskCancel = scheduler.runAsyncTimer(() -> {
            nextInactivityFeeMillis = System.currentTimeMillis() + periodMillis;
            saveNextRun(INACTIVITY_KEY, nextInactivityFeeMillis);
            try {
                runInactivityFeeAsync();
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Inactivity fee run failed; skipping this cycle.", ex);
            }
        }, Math.max(1L, delayMillis / 50L), dailyTicks);
    }

    private void scheduleWarnings() {
        if (notifications == null || nextWealthTaxMillis <= 0 || effectiveLeadTimes().isEmpty()) {
            return;
        }
        warningTaskCancel = scheduler.runAsyncTimer(() -> {
            try {
                checkWarnings();
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Wealth tax warning check failed.", ex);
            }
        }, WARNING_CHECK_TICKS, WARNING_CHECK_TICKS);
    }

    /** Lead times that are enabled and shorter than the interval between runs. */
    private List<Long> effectiveLeadTimes() {
        if (!config.isWealthTaxEnabled() || !config.isWarningsEnabled()) {
            return java.util.Collections.emptyList();
        }
        long intervalSeconds = config.getWealthTaxInterval().getTicks() / 20L;
        return config.getWarningLeadTimes().stream().filter(lead -> lead < intervalSeconds).toList();
    }

    /** After a restart, do not announce warning times that had already passed before it. */
    private void resetWarnings() {
        warnedLeadTimes.clear();
        long remaining = nextWealthTaxMillis - System.currentTimeMillis();
        for (long lead : effectiveLeadTimes()) {
            if (remaining <= lead * 1000L) {
                warnedLeadTimes.add(lead);
            }
        }
    }

    private void checkWarnings() {
        long remaining = nextWealthTaxMillis - System.currentTimeMillis();
        if (notifications == null || remaining <= 0) {
            return;
        }
        Long soonest = null;
        for (long lead : effectiveLeadTimes()) {
            if (remaining <= lead * 1000L && warnedLeadTimes.add(lead) && (soonest == null || lead < soonest)) {
                soonest = lead;
            }
        }
        if (soonest != null) {
            long secondsLeft = Math.max(1L, remaining / 1000L);
            scheduler.runSync(() -> notifications.sendWarning(secondsLeft));
        }
    }

    /**
     * Delay until the next run: what is left of the stored schedule, so a restart or reload does
     * not push the run back, or one full period when nothing usable is stored.
     */
    private long restoreDelay(String key, long periodMillis) {
        long stored = 0L;
        synchronized (stateFile) {
            if (stateFile.exists()) {
                stored = YamlConfiguration.loadConfiguration(stateFile).getLong(key, 0L);
            }
        }
        long remaining = stored - System.currentTimeMillis();
        return remaining > 0 && remaining <= periodMillis ? remaining : periodMillis;
    }

    private void saveNextRun(String key, long millis) {
        synchronized (stateFile) {
            YamlConfiguration yaml = stateFile.exists() ? YamlConfiguration.loadConfiguration(stateFile) : new YamlConfiguration();
            yaml.set(key, millis);
            try {
                plugin.getDataFolder().mkdirs();
                yaml.save(stateFile);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Failed to save schedule.yml", e);
            }
        }
    }

    private void runWealthTaxAsync() {
        if (notifications != null) {
            notifications.beginRun(TaxSink.WEALTH);
        }
        List<OfflinePlayer> players = Arrays.asList(Bukkit.getOfflinePlayers());
        for (OfflinePlayer player : players) {
            if (player == null || !player.hasPlayedBefore()) {
                continue;
            }
            UUID uuid = player.getUniqueId();
            scheduler.runSync(() -> {
                OfflinePlayer syncPlayer = Bukkit.getOfflinePlayer(uuid);
                taxEngine.applyWealthTax(syncPlayer);
            });
        }
        // Queued after every player above, so it sees the finished totals.
        scheduler.runSync(() -> {
            if (notifications != null) {
                notifications.finishRun(TaxSink.WEALTH);
            }
        });
    }

    private void runInactivityFeeAsync() {
        if (notifications != null) {
            notifications.beginRun(TaxSink.INACTIVITY);
        }
        List<OfflinePlayer> players = Arrays.asList(Bukkit.getOfflinePlayers());
        int inactiveDays = config.getInactivityDays();
        Instant now = Instant.now();
        for (OfflinePlayer player : players) {
            if (player == null || !player.hasPlayedBefore()) {
                continue;
            }
            long lastPlayed = player.getLastPlayed();
            if (lastPlayed <= 0) {
                continue;
            }
            long days = Duration.between(Instant.ofEpochMilli(lastPlayed), now).toDays();
            if (days < inactiveDays) {
                continue;
            }
            UUID uuid = player.getUniqueId();
            scheduler.runSync(() -> {
                OfflinePlayer syncPlayer = Bukkit.getOfflinePlayer(uuid);
                taxEngine.applyInactivityFee(syncPlayer);
            });
        }
        scheduler.runSync(() -> {
            if (notifications != null) {
                notifications.finishRun(TaxSink.INACTIVITY);
            }
        });
    }

    private void cancelTask(Runnable cancel) {
        if (cancel != null) {
            cancel.run();
        }
    }
}
