package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record OrderItem(UUID productId,String name,Money unitPrice,Quantity quantity) {
    public Money subtotal(){return unitPrice.times(quantity.value());}
}
