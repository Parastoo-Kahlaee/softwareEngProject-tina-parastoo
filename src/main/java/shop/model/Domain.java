package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Shared validation helpers for domain invariants. */
public final class Domain {
    private Domain() { }
    public static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
    public static String text(String value, String name) {
        require(value != null && !value.isBlank(), name + " is required");
        return value.trim();
    }
}
