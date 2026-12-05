package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Address(UUID id, String recipient, String phone, String country, String city,
                      String street, String postalCode, String title, boolean defaultAddress) {
    public Address {
        Objects.requireNonNull(id); recipient=text(recipient,"Recipient"); phone=text(phone,"Phone");
        require(phone.matches("\\+?[0-9]{7,15}"), "Invalid phone");
        country=text(country,"Country"); city=text(city,"City"); street=text(street,"Street");
        postalCode=text(postalCode,"Postal code"); title=text(title,"Title");
    }
    public Address withDefault(boolean value) { return new Address(id,recipient,phone,country,city,street,postalCode,title,value); }
}
