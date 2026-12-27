package com.skyblockexp.eztax.integration;

import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class EzEconomyPayRedirectTest extends AbstractEzTaxTest {

    private String send(Map<String, String> owners, String message) {
        var event = new PlayerCommandPreprocessEvent(server.addPlayer(), message);
        new EzEconomyPayRedirect(owners::get).onCommand(event);
        return event.getMessage();
    }

    @Test
    public void takesPayOverFromAnotherPlugin() {
        Map<String, String> owners = Map.of("pay", "Essentials", "ezeconomy:pay", "EzEconomy");

        assertEquals("/ezeconomy:pay bob 10", send(owners, "/pay bob 10"));
        assertEquals("/ezeconomy:pay bob 10", send(owners, "/PAY bob 10"));
        assertEquals("/ezeconomy:pay", send(owners, "/pay"));
        assertEquals("/payday", send(owners, "/payday"));
        assertEquals("/essentials:pay bob 10", send(owners, "/essentials:pay bob 10"));
    }

    @Test
    public void leavesPayAloneWhenEzEconomyOwnsItOrIsMissing() {
        assertEquals("/pay bob 10", send(Map.of("pay", "EzEconomy", "ezeconomy:pay", "EzEconomy"), "/pay bob 10"));
        assertEquals("/pay bob 10", send(Map.of("pay", "Essentials"), "/pay bob 10"));
    }
}
