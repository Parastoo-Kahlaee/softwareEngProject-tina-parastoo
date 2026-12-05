package shop.service;

import shop.model.*;
import static shop.model.Domain.*;
import java.util.*;
import java.time.Instant;

public final class UserService {
    private final Shop shop;
    private final PasswordHasher passwordHasher;
    private final Map<UUID, String> encoded = new HashMap<>();
    private final Map<String,Reset> resets=new HashMap<>();
    private record Reset(UUID userId,Instant expires) { }

    UserService(Shop shop, PasswordHasher passwordHasher) {
        this.shop = shop;
        this.passwordHasher = passwordHasher;
    }

    void seedManager() {
        createAccount("admin@shop.local", "Manager", "Admin123!", Role.MANAGER);
    }
    private String contact(String value){
        String normalized=text(value,"Email/mobile").toLowerCase(Locale.ROOT);
        require(normalized.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || normalized.matches("\\+?[0-9]{10,15}"),"Invalid email/mobile");return normalized;
    }
    private void unique(String value,UUID except){require(shop.users.values().stream().noneMatch(u->u.contact().equals(value)&&!u.id().equals(except)),"Email/mobile already registered");}

    private User createAccount(String contact, String name, String password, Role role) {
        String hash = encodePassword(password);
        User user = new User(contact, name, hash, role);
        shop.users.put(user.id(), user);
        encoded.put(user.id(), hash);
        return user;
    }

    private String encodePassword(String password) {
        require(password != null && password.length() >= 8, "Password must contain at least 8 characters");
        return passwordHasher.hash(password);
    }

    public User register(String contact, String name, String password) {
        String normalized = contact(contact);
        unique(normalized, null);
        return createAccount(normalized, name, password, Role.CUSTOMER);
    }
    public User login(String contact,String password){
        String c=contact(contact);text(password,"Password");
        User u=shop.users.values().stream().filter(x->x.contact().equals(c)).findFirst().orElseThrow(()->new IllegalArgumentException("Invalid credentials"));
        String hash = encoded.get(u.id());
        require(hash != null, "Credentials not found");
        require(passwordHasher.matches(password, hash), "Invalid credentials");
        shop.currentUser = u.id();
        return u;
    }
    public void logout(){shop.currentUser=null;}
    public User profile(){return shop.current();}
    public void updateProfile(String contact,String name){User u=shop.current();String c=contact(contact);unique(c,u.id());u.profile(c,name);}
    /** Local mail/SMS simulator: token is printed by CLI, not delivered externally. */
    public String requestReset(String contact){
        String c=contact(contact);User u=shop.users.values().stream().filter(x->x.contact().equals(c)).findFirst().orElseThrow(()->new IllegalArgumentException("Account not found"));
        resets.entrySet().removeIf(e->e.getValue().userId().equals(u.id()));
        String token=UUID.randomUUID().toString();resets.put(token,new Reset(u.id(),Instant.now().plusSeconds(600)));return token;
    }
    public void resetPassword(String token,String password){
        Reset r=resets.get(token);require(r!=null && r.expires().isAfter(Instant.now()),"Invalid/expired token");
        String hash = encodePassword(password);
        shop.users.get(r.userId()).changeHash(hash);
        encoded.put(r.userId(), hash);
        resets.remove(token);
        if(r.userId().equals(shop.currentUser))logout();
    }
    public List<Address> addresses(){return shop.current().addresses();}
    public Address saveAddress(UUID id,String recipient,String phone,String country,String city,String street,String postal,String title,boolean defaultAddress){
        User u=shop.current();if(id!=null)u.address(id);
        Address a=new Address(id==null?UUID.randomUUID():id,recipient,phone,country,city,street,postal,title,defaultAddress);u.saveAddress(a);return a;
    }
    public void deleteAddress(UUID id){shop.current().removeAddress(id);}
    public List<User> allUsers(){shop.manager();return List.copyOf(shop.users.values());}
}
