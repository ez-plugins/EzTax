package com.skyblockexp.eztax.feature;

import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.NotificationService;
import com.skyblockexp.eztax.service.SchedulerService;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.service.TaxSink;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Player messages, warnings, broadcasts and the schedule they hang off. */
public class NotificationTest extends AbstractEzTaxTest {

    private TaxEngine engine;
    private Economy econ;
    private TaxConfig config;
    private NotificationService notifications;

    @BeforeEach
    public void setUpNotifications() {
        plugin.getConfig().set("wealth-tax.enabled", true);
        plugin.getConfig().set("wealth-tax.threshold", 500.0);
        plugin.getConfig().set("wealth-tax.percentage", 10.0);
        plugin.getConfig().set("wealth-tax.brackets", null);
        plugin.saveConfig();
        plugin.reloadEzTax();
        reloadServices();
    }

    private void reloadServices() {
        engine = plugin.getTaxEngine();
        econ = engine.getEconomy();
        config = new TaxConfig(plugin);
        notifications = new NotificationService(plugin, config, engine);
        engine.setCollectionListener(notifications);
    }

    private void reconfigure(String path, Object value) {
        plugin.getConfig().set(path, value);
        plugin.saveConfig();
        plugin.reloadEzTax();
        reloadServices();
    }

    @Test
    public void defaultsAreSensible() {
        assertTrue(config.isNotifyPlayers());
        assertTrue(config.isWarningsEnabled());
        assertTrue(config.isWarningsOnJoin());
        assertFalse(config.isWarningsBroadcast());
        assertFalse(config.isBroadcastWealthTax());
        assertFalse(config.isBroadcastInactivityFee());
        assertEquals(List.of(3600L, 300L, 60L), config.getWarningLeadTimes());
    }

    @Test
    public void leadTimesAreSortedDeduplicatedAndValidated() {
        reconfigure("notifications.warnings.lead-times", List.of(60, 600, "soon", -5, 600, 0));
        assertEquals(List.of(600L, 60L), config.getWarningLeadTimes());
    }

    @Test
    public void taxedPlayerIsToldWhenChargedWhileOnline() {
        PlayerMock rich = server.addPlayer("note_rich");
        econ.depositPlayer(rich, 1500.0);

        engine.applyWealthTax(rich);

        String message = rich.nextMessage();
        assertNotNull(message, "the player should be told they were taxed");
        assertTrue(message.toLowerCase().contains("wealth tax"), message);
        assertTrue(message.contains("100"), "message should include the amount: " + message);
        assertNull(rich.nextMessage());
    }

    @Test
    public void playerMessageCanBeTurnedOff() {
        reconfigure("notifications.player-message", false);
        PlayerMock rich = server.addPlayer("note_quiet");
        econ.depositPlayer(rich, 1500.0);

        engine.applyWealthTax(rich);

        assertNull(rich.nextMessage());
        assertEquals(1400.0, econ.getBalance(rich), 0.001, "still charged");
    }

    @Test
    public void warningOnlyReachesPlayersWhoWillBeCharged() {
        PlayerMock rich = server.addPlayer("warn_rich");
        PlayerMock poor = server.addPlayer("warn_poor");
        econ.depositPlayer(rich, 1500.0);
        econ.depositPlayer(poor, 100.0);

        notifications.sendWarning(300);

        String message = rich.nextMessage();
        assertNotNull(message);
        assertTrue(message.contains("5m"), "should say how long is left: " + message);
        assertTrue(message.contains("100"), "should say what to expect: " + message);
        assertNull(poor.nextMessage(), "someone below the threshold owes nothing");
    }

    @Test
    public void serverWideWarningIsOptional() {
        PlayerMock poor = server.addPlayer("warn_all");
        econ.depositPlayer(poor, 100.0);

        notifications.sendWarning(60);
        assertNull(poor.nextMessage());

        reconfigure("notifications.warnings.broadcast", true);
        notifications.sendWarning(60);
        String message = poor.nextMessage();
        assertNotNull(message);
        assertTrue(message.contains("1m"), message);
    }

    @Test
    public void summaryIsBroadcastAfterARunWhenEnabled() {
        reconfigure("notifications.broadcast.wealth-tax", true);
        PlayerMock a = server.addPlayer("sum_a");
        PlayerMock b = server.addPlayer("sum_b");
        PlayerMock c = server.addPlayer("sum_c");
        econ.depositPlayer(a, 1500.0);
        econ.depositPlayer(b, 2500.0);
        econ.depositPlayer(c, 100.0);
        a.nextMessage();

        notifications.beginRun(TaxSink.WEALTH);
        engine.applyWealthTax(a);
        engine.applyWealthTax(b);
        engine.applyWealthTax(c);
        notifications.finishRun(TaxSink.WEALTH);

        // c is only a bystander: it sees the broadcast, and nothing else
        String summary = c.nextMessage();
        assertNotNull(summary);
        assertTrue(summary.contains("300"), "100 + 200 collected: " + summary);
        assertTrue(summary.contains("2"), "from 2 players: " + summary);
        assertNull(c.nextMessage());
    }

