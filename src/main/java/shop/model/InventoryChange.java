package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record InventoryChange(UUID id,UUID productId,UUID actorId,int delta,int stockAfter,String reason,Instant createdAt) { }
