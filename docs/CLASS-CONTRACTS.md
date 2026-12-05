# قرارداد کلاس‌ها

تعریف دقیق فیلدها، امضای متدها و اعتبارسنجی‌ها مطابق سورس تحویلی است. قواعد بین‌کلاسی در DESIGN و نگاشت سناریوها در TRACEABILITY آمده‌اند.

## `Main`

مسیر: `src/main/java/shop/Main.java`

```java
package shop;

import shop.cli.ShopCli;
import shop.service.Shop;

public final class Main {
    private Main(){ }
    public static void main(String[] args){new ShopCli(new Shop(),System.in,System.out).run();}
}

```

## `ShopCli`

مسیر: `src/main/java/shop/cli/ShopCli.java`

```java
package shop.cli;

import shop.model.*;
import shop.service.*;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Presentation only: reads input, invokes services, formats output. */
public final class ShopCli {
    private final Shop shop;
    private final Scanner input;
    private final PrintStream out;
    public ShopCli(Shop shop,InputStream input,PrintStream out){this.shop=shop;this.input=new Scanner(input,StandardCharsets.UTF_8);this.out=out;}
    public void run(){
        out.println("Online shop | all prices in TOMAN | demo gateway | 0 to exit");
        while(true){
            menu();
            try{String command=ask("Command");if(command.equals("0"))return;execute(command);}
            catch(NoSuchElementException ex){out.println("Input closed.");return;}
            catch(IllegalArgumentException ex){out.println("ERROR: "+ex.getMessage());}
        }
    }
    private void menu(){out.println("""
        1 Register       2 Login           3 Logout          4 Reset password
        5 Profile        6 Edit profile    7 Addresses       8 Products
        9 Product detail 10 Search         11 Filter         12 Sort
        13 Categories    14 Category items 15 Add to cart    16 Cart
        17 Change count  18 Remove item    19 Clear cart     20 Checkout
        21 Checkout/address selection      22 Order total   23 Pay (simulated success)
        24 Pay (simulated failure)/history  25 Payment history
        26 My orders     27 Order detail   28 Inventory      29 Change stock
        30 Comment       31 Rate           32 Read comments  33 Create product
        34 Edit product  35 Disable product 36 Manage orders 0 Exit
        """);}
    private String ask(String prompt){out.print(prompt+": ");return input.nextLine().trim();}
    private int number(String prompt){return Integer.parseInt(ask(prompt));}
    private UUID id(String prompt){return UUID.fromString(ask(prompt));}
    private boolean yes(String prompt){String v=ask(prompt+" [y/n]");if(v.equalsIgnoreCase("y"))return true;if(v.equalsIgnoreCase("n"))return false;throw new IllegalArgumentException("Enter y or n");}
    private String secret(String prompt){Console console=System.console();if(console!=null){char[] chars=console.readPassword("%s: ",prompt);if(chars==null)throw new NoSuchElementException();String value=new String(chars);Arrays.fill(chars,'\0');return value;}out.println("Warning: password input is visible in this terminal.");return ask(prompt);}
    private void list(Collection<?> values){if(values.isEmpty())out.println("No results.");else values.forEach(out::println);}
    private void execute(String c){
        UserService users=shop.usersService;ProductService products=shop.productsService;OrderService orders=shop.ordersService;
        switch(c){
            case "1" -> out.println(users.register(ask("Email/mobile"),ask("Full name"),secret("Password (8+ chars)")));
            case "2" -> out.println(users.login(ask("Email/mobile"),secret("Password")));
            case "3" -> {users.logout();out.println("Logged out.");}
            case "4" -> reset();
            case "5" -> out.println(users.profile());
            case "6" -> {users.updateProfile(ask("New email/mobile"),ask("Full name"));out.println("Profile updated.");}
            case "7" -> addresses();
            case "8" -> list(products.search(ProductService.Filter.all()));
            case "9" -> productDetail(id("Product UUID"));
            case "10" -> list(products.search(new ProductService.Filter(ask("Search"),null,null,null,null,null,false,Sort.NEWEST)));
            case "11" -> filter();
            case "12" -> {out.println(Arrays.toString(Sort.values()));list(products.search(new ProductService.Filter("",null,null,null,null,null,false,Sort.valueOf(ask("Sort name")))));}
            case "13" -> list(products.categories());
            case "14" -> list(products.search(new ProductService.Filter("",id("Category UUID"),null,null,null,null,false,Sort.NEWEST)));
            case "15" -> {orders.add(id("Product UUID"),number("Quantity"));showCart();}
            case "16" -> showCart();
            case "17" -> {orders.changeQuantity(id("Product UUID"),number("New quantity"));showCart();}
            case "18" -> {orders.remove(id("Product UUID"));showCart();}
            case "19" -> {orders.clear();showCart();}
            case "20", "21" -> {showCart();list(users.addresses());showOrder(orders.checkout(id("Shipping address UUID")));}
            case "22" -> out.println(orders.details(id("Order UUID")).total());
            case "23" -> out.println(orders.pay(id("Order UUID"),true));
            case "24" -> {UUID order=id("Order UUID");out.println(orders.pay(order,false));list(orders.payments(order));}
            case "25" -> list(orders.payments(id("Order UUID")));
            case "26" -> list(orders.orders());
            case "27" -> showOrder(orders.details(id("Order UUID")));
            case "28" -> {list(products.inventory());if(yes("Show inventory audit"))list(products.inventoryHistory());}
            case "29" -> {products.changeStock(id("Product UUID"),number("Delta (+/-)"),ask("Reason"));out.println("Stock updated.");}
            case "30" -> {products.comment(id("Product UUID"),ask("Comment"));out.println("Comment saved.");}
            case "31" -> {products.rate(id("Product UUID"),number("Rating 1..5"));out.println("Rating saved.");}
            case "32" -> list(products.comments(id("Product UUID")));
            case "33" -> editProduct(false);
            case "34" -> editProduct(true);
            case "35" -> {products.deactivate(id("Product UUID"));out.println("Deactivated.");}
            case "36" -> {String status=ask("Status UNPAID/PAID or empty for all");list(orders.allOrders(status.isEmpty()?null:OrderStatus.valueOf(status)));String value=ask("Order UUID for details or empty");if(!value.isEmpty())showOrder(orders.managerDetails(UUID.fromString(value)));}
            default -> out.println("Unknown command.");
        }
    }
    private void reset(){String operation=ask("1 request token / 2 use token");if(operation.equals("1"))out.println("LOCAL SMS/EMAIL SIMULATOR token: "+shop.usersService.requestReset(ask("Email/mobile")));else if(operation.equals("2")){shop.usersService.resetPassword(ask("Token"),secret("New password"));out.println("Password reset.");}else throw new IllegalArgumentException("Unknown operation");}
    private void addresses(){
        list(shop.usersService.addresses());String action=ask("add/edit/delete/list");
        if(action.equals("list"))return;
        if(action.equals("delete")){shop.usersService.deleteAddress(id("Address UUID"));return;}
        if(!action.equals("add")&&!action.equals("edit"))throw new IllegalArgumentException("Unknown action");
        UUID addressId=action.equals("edit")?id("Address UUID"):null;
        out.println(shop.usersService.saveAddress(addressId,ask("Recipient"),ask("Phone"),ask("Country"),ask("City"),ask("Street"),ask("Postal code"),ask("Title"),yes("Default address")));
    }
    private void productDetail(UUID id){Product p=shop.productsService.details(id);out.println(p);out.println("Description: "+p.description()+"\nBrand: "+p.brand()+"\nImages (comma-separated URLs): "+p.image()+"\nCategory: "+p.category().name()+"\nAverage rating: "+shop.productsService.average(id));list(shop.productsService.comments(id));}
    private void showCart(){var cart=shop.ordersService.cart();list(cart.items());out.println("Total: "+cart.total());}
    private void showOrder(Order o){out.println(o);list(o.items());out.println("Shipping snapshot: "+o.shippingAddress());out.println("Created: "+o.createdAt());}
    private void filter(){
        String query=ask("Query (optional)");String category=ask("Category UUID (optional)");String min=ask("Min price (optional)");String max=ask("Max price (optional)");String brand=ask("Brand (optional)");String rating=ask("Min rating 1..5 (optional)");boolean inStock=yes("In stock only");
        list(shop.productsService.search(new ProductService.Filter(query,category.isEmpty()?null:UUID.fromString(category),min.isEmpty()?null:Money.of(min),max.isEmpty()?null:Money.of(max),brand,rating.isEmpty()?null:Integer.valueOf(rating),inStock,Sort.NEWEST)));
    }
    private void editProduct(boolean edit){
        // Authorize before collecting manager input.
        shop.productsService.inventory();UUID product=edit?id("Product UUID"):null;
        String name=ask("Name"),description=ask("Description"),brand=ask("Brand"),image=ask("Image URLs (comma separated)");Money price=Money.of(ask("Price in TOMAN"));
        list(shop.productsService.categories());UUID category=id("Category UUID");
        if(edit){shop.productsService.update(product,name,description,brand,image,price,category);out.println("Updated. Use command 29 for audited stock changes.");}
        else out.println(shop.productsService.create(name,description,brand,image,price,number("Initial stock"),category));
    }
}

```