    @Test
    public void noSummaryUnlessEnabledOrAnythingWasCollected() {
        PlayerMock a = server.addPlayer("nosum_a");
        PlayerMock bystander = server.addPlayer("nosum_b");
        econ.depositPlayer(a, 1500.0);

        notifications.beginRun(TaxSink.WEALTH);
        engine.applyWealthTax(a);
        notifications.finishRun(TaxSink.WEALTH);
        assertNull(bystander.nextMessage(), "broadcast is off by default");

        reconfigure("notifications.broadcast.wealth-tax", true);
        notifications.beginRun(TaxSink.WEALTH);
        notifications.finishRun(TaxSink.WEALTH);
        assertNull(bystander.nextMessage(), "nothing collected, nothing to say");
    }

    @Test
    public void summaryRespectsMinimumTotal() {
        reconfigure("notifications.broadcast.wealth-tax", true);
        plugin.getConfig().set("notifications.broadcast.minimum-total", 1000.0);
        plugin.saveConfig();
        plugin.reloadEzTax();
        reloadServices();
        PlayerMock a = server.addPlayer("min_a");
        PlayerMock bystander = server.addPlayer("min_b");
        econ.depositPlayer(a, 1500.0);

        notifications.beginRun(TaxSink.WEALTH);
        engine.applyWealthTax(a);
        notifications.finishRun(TaxSink.WEALTH);

        assertNull(bystander.nextMessage());
    }

    // ── schedule ────────────────────────────────────────────────────────────

    @Test
    public void nextRunIsKnownAndPersisted() {
        SchedulerService scheduler = new SchedulerService(plugin, config, engine);
        assertEquals(-1L, scheduler.getSecondsUntilWealthTax(), "not scheduled before start()");

        scheduler.start();
        try {
            long expected = config.getWealthTaxInterval().getTicks() / 20L;
            long left = scheduler.getSecondsUntilWealthTax();
            assertTrue(left > expected - 5 && left <= expected, "about one interval away, was " + left);
            File state = new File(plugin.getDataFolder(), "schedule.yml");
            assertTrue(state.exists());
            assertEquals(scheduler.getNextWealthTaxMillis(),
                    YamlConfiguration.loadConfiguration(state).getLong("wealth-tax-next-run-ms"));
        } finally {
            scheduler.stop();
        }
    }

    @Test
    public void aRestartKeepsTheRemainingTimeInsteadOfStartingOver() throws Exception {
        long inTenMinutes = System.currentTimeMillis() + 600_000L;
        File state = new File(plugin.getDataFolder(), "schedule.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("wealth-tax-next-run-ms", inTenMinutes);
        yaml.save(state);

        SchedulerService scheduler = new SchedulerService(plugin, config, engine);
        scheduler.start();
        try {
            long left = scheduler.getSecondsUntilWealthTax();
            assertTrue(left > 590 && left <= 600, "should resume the stored schedule, was " + left);
        } finally {
            scheduler.stop();
        }
    }

    @Test
    public void aStoredTimeThatIsPastStartsAFreshInterval() throws Exception {
        File state = new File(plugin.getDataFolder(), "schedule.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("wealth-tax-next-run-ms", System.currentTimeMillis() - 1000L);
        yaml.save(state);

        SchedulerService scheduler = new SchedulerService(plugin, config, engine);
        scheduler.start();
        try {
            long expected = config.getWealthTaxInterval().getTicks() / 20L;
            assertTrue(scheduler.getSecondsUntilWealthTax() > expected - 5, "no catch-up run after downtime");
        } finally {
            scheduler.stop();
        }
    }

    @Test
    public void warningWindowIgnoresLeadTimesLongerThanTheInterval() {
        reconfigure("wealth-tax.interval", "HOURLY");
        SchedulerService hourly = new SchedulerService(plugin, config, engine);
        // default lead times are 3600/300/60; one hour is not shorter than the hourly interval
        assertEquals(300L, hourly.getWarningWindowSeconds());

        reconfigure("notifications.warnings.enabled", false);
        assertEquals(0L, new SchedulerService(plugin, config, engine).getWarningWindowSeconds());
    }

    @Test
    public void joiningShortlyBeforeARunGetsAReminder() throws Exception {
        long inTwoMinutes = System.currentTimeMillis() + 120_000L;
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("wealth-tax-next-run-ms", inTwoMinutes);
        yaml.save(new File(plugin.getDataFolder(), "schedule.yml"));
        SchedulerService scheduler = new SchedulerService(plugin, config, engine);
        scheduler.setNotificationService(notifications);
        scheduler.start();
        try {
            var listener = new com.skyblockexp.eztax.listener.JoinReminderListener(config, scheduler, notifications);
            PlayerMock rich = server.addPlayer("join_rich");
            PlayerMock poor = server.addPlayer("join_poor");
            econ.depositPlayer(rich, 1500.0);
            econ.depositPlayer(poor, 100.0);
            rich.nextMessage();
            poor.nextMessage();

            listener.onJoin(new org.bukkit.event.player.PlayerJoinEvent(rich, net.kyori.adventure.text.Component.empty()));
            listener.onJoin(new org.bukkit.event.player.PlayerJoinEvent(poor, net.kyori.adventure.text.Component.empty()));

            String message = rich.nextMessage();
            assertNotNull(message);
            assertTrue(message.contains("2m"), message);
            assertNull(poor.nextMessage());
        } finally {
            scheduler.stop();
        }
    }
}
