package shop.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import shop.model.InventoryChange;
import shop.model.Product;
import shop.model.Quantity;
import static shop.model.Domain.require;

/** Applies and records stock changes for catalog management and completed purchases. */
final class InventoryLedger {
    private final List<InventoryChange> entries = new ArrayList<>();

    static void requireAvailable(Product product, int quantity) {
        new Quantity(quantity);
        require(product.active(), "Product inactive");
        require(quantity <= product.stock(), "Insufficient stock: " + product.name());
    }

    void recordInitialStock(Product product, UUID actor) {
        if (product.stock() > 0) {
            record(product, actor, product.stock(), "Initial stock");
        }
    }

    void adjustStock(Product product, UUID actor, int delta, String reason) {
        product.changeStock(delta);
        record(product, actor, delta, reason);
    }

    List<InventoryChange> history() {
        return List.copyOf(entries);
    }

    private void record(Product product, UUID actor, int delta, String reason) {
        entries.add(new InventoryChange(UUID.randomUUID(), product.id(), actor,
            delta, product.stock(), reason, Instant.now()));
    }
}
