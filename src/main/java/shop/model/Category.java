package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Category(UUID id, String name, boolean active) {
    public Category { Objects.requireNonNull(id); name=text(name,"Category name"); }
}
