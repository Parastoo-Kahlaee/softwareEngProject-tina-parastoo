package shop.service;

import shop.model.*;
import static shop.model.Domain.*;
import java.util.*;
import java.time.Instant;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class UserService {
    private final Shop shop;
    private final Map<String,Reset> resets=new HashMap<>();
    private record Reset(UUID userId,Instant expires) { }
    UserService(Shop shop){this.shop=shop;}
    void seedManager(){String h=hash("Admin123!");User u=new User("admin@shop.local","Manager",h,Role.MANAGER);shop.users.put(u.id(),u);encoded.put(u.id(),h);}
    private String contact(String value){
        String normalized=text(value,"Email/mobile").toLowerCase(Locale.ROOT);
        require(normalized.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || normalized.matches("\\+?[0-9]{10,15}"),"Invalid email/mobile");return normalized;
    }
    private void unique(String value,UUID except){require(shop.users.values().stream().noneMatch(u->u.contact().equals(value)&&!u.id().equals(except)),"Email/mobile already registered");}
    private static String hash(String password){
        require(password!=null && password.length()>=8,"Password must contain at least 8 characters");
        byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt)+":"+derive(password,salt);
    }
    private static String derive(String password,byte[] salt){
        PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,120000,256);
        try{return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());}
        catch(GeneralSecurityException e){throw new IllegalStateException("Password hashing unavailable",e);}
        finally{spec.clearPassword();}
    }
    private boolean validPassword(User u,String password){
        // The encoded hash is not exposed by the model. Compare using a verification token.
        return shopPasswordMatches(u,password);
    }
    private final Map<UUID,String> encoded = new HashMap<>();
    private boolean shopPasswordMatches(User u,String password){
        String stored=encoded.get(u.id());
        require(stored!=null,"Credentials not found");
        String[] parts=stored.split(":");
        String candidate=parts[0]+":"+derive(password,Base64.getDecoder().decode(parts[0]));
        return MessageDigest.isEqual(stored.getBytes(java.nio.charset.StandardCharsets.UTF_8),candidate.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    public User register(String contact,String name,String password){
        String c=contact(contact);unique(c,null);String h=hash(password);User u=new User(c,name,h,Role.CUSTOMER);
        shop.users.put(u.id(),u);encoded.put(u.id(),h);return u;
    }
    public User login(String contact,String password){
        String c=contact(contact);text(password,"Password");
        User u=shop.users.values().stream().filter(x->x.contact().equals(c)).findFirst().orElseThrow(()->new IllegalArgumentException("Invalid credentials"));
        require(validPassword(u,password),"Invalid credentials");shop.currentUser=u.id();return u;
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
        String h=hash(password);shop.users.get(r.userId()).changeHash(h);encoded.put(r.userId(),h);resets.remove(token);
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