## `Address`

مسیر: `src/main/java/shop/model/Address.java`

```java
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

```

## `Category`

مسیر: `src/main/java/shop/model/Category.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Category(UUID id, String name, boolean active) {
    public Category { Objects.requireNonNull(id); name=text(name,"Category name"); }
}

```

## `Comment`

مسیر: `src/main/java/shop/model/Comment.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Comment(UUID id,UUID userId,UUID productId,String text,Instant createdAt){
    public Comment { text=Domain.text(text,"Comment");require(text.length()<=1000,"Comment exceeds 1000 characters"); }
}

```

## `Domain`

مسیر: `src/main/java/shop/model/Domain.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/** Shared validation helpers for domain invariants. */
public final class Domain {
    private Domain() { }
    public static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
    public static String text(String value, String name) {
        require(value != null && !value.isBlank(), name + " is required");
        return value.trim();
    }
}

```

## `InventoryChange`

مسیر: `src/main/java/shop/model/InventoryChange.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record InventoryChange(UUID id,UUID productId,UUID actorId,int delta,int stockAfter,String reason,Instant createdAt) { }

```

## `Money`

مسیر: `src/main/java/shop/model/Money.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Money(BigDecimal amount) {
    public Money { Objects.requireNonNull(amount); require(amount.signum() >= 0, "Negative amount"); amount = amount.stripTrailingZeros(); }
    public static Money of(String value) { return new Money(new BigDecimal(value)); }
    public Money add(Money other) { return new Money(amount.add(other.amount)); }
    public Money times(int count) { require(count >= 0, "Negative count"); return new Money(amount.multiply(BigDecimal.valueOf(count))); }
    @Override public String toString() { return amount.toPlainString() + " TOMAN"; }
}

```

