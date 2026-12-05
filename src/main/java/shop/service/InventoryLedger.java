package shop.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import shop.model.InventoryChange;
import shop.model.Product;

/** Records inventory events for catalog changes and completed purchases. */
final class InventoryLedger {
    private final List<InventoryChange> entries;

    InventoryLedger(List<InventoryChange> entries) {
        this.entries = entries;
    }

    void record(Product product, UUID actor, int delta, String reason) {
        entries.add(new InventoryChange(UUID.randomUUID(), product.id(), actor,
            delta, product.stock(), reason, Instant.now()));
    }
}
