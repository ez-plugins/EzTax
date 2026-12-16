package com.skyblockexp.eztax.service;

import com.skyblockexp.eztax.test.AbstractEzTaxTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

/** Folia runs regions in parallel, so shared state is used from several threads at once. */
public class FoliaThreadSafetyTest extends AbstractEzTaxTest {

    @Test
    public void exemptions_surviveConcurrentChanges() throws Exception {
        ExemptionService service = plugin.getExemptionService();
        int before = service.getExemptCount();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                tasks.add(pool.submit(() -> {
                    UUID id = UUID.randomUUID();
                    service.addExemption(id);
                    assertTrue(service.isExempt(id));
                    service.getExemptPlayers();
                }));
            }
            for (Future<?> task : tasks) task.get();
        } finally {
            pool.shutdownNow();
        }
        assertEquals(before + 200, service.getExemptCount());
    }
}