## `Order`

مسیر: `src/main/java/shop/model/Order.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public final class Order {
    private final UUID id=UUID.randomUUID(), customerId;
    private final List<OrderItem> items;
    private final Address shippingAddress;
    private final Money total;
    private final Instant createdAt=Instant.now();
    private OrderStatus status=OrderStatus.UNPAID;
    public Order(UUID customerId,List<OrderItem> items,Address address){
        require(!items.isEmpty(),"Empty order"); this.customerId=customerId;this.items=List.copyOf(items);
        shippingAddress=Objects.requireNonNull(address); Money sum=Money.of("0");
        for(OrderItem item:items)sum=sum.add(item.subtotal());total=sum;
    }
    public UUID id(){return id;} public UUID customerId(){return customerId;} public List<OrderItem> items(){return items;}
    public Address shippingAddress(){return shippingAddress;} public Money total(){return total;}
    public Instant createdAt(){return createdAt;} public OrderStatus status(){return status;}
    public void markPaid(){require(status==OrderStatus.UNPAID,"Already paid");status=OrderStatus.PAID;}
    @Override public String toString(){return id+" | "+status+" | "+total;}
}

```

## `OrderItem`

مسیر: `src/main/java/shop/model/OrderItem.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record OrderItem(UUID productId,String name,Money unitPrice,Quantity quantity) {
    public Money subtotal(){return unitPrice.times(quantity.value());}
}

```

