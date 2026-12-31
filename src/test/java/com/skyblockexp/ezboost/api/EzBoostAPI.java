package com.skyblockexp.ezboost.api;

import com.skyblockexp.ezboost.boost.CustomBoostEffect;

import java.util.HashMap;
import java.util.Map;

/** Test stand-in for EzBoost's static API, which keeps the first effect registered under a name. */
public class EzBoostAPI {
    public static final Map<String, CustomBoostEffect> EFFECTS = new HashMap<>();

    public static boolean registerCustomBoostEffect(CustomBoostEffect effect) {
        return EFFECTS.putIfAbsent(effect.getName(), effect) == null;
    }
}
