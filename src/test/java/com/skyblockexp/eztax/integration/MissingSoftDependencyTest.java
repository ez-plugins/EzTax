package com.skyblockexp.eztax.integration;

import com.skyblockexp.eztax.EzTaxPlugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * EzTax must enable when the optional plugins are not installed.
 *
 * <p>Runs in its own Surefire execution (see pom.xml) with the Vault, EzEconomy and EzSeasons APIs
 * removed from the classpath, so it must not use any of them.</p>
 */
public class MissingSoftDependencyTest {

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    public void enablesInStandbyWithoutOptionalPlugins() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("net.milkbowl.vault.economy.Economy"),
                "This test only means something without Vault on the classpath");
        var server = MockBukkit.mock();
        List<String> log = new ArrayList<>();
        Logger.getLogger("").addHandler(new Handler() {
            @Override public void publish(LogRecord record) { log.add(String.valueOf(record.getMessage())); }
            @Override public void flush() {}
            @Override public void close() {}
        });

        EzTaxPlugin plugin = MockBukkit.load(EzTaxPlugin.class);

        assertTrue(plugin.isEnabled());
        assertTrue(log.stream().anyMatch(line -> line.contains("standby")), "should say it is in standby: " + log);
        assertTrue(log.stream().noneMatch(line -> line.contains("NoClassDefFoundError")), log.toString());
        assertDoesNotThrow(() -> server.addPlayer("admin").performCommand("eztax help"));
        assertDoesNotThrow(plugin::reloadEzTax);
    }
}
