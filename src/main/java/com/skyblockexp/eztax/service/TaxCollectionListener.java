package com.skyblockexp.eztax.service;

import org.bukkit.OfflinePlayer;

/**
 * Told by {@link TaxEngine} whenever a scheduled or manually triggered collection succeeds,
 * so notifications and run summaries stay out of the tax maths.
 */
public interface TaxCollectionListener {
    /**
     * @param player the player the money was taken from
     * @param sink   which tax or fee it was
     * @param amount the amount actually withdrawn
     */
    void onCollected(OfflinePlayer player, TaxSink sink, double amount);
}
