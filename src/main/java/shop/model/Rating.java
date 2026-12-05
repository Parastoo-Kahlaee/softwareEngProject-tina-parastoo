package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Rating(UUID userId,UUID productId,RatingValue value) { }
