package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Money(BigDecimal amount) {
    public Money { Objects.requireNonNull(amount); require(amount.signum() >= 0, "Negative amount"); amount = amount.stripTrailingZeros(); }
    public static Money of(String value) { return new Money(new BigDecimal(value)); }
    public Money add(Money other) { return new Money(amount.add(other.amount)); }
    public Money times(int count) { require(count >= 0, "Negative count"); return new Money(amount.multiply(BigDecimal.valueOf(count))); }
    @Override public String toString() { return amount.toPlainString() + " TOMAN"; }
}