## `OrderStatus`

مسیر: `src/main/java/shop/model/OrderStatus.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public enum OrderStatus { UNPAID, PAID }

```

## `Payment`

مسیر: `src/main/java/shop/model/Payment.java`

```java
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
    public void finish(boolean success,String reference){require(status==PaymentStatus.PENDING,"Payment already processed");this.reference=reference;status=success?PaymentStatus.SUCCESS:PaymentStatus.FAILED;}
    @Override public String toString(){return id+" | "+orderId+" | "+status+" | "+amount;}
}

```

## `PaymentStatus`

مسیر: `src/main/java/shop/model/PaymentStatus.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public enum PaymentStatus { PENDING, SUCCESS, FAILED }

```

## `Product`

مسیر: `src/main/java/shop/model/Product.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public final class Product {
    private final UUID id=UUID.randomUUID();
    private final Instant createdAt=Instant.now();
    private String name,description,brand,image;
    private Money price;
    private Category category;
    private int stock;
    private boolean active=true;
    public Product(String name,String description,String brand,String image,Money price,int stock,Category category) {
        update(name,description,brand,image,price,category); require(stock>=0,"Negative stock"); this.stock=stock;
    }
    public void update(String name,String description,String brand,String image,Money price,Category category) {
        String checkedName=text(name,"Product name");
        String checkedBrand=text(brand,"Brand");
        Objects.requireNonNull(price); Objects.requireNonNull(category);
        Objects.requireNonNull(description); Objects.requireNonNull(image);
        this.name=checkedName; this.description=description; this.brand=checkedBrand;
        this.image=image; this.price=price; this.category=category;
    }
    public UUID id(){return id;} public String name(){return name;} public String description(){return description;}
    public String brand(){return brand;} public String image(){return image;} public Money price(){return price;}
    public int stock(){return stock;} public Category category(){return category;} public boolean active(){return active;}
    public Instant createdAt(){return createdAt;}
    public void changeStock(int delta){long next=(long)stock+delta;require(next>=0 && next<=Integer.MAX_VALUE,"Invalid resulting stock");stock=(int)next;}
    public void deactivate(){active=false;}
    @Override public String toString(){return id+" | "+name+" | "+price+" | stock="+stock+" | active="+active;}
}

```

## `Quantity`

مسیر: `src/main/java/shop/model/Quantity.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Quantity(int value) { public Quantity { require(value > 0, "Quantity must be positive"); } }

```

## `Rating`

مسیر: `src/main/java/shop/model/Rating.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record Rating(UUID userId,UUID productId,RatingValue value) { }

```

## `RatingValue`

مسیر: `src/main/java/shop/model/RatingValue.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public record RatingValue(int value) { public RatingValue { require(value >= 1 && value <= 5, "Rating must be 1..5"); } }

```

## `Role`

مسیر: `src/main/java/shop/model/Role.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public enum Role { CUSTOMER, MANAGER }

```

## `Sort`

مسیر: `src/main/java/shop/model/Sort.java`

```java
package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public enum Sort { PRICE_ASC, PRICE_DESC, NEWEST, MOST_POPULAR, HIGHEST_RATED }

```

## `User`

مسیر: `src/main/java/shop/model/User.java`

```java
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

```

## `OrderService`

مسیر: `src/main/java/shop/service/OrderService.java`

