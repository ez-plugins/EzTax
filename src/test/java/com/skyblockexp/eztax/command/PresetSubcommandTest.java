package com.skyblockexp.eztax.command;

import com.skyblockexp.eztax.config.TaxPreset;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

public class PresetSubcommandTest extends AbstractEzTaxTest {

    private PlayerMock admin() {
        PlayerMock admin = server.addPlayer("admin");
        admin.setOp(true);
        return admin;
    }

    private File configFile() {
        return new File(plugin.getDataFolder(), "config.yml");
    }

    private File[] backups() {
        return plugin.getDataFolder().listFiles((dir, name) -> name.startsWith("config-backup-"));
    }

    private void editFile(String path, Object value) throws IOException {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(configFile());
        yaml.set(path, value);
        yaml.save(configFile());
    }

    @Test
    public void changesNothingWithoutConfirm() {
        admin().performCommand("tax preset hardcore");

        assertFalse(plugin.getConfig().getBoolean("wealth-tax.enabled"));
        assertEquals(0, backups().length);
    }

    @Test
    public void appliesPresetBacksUpAndKeepsOtherSettings() throws IOException {
        editFile("tax-sink.destination", "pool");
        editFile("transaction-tax.brackets.low.limit", 100.0);

        admin().performCommand("tax preset gentle confirm");

        YamlConfiguration saved = YamlConfiguration.loadConfiguration(configFile());
        assertTrue(saved.getBoolean("wealth-tax.enabled"));
        assertEquals("WEEKLY", saved.getString("wealth-tax.interval"));
        assertFalse(saved.contains("transaction-tax.brackets", true));
        assertEquals("pool", saved.getString("tax-sink.destination"), "Edits that were not reloaded yet survive");
        assertEquals(1, backups().length);
        assertEquals(100.0, YamlConfiguration.loadConfiguration(backups()[0]).getDouble("transaction-tax.brackets.low.limit"));
    }

    @Test
    public void payOnlyMatchesTheShippedDefaults() {
        YamlConfiguration shipped = YamlConfiguration.loadConfiguration(configFile());
        YamlConfiguration preset = YamlConfiguration.loadConfiguration(configFile());
        TaxPreset.PAY_ONLY.applyTo(preset);

        for (String key : shipped.getKeys(true)) {
            if (shipped.isConfigurationSection(key) || shipped.isList(key)) continue;
            Object expected = shipped.get(key);
            Object actual = preset.get(key);
            if (expected instanceof Number) {
                assertEquals(((Number) expected).doubleValue(), ((Number) actual).doubleValue(), 0.0001, key);
            } else {
                assertEquals(expected, actual, key);
            }
        }
    }

    @Test
    public void reloadReadsTheFileAndRejectsBrokenYaml() throws IOException {
        PlayerMock admin = admin();
        editFile("wealth-tax.enabled", true);
        admin.performCommand("tax reload");
        assertTrue(plugin.getConfig().getBoolean("wealth-tax.enabled"));

        Files.writeString(configFile().toPath(), "wealth-tax: [unclosed");
        admin.performCommand("tax reload");
        assertTrue(plugin.getConfig().getBoolean("wealth-tax.enabled"), "Broken file keeps current settings");
    }
}
