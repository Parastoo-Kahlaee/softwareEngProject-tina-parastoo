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
    final InventoryLedger inventoryLedger = new InventoryLedger();
    UUID currentUser;
    public final UserService usersService;
    public final ProductService productsService = new ProductService(this);
    public final OrderService ordersService;

    public Shop() {
        this(new OrderService.SimulatedGateway());
    }

    public Shop(OrderService.PaymentGateway paymentGateway) {
        usersService = new UserService(this, new Pbkdf2PasswordHasher());
        ordersService = new OrderService(this, paymentGateway);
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
