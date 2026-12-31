package com.skyblockexp.eztax.integration;

import com.skyblockexp.ezcountdown.api.EzCountdownApi;
import com.skyblockexp.ezcountdown.api.model.Notification;
import com.skyblockexp.ezcountdown.display.DisplayType;
import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class EzCountdownAlertsTest extends AbstractEzTaxTest {
    private final List<Notification> sent = new ArrayList<>();
    private final List<Collection<?>> receivers = new ArrayList<>();

    @Override
    protected void onBeforePluginLoad() {
        var countdown = MockBukkit.createMockPlugin("EzCountdown");
        EzCountdownApi api = (EzCountdownApi) Proxy.newProxyInstance(EzCountdownApi.class.getClassLoader(),
                new Class<?>[]{EzCountdownApi.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendNotification")) {
                        sent.add((Notification) args[0]);
                        receivers.add((Collection<?>) args[1]);
                        return Optional.of("id");
                    }
                    return null;
                });
        server.getServicesManager().register(EzCountdownApi.class, api, countdown, ServicePriority.Normal);
    }

    private PlayerMock taxOneRichPlayer() {
        enableAllTaxes();
        PlayerMock player = server.addPlayer("rich");
        server.getServicesManager().getRegistration(Economy.class).getProvider().depositPlayer(player, 1_000_000);
        plugin.getTaxEngine().applyWealthTax(player);
        server.getScheduler().performTicks(2);
        return player;
    }

    @Test
    public void collectionIsShownOnTheConfiguredDisplaysToThatPlayer() {
        plugin.getConfig().set("notifications.alerts.displays", List.of("boss_bar", "title"));
        plugin.getConfig().set("notifications.alerts.seconds", 7);

        Player player = taxOneRichPlayer();

        assertEquals(1, sent.size());
        assertEquals(7, sent.get(0).getDurationSeconds());
        String text = sent.get(0).getFormatMessage();
        assertTrue(text.contains("Wealth tax") && text.contains("&") && !text.contains("\u00a7"), text);
        // EzCountdown parses the text with MiniMessage.
        assertDoesNotThrow(() -> net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().deserialize(text));
        assertEquals(java.util.EnumSet.of(DisplayType.BOSS_BAR, DisplayType.TITLE), sent.get(0).getDisplayTypes());
        assertEquals(List.of(player), List.copyOf(receivers.get(0)));
    }

    @Test
    public void nothingIsShownByDefault() {
        taxOneRichPlayer();

        assertTrue(sent.isEmpty());
    }
}
