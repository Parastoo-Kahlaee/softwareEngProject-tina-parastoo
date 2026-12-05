package shop.service;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import shop.model.Order;
import shop.model.OrderItem;
import shop.model.OrderStatus;
import shop.model.Payment;
import shop.model.Product;
import shop.service.OrderService.PaymentGateway;
import shop.service.OrderService.Receipt;
import static shop.model.Domain.require;
import static shop.service.InventoryLedger.requireAvailable;

/** Verifies gateway receipts and records payment outcomes for an owned order. */
final class PaymentService {
    private final PaymentGateway gateway;
    private final Function<UUID, Order> findOwnedOrder;
    private final Function<UUID, Product> findProduct;
    private final InventoryLedger inventory;
    private final List<Payment> attempts;

    PaymentService(PaymentGateway gateway, Function<UUID, Order> findOwnedOrder,
            Function<UUID, Product> findProduct, InventoryLedger inventory, List<Payment> attempts) {
        this.gateway = Objects.requireNonNull(gateway);
        this.findOwnedOrder = findOwnedOrder;
        this.findProduct = findProduct;
        this.inventory = inventory;
        this.attempts = attempts;
    }

    Payment pay(UUID orderId, boolean simulateSuccess) {
        synchronized (attempts) {
            Order order = findOwnedOrder.apply(orderId);
            requirePayable(order);

            Payment payment = new Payment(order.id(), order.total());
            attempts.add(payment);
            Receipt receipt;
            try {
                receipt = gateway.charge(payment.id(), payment.amount(), simulateSuccess);
            } catch (RuntimeException ex) {
                payment.finish(false, "");
                return payment;
            }
            String reference = receipt == null ? "" : receipt.reference();
            if (!accepts(receipt, payment)) {
                payment.finish(false, reference);
                return payment;
            }

            // Validate every line again before changing any stock.
            try {
                requirePayable(order);
            } catch (IllegalArgumentException ex) {
                payment.finish(false, reference);
                throw ex;
            }
            for (OrderItem item : order.items()) {
                Product product = findProduct.apply(item.productId());
                inventory.adjustStock(product, order.customerId(), -item.quantity().value(),
                    "Paid order " + order.id());
            }
            payment.finish(true, reference);
            order.markPaid();
            return payment;
        }
    }

    List<Payment> history(UUID orderId) {
        findOwnedOrder.apply(orderId);
        synchronized (attempts) {
            return attempts.stream().filter(payment -> payment.orderId().equals(orderId)).toList();
        }
    }

    private void requirePayable(Order order) {
        require(order.status() == OrderStatus.UNPAID, "Order already paid");
        for (OrderItem item : order.items()) {
            requireAvailable(findProduct.apply(item.productId()), item.quantity().value());
        }
    }

    private boolean accepts(Receipt receipt, Payment payment) {
        return receipt != null && receipt.verified() && receipt.amount() != null
            && receipt.amount().amount().compareTo(payment.amount().amount()) == 0
            && receipt.reference() != null && !receipt.reference().isBlank()
            && attempts.stream().noneMatch(attempt -> attempt.hasSuccessfulReference(receipt.reference()));
    }
}
