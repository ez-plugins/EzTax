package com.skyblockexp.eztax.command;

import com.skyblockexp.eztax.command.autocomplete.AccountComplete;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AccountSubcommandTest extends AbstractEzTaxTest {

    private PlayerMock admin() {
        PlayerMock admin = server.addPlayer("admin");
        admin.setOp(true);
        return admin;
    }

    private File configFile() {
        return new File(plugin.getDataFolder(), "config.yml");
    }

    private YamlConfiguration saved() {
        return YamlConfiguration.loadConfiguration(configFile());
    }

    private void editFile(String path, Object value) throws IOException {
        YamlConfiguration yaml = saved();
        yaml.set(path, value);
        yaml.save(configFile());
    }

    private static String messages(PlayerMock player) {
        List<String> all = new ArrayList<>();
        for (String message = player.nextMessage(); message != null; message = player.nextMessage()) {
            all.add(message.replaceAll("§.", ""));
        }
        return String.join("\n", all);
    }

    @Test
    public void needsPermission() {
        PlayerMock player = server.addPlayer("player");

        player.performCommand("tax account set player");

        assertEquals("burn", saved().getString("tax-sink.destination"));
        assertEquals(List.of(), new AccountComplete().complete(player, new String[] {"account", ""}));
    }

    @Test
    public void setStoresTheNameAsPlayedWithItsUuid() {
        PlayerMock bank = server.addPlayer("Bank");
        PlayerMock admin = admin();

        admin.performCommand("tax account set bank");

        assertEquals("player", saved().getString("tax-sink.destination"));
        assertEquals("Bank", saved().getString("tax-sink.target-player"));
        assertEquals(bank.getUniqueId().toString(), saved().getString("tax-sink.target-uuid"));
        assertEquals("Bank", saved().getString("tax-sink.target-uuid-name"));
        assertTrue(plugin.getTaxEngine().isTaxAccount(bank), "applies without a reload");
        assertTrue(messages(admin).contains("now paid to Bank"));
    }

    @Test
    public void setAcceptsAnOfflinePlayerWhoJoinedBefore() {
        PlayerMock bank = server.addPlayer("bank");
        bank.disconnect();

        admin().performCommand("tax account set bank");

        assertEquals(bank.getUniqueId().toString(), saved().getString("tax-sink.target-uuid"));
    }

    @Test
    public void setRejectsANameThatNeverJoined() {
        PlayerMock admin = admin();

        admin.performCommand("tax account set Nobody");

        assertEquals("burn", saved().getString("tax-sink.destination"));
        assertTrue(messages(admin).contains("No player called Nobody"));
    }

    @Test
    public void setSaysWhenItReplacesAnotherDestination() {
        plugin.getConfig().set("tax-sink.destination", "pool");
        plugin.saveConfig();
        plugin.reloadEzTax();
        PlayerMock admin = admin();

        admin.performCommand("tax account set admin");

        assertTrue(messages(admin).contains("replaces the pool"));
    }

    @Test
    public void disableBurnsAgainAndKeepsTheName() {
        PlayerMock admin = admin();
        admin.performCommand("tax account set admin");
        messages(admin);

        admin.performCommand("tax account disable");

        assertEquals("burn", saved().getString("tax-sink.destination"));
        assertEquals("admin", saved().getString("tax-sink.target-player"));
        assertFalse(plugin.getTaxEngine().isTaxAccount(admin));
    }

    @Test
    public void disableLeavesOtherDestinationsAlone() {
        plugin.getConfig().set("tax-sink.destination", "command");
        plugin.saveConfig();
        plugin.reloadEzTax();
        PlayerMock admin = admin();

        admin.performCommand("tax account disable");

        assertEquals("command", saved().getString("tax-sink.destination"));
        assertTrue(messages(admin).contains("Tax destination: command"));
    }

    @Test
    public void otherFileEditsAreNeitherLostNorApplied() throws IOException {
        editFile("wealth-tax.enabled", true);
        PlayerMock admin = admin();

        admin.performCommand("tax account set admin");

        assertTrue(saved().getBoolean("wealth-tax.enabled"));
        assertFalse(plugin.getConfig().getBoolean("wealth-tax.enabled"));
    }

    @Test
    public void keepsCommentsAndRefusesABrokenFile() throws IOException {
        PlayerMock admin = admin();
        admin.performCommand("tax account set admin");
        assertTrue(Files.readString(configFile().toPath()).contains("# Where collected tax money is routed"));
        messages(admin);

        Files.writeString(configFile().toPath(), "tax-sink: [unclosed");
        admin.performCommand("tax account disable");

        assertEquals("tax-sink: [unclosed", Files.readString(configFile().toPath()));
        assertTrue(messages(admin).contains("could not be read"));
    }

    @Test
    public void showsStatusAndCompletes() {
        PlayerMock admin = admin();
        admin.performCommand("tax account");
        assertTrue(messages(admin).contains("No tax account is active"));
        admin.performCommand("tax account set admin");
        messages(admin);

        admin.performCommand("tax account");

        assertTrue(messages(admin).contains("paid to admin"));
        AccountComplete complete = new AccountComplete();
        assertEquals(List.of("disable"), complete.complete(admin, new String[] {"account", "d"}));
        assertEquals(List.of("admin"), complete.complete(admin, new String[] {"account", "set", "a"}));
    }
}
