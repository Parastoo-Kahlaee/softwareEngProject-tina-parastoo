package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Quantity(int value) { public Quantity { require(value > 0, "Quantity must be positive"); } }
