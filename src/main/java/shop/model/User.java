package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public final class User {
    private final UUID id = UUID.randomUUID();
    private final Role role;
    private String contact, name, passwordHash;
    private final Map<UUID,Address> addresses = new LinkedHashMap<>();
    private final Map<UUID,Integer> cart = new LinkedHashMap<>();
    public User(String contact,String name,String hash,Role role) { this.contact=contact; this.name=text(name,"Name"); passwordHash=hash; this.role=role; }
    public UUID id() { return id; } public Role role() { return role; }
    public String contact() { return contact; } public String name() { return name; }
    public boolean matchesHash(String hash) { return passwordHash.equals(hash); }
    public void changeHash(String hash) { passwordHash=text(hash,"Hash"); }
    public void profile(String contact,String name) {
        String checkedContact=text(contact,"Contact");
        String checkedName=text(name,"Name");
        this.contact=checkedContact; this.name=checkedName;
    }
    public List<Address> addresses() { return List.copyOf(addresses.values()); }
    public Address address(UUID id) { Address a=addresses.get(id); require(a!=null,"Address not owned/found"); return a; }
    public void saveAddress(Address a) {
        if(a.defaultAddress()) addresses.replaceAll((id,old)->old.withDefault(false));
        addresses.put(a.id(),a);
    }
    public void removeAddress(UUID id) { address(id); addresses.remove(id); }
    public Map<UUID,Integer> cart() { return Collections.unmodifiableMap(new LinkedHashMap<>(cart)); }
    public void setCartQuantity(UUID product,int quantity) { new Quantity(quantity); cart.put(product,quantity); }
    public void removeCartItem(UUID id) { require(cart.containsKey(id),"Item not in cart"); cart.remove(id); }
    public void clearCart() { cart.clear(); }
    @Override public String toString() { return id+" | "+name+" | "+contact+" | "+role; }
}
