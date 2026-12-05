package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public final class Payment {
    private final UUID id=UUID.randomUUID(),orderId;
    private final Money amount;
    private PaymentStatus status=PaymentStatus.PENDING;
    private String reference="";
    public Payment(UUID orderId,Money amount){this.orderId=orderId;this.amount=amount;}
    public UUID id(){return id;} public UUID orderId(){return orderId;} public Money amount(){return amount;}
    public PaymentStatus status(){return status;}
    public boolean hasSuccessfulReference(String candidate) {
        return status == PaymentStatus.SUCCESS && Objects.equals(reference, candidate);
    }
    public void finish(boolean success,String reference){require(status==PaymentStatus.PENDING,"Payment already processed");this.reference=reference;status=success?PaymentStatus.SUCCESS:PaymentStatus.FAILED;}
    @Override public String toString(){return id+" | "+orderId+" | "+status+" | "+amount;}
}
