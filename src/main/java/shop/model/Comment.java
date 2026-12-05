package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Comment(UUID id,UUID userId,UUID productId,String text,Instant createdAt){
    public Comment { text=Domain.text(text,"Comment");require(text.length()<=1000,"Comment exceeds 1000 characters"); }
}
