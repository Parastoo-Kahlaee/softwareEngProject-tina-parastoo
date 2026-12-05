package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record RatingValue(int value) { public RatingValue { require(value >= 1 && value <= 5, "Rating must be 1..5"); } }