```java
package shop.service;

import shop.model.*;
import static shop.model.Domain.*;
import java.util.*;

/** Single-threaded CLI application. Inventory is revalidated and deducted on successful payment. */
public final class OrderService {
    private final Shop shop;
    private final Set<String> usedReferences=new HashSet<>();
    private final PaymentGateway gateway;
    OrderService(Shop shop){this(shop,new SimulatedGateway());}
    public OrderService(Shop shop,PaymentGateway gateway){this.shop=Objects.requireNonNull(shop);this.gateway=Objects.requireNonNull(gateway);}
    public record CartLine(UUID productId,String name,Money unitPrice,int quantity,Money subtotal){ }
    public record CartView(List<CartLine> items,Money total){public CartView{items=List.copyOf(items);}}
    private void check(Product p,int quantity){new Quantity(quantity);require(p.active(),"Product inactive");require(quantity<=p.stock(),"Insufficient stock: "+p.name());}
    public void add(UUID product,int count){User u=shop.current();new Quantity(count);Product p=shop.product(product);long total=(long)u.cart().getOrDefault(product,0)+count;require(total<=Integer.MAX_VALUE,"Quantity overflow");check(p,(int)total);u.setCartQuantity(product,(int)total);}
    public void changeQuantity(UUID product,int count){User u=shop.current();require(u.cart().containsKey(product),"Item not in cart");check(shop.product(product),count);u.setCartQuantity(product,count);}
    public void remove(UUID product){shop.current().removeCartItem(product);}
    public void clear(){shop.current().clearCart();}
    public CartView cart(){
        List<CartLine> lines=new ArrayList<>();Money sum=Money.of("0");
        for(var e:shop.current().cart().entrySet()){Product p=shop.product(e.getKey());Money subtotal=p.price().times(e.getValue());sum=sum.add(subtotal);lines.add(new CartLine(p.id(),p.name(),p.price(),e.getValue(),subtotal));}
        return new CartView(lines,sum);
    }
    public Order checkout(UUID address){
        User u=shop.current();Address shipping=u.address(address);require(!u.cart().isEmpty(),"Cart is empty");List<OrderItem> items=new ArrayList<>();
        for(var e:u.cart().entrySet()){Product p=shop.product(e.getKey());check(p,e.getValue());items.add(new OrderItem(p.id(),p.name(),p.price(),new Quantity(e.getValue())));}
        Order order=new Order(u.id(),items,shipping);shop.orders.put(order.id(),order);u.clearCart();return order;
    }
    public List<Order> orders(){UUID user=shop.current().id();return shop.orders.values().stream().filter(o->o.customerId().equals(user)).toList();}
    public Order details(UUID id){return shop.ownOrder(id);}
    public interface PaymentGateway { Receipt charge(UUID paymentId,Money amount,boolean simulateSuccess); }
    public record Receipt(boolean verified,Money amount,String reference){ }
    public static final class SimulatedGateway implements PaymentGateway {
        @Override public Receipt charge(UUID paymentId,Money amount,boolean simulateSuccess){return new Receipt(simulateSuccess,amount,"SIM-"+paymentId);}
    }
    /** Payment amount is always obtained from the order, never supplied by the CLI. */
    public synchronized Payment pay(UUID orderId,boolean simulateSuccess){
        Order o=shop.ownOrder(orderId);require(o.status()==OrderStatus.UNPAID,"Order already paid");
        for(OrderItem item:o.items())check(shop.product(item.productId()),item.quantity().value());
        Payment p=new Payment(o.id(),o.total());shop.payments.add(p);Receipt receipt;
        try{receipt=gateway.charge(p.id(),p.amount(),simulateSuccess);}catch(RuntimeException ex){p.finish(false,"");return p;}
        boolean valid=receipt!=null && receipt.verified() && receipt.amount()!=null
            && receipt.amount().amount().compareTo(o.total().amount())==0
            && receipt.reference()!=null && !receipt.reference().isBlank() && !usedReferences.contains(receipt.reference());
        if(!valid){p.finish(false,receipt==null?"":receipt.reference());return p;}
        // Recheck the whole order before making any stock mutation.
        for(OrderItem item:o.items())check(shop.product(item.productId()),item.quantity().value());
        for(OrderItem item:o.items()){
            Product product=shop.product(item.productId());int delta=-item.quantity().value();product.changeStock(delta);
            shop.productsService.recordStock(product,shop.current().id(),delta,"Paid order "+o.id());
        }
        usedReferences.add(receipt.reference());p.finish(true,receipt.reference());o.markPaid();return p;
    }
    public List<Order> allOrders(OrderStatus status){shop.manager();return shop.orders.values().stream().filter(o->status==null || o.status()==status).toList();}
    public Order managerDetails(UUID id){shop.manager();Order o=shop.orders.get(id);require(o!=null,"Order not found");return o;}
    public List<Payment> payments(UUID order){shop.ownOrder(order);return shop.payments.stream().filter(p->p.orderId().equals(order)).toList();}
}

```

