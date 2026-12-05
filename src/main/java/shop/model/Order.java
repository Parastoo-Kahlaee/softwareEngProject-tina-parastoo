package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public final class Order {
    private final UUID id=UUID.randomUUID(), customerId;
    private final List<OrderItem> items;
    private final Address shippingAddress;
    private final Money total;
    private final Instant createdAt=Instant.now();
    private OrderStatus status=OrderStatus.UNPAID;
    public Order(UUID customerId,List<OrderItem> items,Address address){
        require(!items.isEmpty(),"Empty order"); this.customerId=customerId;this.items=List.copyOf(items);
        shippingAddress=Objects.requireNonNull(address); Money sum=Money.of("0");
        for(OrderItem item:items)sum=sum.add(item.subtotal());total=sum;
    }
    public UUID id(){return id;} public UUID customerId(){return customerId;} public List<OrderItem> items(){return items;}
    public Address shippingAddress(){return shippingAddress;} public Money total(){return total;}
    public Instant createdAt(){return createdAt;} public OrderStatus status(){return status;}
    public void markPaid(){require(status==OrderStatus.UNPAID,"Already paid");status=OrderStatus.PAID;}
    @Override public String toString(){return id+" | "+status+" | "+total;}
}
