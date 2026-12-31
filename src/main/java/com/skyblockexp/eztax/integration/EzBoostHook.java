package com.skyblockexp.eztax.integration;

import com.skyblockexp.eztax.service.TaxReductions;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Registers the {@code tax_reduction} boost effect with EzBoost. A boost using it with
 * {@code amplifier: 50} halves the player's taxes while it is active.
 *
 * <p>Done by reflection because EzBoost publishes no API artifact to compile against.</p>
 */
public final class EzBoostHook {
    public static final String EFFECT = "tax_reduction";

    private EzBoostHook() {
    }

    public static void register(Plugin eztax, Plugin ezboost) {
        try {
            ClassLoader loader = ezboost.getClass().getClassLoader();
            Class<?> effectType = Class.forName("com.skyblockexp.ezboost.boost.CustomBoostEffect", true, loader);
            Class<?> api = Class.forName("com.skyblockexp.ezboost.api.EzBoostAPI", true, loader);
            Object effect = Proxy.newProxyInstance(effectType.getClassLoader(), new Class<?>[]{effectType},
                    (proxy, method, args) -> invoke(proxy, method, args));
            Method register = api.getMethod("registerCustomBoostEffect", effectType);
            if (Boolean.TRUE.equals(register.invoke(null, effect))) {
                eztax.getLogger().info("EzBoost detected: registered the '" + EFFECT + "' boost effect.");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            eztax.getLogger().warning("EzBoost integration failed to initialise: " + e);
        }
    }

    private static Object invoke(Object proxy, Method method, Object[] args) {
        switch (method.getName()) {
            case "apply":
                TaxReductions.set(((Player) args[0]).getUniqueId(), (Integer) args[1]);
                return null;
            case "remove":
                TaxReductions.clear(((Player) args[0]).getUniqueId());
                return null;
            case "getName":
                return EFFECT;
            case "getCooldownSeconds":
                return 0;
            case "equals":
                return proxy == args[0];
            case "hashCode":
                return System.identityHashCode(proxy);
            case "toString":
                return "EzTax " + EFFECT;
            default:
                return null;
        }
    }
}
