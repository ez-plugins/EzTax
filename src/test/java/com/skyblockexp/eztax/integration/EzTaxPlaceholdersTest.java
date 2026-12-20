package com.skyblockexp.eztax.integration;

import com.skyblockexp.eztax.config.TaxConfig;
import com.skyblockexp.eztax.service.SchedulerService;
import com.skyblockexp.eztax.service.StatsService;
import com.skyblockexp.eztax.service.TaxEngine;
import com.skyblockexp.eztax.service.TaxSink;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.*;

/** Resolves the %eztax_...% placeholders directly; PlaceholderAPI itself is not running in tests. */
public class EzTaxPlaceholdersTest extends AbstractEzTaxTest {

    private TaxEngine engine;
    private Economy econ;
    private SchedulerService scheduler;
    private StatsService stats;
    private EzTaxPlaceholders placeholders;

    @BeforeEach
    public void setUpPlaceholders() {
        plugin.getConfig().set("wealth-tax.enabled", true);
        plugin.getConfig().set("wealth-tax.threshold", 0.0);
        plugin.getConfig().set("wealth-tax.percentage", 10.0);
        plugin.getConfig().set("wealth-tax.brackets", null);
        plugin.saveConfig();
        plugin.reloadEzTax();
        engine = plugin.getTaxEngine();
        econ = engine.getEconomy();
        TaxConfig config = new TaxConfig(plugin);
        scheduler = new SchedulerService(plugin, config, engine);
        stats = new StatsService(plugin, config);
        placeholders = new EzTaxPlaceholders(plugin, engine, scheduler, stats, plugin.getExemptionService());
    }

    @Test
    public void identifiesItselfAsEztax() {
        assertEquals("eztax", placeholders.getIdentifier());
        assertTrue(placeholders.persist());
        assertFalse(placeholders.getAuthor().isEmpty());
        assertEquals(plugin.getDescription().getVersion(), placeholders.getVersion());
    }

    @Test
    public void amountsDueForThePlayer() {
        PlayerMock player = server.addPlayer("ph_player");
        econ.depositPlayer(player, 1000.0);

        assertEquals("100.00", placeholders.onRequest(player, "wealth_due"));
        assertEquals("100.00", placeholders.onRequest(player, "tax_due"));
        assertEquals("0.00", placeholders.onRequest(player, "fines_due"));
        assertEquals(engine.format(100.0), placeholders.onRequest(player, "wealth_due_formatted"));
        assertEquals(engine.format(0.0), placeholders.onRequest(player, "fines_due_formatted"));
    }

    @Test
    public void dueAmountFallsAfterPayingInAdvance() {
        PlayerMock player = server.addPlayer("ph_paid");
        econ.depositPlayer(player, 1000.0);
        assertTrue(engine.payTax(player.getUniqueId(), 60.0));

        // balance is 940 after paying: 10% = 94, minus the 60 already paid
        assertEquals("34.00", placeholders.onRequest(player, "wealth_due"));
    }

    @Test
    public void placeholdersAreCaseInsensitive() {
        PlayerMock player = server.addPlayer("ph_case");
        econ.depositPlayer(player, 1000.0);

        assertEquals("100.00", placeholders.onRequest(player, "WEALTH_DUE"));
    }

    @Test
    public void exemptFlag() {
        PlayerMock player = server.addPlayer("ph_exempt");
        assertEquals("false", placeholders.onRequest(player, "exempt"));

        plugin.getExemptionService().addExemption(player.getUniqueId());

        assertEquals("true", placeholders.onRequest(player, "exempt"));
    }

    @Test
    public void countdownsAreDashesAndMinusOneUntilScheduled() {
        assertEquals("-", placeholders.onRequest(null, "next_wealth"));
        assertEquals("-1", placeholders.onRequest(null, "next_wealth_seconds"));
        assertEquals("-1", placeholders.onRequest(null, "next_inactivity_seconds"));
    }

    @Test
    public void countdownsOnceScheduled() {
        scheduler.start();
        try {
            long seconds = Long.parseLong(placeholders.onRequest(null, "next_wealth_seconds"));
            assertTrue(seconds > 0);
            String text = placeholders.onRequest(null, "next_wealth");
            assertTrue(text.matches("\\d+[dhms]( \\d+[dhms])?"), text);
        } finally {
            scheduler.stop();
        }
    }

    @Test
    public void serverTotals() {
        stats.recordTax(TaxSink.WEALTH, 125.5);

        assertEquals("125.50", placeholders.onRequest(null, "total_collected"));
        assertEquals("125.50", placeholders.onRequest(null, "daily_collected"));
        assertEquals("125.50", placeholders.onRequest(null, "weekly_collected"));
        assertEquals(engine.format(125.5), placeholders.onRequest(null, "total_collected_formatted"));
    }

    @Test
    public void playerPlaceholdersWithoutAPlayerAreEmpty() {
        assertEquals("", placeholders.onRequest(null, "wealth_due"));
        assertEquals("false", placeholders.onRequest(null, "exempt"));
    }

    @Test
    public void unknownPlaceholdersReturnNullSoPlaceholderApiLeavesThemAlone() {
        PlayerMock player = server.addPlayer("ph_unknown");
        assertNull(placeholders.onRequest(player, "nonsense"));
        assertNull(placeholders.onRequest(player, "exempt_formatted"));
        assertNull(placeholders.onRequest(player, "next_wealth_formatted"));
    }
}