## `ProductService`

مسیر: `src/main/java/shop/service/ProductService.java`

```java
package shop.service;

import shop.model.*;
import static shop.model.Domain.*;
import java.util.*;
import java.time.Instant;

public final class ProductService {
    private final Shop shop;
    ProductService(Shop shop){this.shop=shop;}
    public List<Category> categories(){return List.copyOf(shop.categories.values());}
    public record Filter(String query,UUID category,Money min,Money max,String brand,Integer minRating,boolean inStock,Sort sort){
        public Filter {
            query=query==null?"":query.trim();require(query.length()<=100,"Search maximum 100 characters");
            if(min!=null && max!=null)require(min.amount().compareTo(max.amount())<=0,"Minimum exceeds maximum");
            if(minRating!=null)new RatingValue(minRating);
            if(sort==null)sort=Sort.NEWEST;
        }
        public static Filter all(){return new Filter("",null,null,null,null,null,false,Sort.NEWEST);}
    }
    public List<Product> search(Filter f){
        if(f.category()!=null)shop.category(f.category());
        Comparator<Product> comparator=switch(f.sort()){
            case PRICE_ASC -> Comparator.comparing(p->p.price().amount());
            case PRICE_DESC -> Comparator.<Product,java.math.BigDecimal>comparing(p->p.price().amount()).reversed();
            case NEWEST -> Comparator.comparing(Product::createdAt).reversed();
            case MOST_POPULAR -> Comparator.comparingLong((Product p)->sold(p.id())).reversed();
            case HIGHEST_RATED -> Comparator.comparingDouble((Product p)->average(p.id())).reversed();
        };
        return shop.products.values().stream().filter(Product::active)
            .filter(p->(p.name()+" "+p.description()).toLowerCase(Locale.ROOT).contains(f.query().toLowerCase(Locale.ROOT)))
            .filter(p->f.category()==null || p.category().id().equals(f.category()))
            .filter(p->f.min()==null || p.price().amount().compareTo(f.min().amount())>=0)
            .filter(p->f.max()==null || p.price().amount().compareTo(f.max().amount())<=0)
            .filter(p->f.brand()==null || f.brand().isBlank() || p.brand().equalsIgnoreCase(f.brand()))
            .filter(p->f.minRating()==null || average(p.id())>=f.minRating())
            .filter(p->!f.inStock() || p.stock()>0).sorted(comparator.thenComparing(p->p.id().toString())).toList();
    }
    public Product details(UUID id){return shop.product(id);}
    public Product create(String name,String description,String brand,String image,Money price,int stock,UUID category){
        User actor=shop.manager();Product p=new Product(name,description,brand,image,price,stock,shop.category(category));shop.products.put(p.id(),p);
        if(stock>0)recordStock(p,actor.id(),stock,"Initial stock");return p;
    }
    public void update(UUID id,String name,String description,String brand,String image,Money price,UUID category){
        shop.manager();shop.product(id).update(name,description,brand,image,price,shop.category(category));
    }
    public void deactivate(UUID id){shop.manager();shop.product(id).deactivate();}
    public List<Product> inventory(){shop.manager();return List.copyOf(shop.products.values());}
    public void changeStock(UUID id,int delta,String reason){User actor=shop.manager();require(delta!=0,"Zero change");String checked=text(reason,"Reason");Product p=shop.product(id);p.changeStock(delta);recordStock(p,actor.id(),delta,checked);}
    void recordStock(Product p,UUID actor,int delta,String reason){shop.inventory.add(new InventoryChange(UUID.randomUUID(),p.id(),actor,delta,p.stock(),reason,Instant.now()));}
    public List<InventoryChange> inventoryHistory(){shop.manager();return List.copyOf(shop.inventory);}
    boolean purchased(UUID user,UUID product){return shop.orders.values().stream().anyMatch(o->o.customerId().equals(user)&&o.status()==OrderStatus.PAID&&o.items().stream().anyMatch(i->i.productId().equals(product)));}
    private long sold(UUID product){return shop.orders.values().stream().filter(o->o.status()==OrderStatus.PAID).flatMap(o->o.items().stream()).filter(i->i.productId().equals(product)).mapToLong(i->i.quantity().value()).sum();}
    public double average(UUID product){shop.product(product);return shop.ratings.values().stream().filter(r->r.productId().equals(product)).mapToInt(r->r.value().value()).average().orElse(0);}
    public void comment(UUID product,String message){User u=shop.current();shop.product(product);require(purchased(u.id(),product),"Buy this product before reviewing");shop.comments.add(new Comment(UUID.randomUUID(),u.id(),product,message,Instant.now()));}
    public void rate(UUID product,int value){User u=shop.current();shop.product(product);require(purchased(u.id(),product),"Buy this product before rating");Rating r=new Rating(u.id(),product,new RatingValue(value));shop.ratings.put(u.id()+":"+product,r);}
    /** Public projection deliberately excludes account identifiers and contact data. */
    public record PublicComment(String text,Instant createdAt){ }
    public List<PublicComment> comments(UUID product){shop.product(product);return shop.comments.stream().filter(c->c.productId().equals(product)).map(c->new PublicComment(c.text(),c.createdAt())).toList();}
}

```

## `Shop`

مسیر: `src/main/java/shop/service/Shop.java`

```java
package shop.service;

import shop.model.*;
import static shop.model.Domain.*;
import java.util.*;

/** In-memory state owned by the service layer; no persistence layer. */
public final class Shop {
    final Map<UUID,User> users = new LinkedHashMap<>();
    final Map<UUID,Product> products = new LinkedHashMap<>();
    final Map<UUID,Category> categories = new LinkedHashMap<>();
    final Map<UUID,Order> orders = new LinkedHashMap<>();
    final List<Payment> payments = new ArrayList<>();
    final List<Comment> comments = new ArrayList<>();
    final Map<String,Rating> ratings = new LinkedHashMap<>();
    final List<InventoryChange> inventory = new ArrayList<>();
    UUID currentUser;
    public final UserService usersService = new UserService(this);
    public final ProductService productsService = new ProductService(this);
    public final OrderService ordersService = new OrderService(this);
    public Shop() {
        Category electronics=new Category(UUID.randomUUID(),"Electronics",true);
        Category books=new Category(UUID.randomUUID(),"Books",true);
        categories.put(electronics.id(),electronics); categories.put(books.id(),books);
        usersService.seedManager();
    }
    User current() { require(currentUser!=null,"Please log in first"); return users.get(currentUser); }
    User manager() { User user=current(); require(user.role()==Role.MANAGER,"Manager only"); return user; }
    Product product(UUID id) { Product p=products.get(id);require(p!=null,"Product not found");return p; }
    Category category(UUID id) { Category c=categories.get(id);require(c!=null && c.active(),"Category not found/active");return c; }
    Order ownOrder(UUID id) {User u=current();Order o=orders.get(id);require(o!=null,"Order not found");require(o.customerId().equals(u.id()),"Not your order");return o;}
}

```

## `UserService`

مسیر: `src/main/java/shop/service/UserService.java`

```java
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

```
