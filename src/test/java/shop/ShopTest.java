package shop;

import shop.model.*;
import shop.service.*;
import java.util.*;
import java.io.*;
import static shop.model.Domain.require;

/** Dependency-free integration tests: run with java -cp out shop.ShopTest. */
public final class ShopTest {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    private static void fails(Runnable action){checks++;try{action.run();}catch(IllegalArgumentException expected){return;}throw new AssertionError("Expected rejection");}
    public static void main(String[] args){
        Shop s=new Shop();UserService u=s.usersService;ProductService p=s.productsService;OrderService o=s.ordersService;
        fails(u::profile);fails(p::inventory);fails(()->u.register("invalid","Name","Password1"));
        fails(()->u.register("a@test.com","Name","short"));
        UUID managerId = u.login("admin@shop.local", "Admin123!").id();
        UUID category = p.categories().get(0).id();
        Product a=p.create("Laptop","Work laptop","Brand","https://example.test/a.jpg",Money.of("100"),5,category);
        Product b=p.create("Mouse","USB mouse","Brand","",Money.of("10"),3,category);
        fails(()->p.changeStock(a.id(),-6,"Bad change"));check(a.stock()==5,"Rejected stock unchanged");
        fails(()->p.create("Bad","","Brand","",Money.of("1"),-1,category));
        u.logout();u.register("alice@test.com","Alice","Password1");
        fails(()->u.register("ALICE@test.com","Alice","Password1"));fails(()->u.login("alice@test.com","wrong"));
        u.login("alice@test.com","Password1");fails(p::inventory);fails(()->p.deactivate(a.id()));
        fails(()->p.rate(a.id(),5));fails(()->p.comment(a.id(),"Not bought"));
        Address address=u.saveAddress(null,"Alice","09123456789","Iran","Tehran","Street 1","1234567890","Home",true);
        Address second=u.saveAddress(null,"Alice","09123456789","Iran","Tehran","Street 2","1234567891","Office",true);
        check(u.addresses().stream().filter(Address::defaultAddress).count()==1,"Single default address");
        fails(()->o.checkout(UUID.randomUUID()));fails(()->o.checkout(address.id()));
        o.add(a.id(),2);o.add(a.id(),1);check(o.cart().total().amount().compareTo(Money.of("300").amount())==0,"Server total");
        fails(()->o.add(a.id(),3));fails(()->o.changeQuantity(a.id(),0));
        o.changeQuantity(a.id(),2);o.add(b.id(),1);o.remove(b.id());
        Order order=o.checkout(address.id());check(o.cart().items().isEmpty(),"Checkout clears cart");
        check(order.total().amount().compareTo(Money.of("200").amount())==0,"Order total");
        u.saveAddress(address.id(),"Alice","09123456789","Iran","Shiraz","Changed","1234567890","Home",false);
        check(order.shippingAddress().city().equals("Tehran"),"Immutable address snapshot");
        check(o.pay(order.id(),false).status()==PaymentStatus.FAILED,"Failed payment");
        check(order.status()==OrderStatus.UNPAID && a.stock()==5,"No failed-payment stock mutation");
        u.logout();u.login("admin@shop.local","Admin123!");
        p.update(a.id(),"Renamed","New description","Brand","",Money.of("150"),category);
        check(order.items().get(0).name().equals("Laptop"),"Name snapshot");
        check(order.total().amount().compareTo(Money.of("200").amount())==0,"Price snapshot");
        check(o.allOrders(OrderStatus.UNPAID).size()==1,"Manager status filter");
        u.logout();u.login("alice@test.com","Password1");
        check(o.pay(order.id(),true).status()==PaymentStatus.SUCCESS,"Successful retry");
        check(a.stock()==3 && order.status()==OrderStatus.PAID,"Paid stock deduction");fails(()->o.pay(order.id(),true));
        p.comment(a.id(),"Works well");p.rate(a.id(),5);p.rate(a.id(),3);
        check(p.average(a.id())==3,"One rating per user, replaced");fails(()->p.rate(a.id(),6));fails(()->p.comment(a.id()," "));
        check(p.comments(a.id()).size()==1,"Public comments");
        fails(()->new ProductService.Filter("x".repeat(101),null,null,null,null,null,false,Sort.NEWEST));
        fails(()->new ProductService.Filter("",null,Money.of("20"),Money.of("10"),null,null,false,Sort.NEWEST));
        check(p.search(new ProductService.Filter("mouse",null,null,null,null,null,false,Sort.NEWEST)).size()==1,"Search");
        check(p.search(new ProductService.Filter("",category,Money.of("100"),null,"Brand",3,true,Sort.PRICE_ASC)).size()==1,"Combined filters");
        u.logout();u.register("bob@test.com","Bob","Password2");u.login("bob@test.com","Password2");
        fails(()->o.details(order.id()));fails(()->o.pay(order.id(),true));fails(()->u.deleteAddress(address.id()));
        fails(()->u.saveAddress(address.id(),"Bob","09123456789","Iran","Tehran","X","123","X",true));
        o.add(a.id(),3);Address bob=u.saveAddress(null,"Bob","09123456789","Iran","Tehran","X","123","X",true);
        Order scarce=o.checkout(bob.id());
        u.logout();u.login("admin@shop.local","Admin123!");p.changeStock(a.id(),-2,"Stock correction");
        u.logout();u.login("bob@test.com","Password2");fails(()->o.pay(scarce.id(),true));check(a.stock()==1,"Stock revalidated");
        OrderService wrongAmount=new OrderService(s,(id,amount,success)->new OrderService.Receipt(true,Money.of("1"),"FAKE"));
        o.add(b.id(),1);Order mismatch=o.checkout(bob.id());
        check(wrongAmount.pay(mismatch.id(),true).status()==PaymentStatus.FAILED,"Reject mismatched gateway amount");
        check(mismatch.status()==OrderStatus.UNPAID && b.stock()==3,"Mismatched receipt has no effects");
        String token=u.requestReset("bob@test.com");u.resetPassword(token,"NewPassword2");fails(u::profile);
        fails(()->u.resetPassword(token,"AnotherPassword"));fails(()->u.login("bob@test.com","Password2"));u.login("bob@test.com","NewPassword2");
        o.add(b.id(),1);o.clear();check(o.cart().total().amount().signum()==0,"Clear cart zero total");
        u.logout();u.login("admin@shop.local","Admin123!");p.deactivate(a.id());
        check(p.search(ProductService.Filter.all()).stream().noneMatch(x->x.id().equals(a.id())),"Inactive hidden");
        check(o.managerDetails(order.id()).items().size()==1,"History preserved");
        List<InventoryChange> inventory = p.inventoryHistory();
        check(inventory.size() == 4, "Each successful stock change creates one entry");
        InventoryChange initial = inventory.get(0);
        check(initial.productId().equals(a.id()) && initial.actorId().equals(managerId)
            && initial.delta() == 5 && initial.stockAfter() == 5, "Initial stock audit");
        InventoryChange purchase = inventory.get(2);
        check(purchase.productId().equals(a.id()) && purchase.actorId().equals(order.customerId())
            && purchase.delta() == -2 && purchase.stockAfter() == 3
            && purchase.reason().equals("Paid order " + order.id()), "Purchase audit");
        InventoryChange correction = inventory.get(3);
        check(correction.productId().equals(a.id()) && correction.actorId().equals(managerId)
            && correction.delta() == -2 && correction.stockAfter() == 1, "Manager adjustment audit");
        u.logout();fails(()->o.add(b.id(),1));
        ByteArrayOutputStream output=new ByteArrayOutputStream();
        new shop.cli.ShopCli(new Shop(),new ByteArrayInputStream("bad\n0\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)),new PrintStream(output)).run();
        check(output.toString().contains("Unknown command"),"CLI invalid input survives");
        checkPaymentRetries();
        checkProductReviews();
        System.out.println("PASS: "+checks+" checks");
    }

    private static void checkPaymentRetries() {
        OrderService.PaymentGateway gateway = (id, amount, success) ->
            new OrderService.Receipt(success, amount, "REUSED-REFERENCE");
        Shop shop = new Shop(gateway);
        UserService users = shop.usersService;
        ProductService products = shop.productsService;
        OrderService orders = shop.ordersService;

        users.login("admin@shop.local", "Admin123!");
        UUID category = products.categories().get(0).id();
        Product first = products.create("Book", "", "Press", "", Money.of("20"), 4, category);
        Product second = products.create("Pen", "", "Office", "", Money.of("10"), 2, category);
        users.logout();
        users.register("pay@test.com", "Customer", "Password1");
        users.login("pay@test.com", "Password1");
        Address address = users.saveAddress(null, "Customer", "09123456789", "Iran",
            "Tehran", "Street 1", "1234567890", "Home", true);

        orders.add(first.id(), 1);
        Order paid = orders.checkout(address.id());
        check(orders.pay(paid.id(), true).status() == PaymentStatus.SUCCESS, "Injected gateway succeeds");

        orders.add(first.id(), 1);
        orders.add(second.id(), 1);
        Order retry = orders.checkout(address.id());
        OrderService sameGateway = new OrderService(shop, gateway);
        check(sameGateway.pay(retry.id(), true).status() == PaymentStatus.FAILED,
            "A second order service rejects an already accepted receipt reference");
        check(retry.status() == OrderStatus.UNPAID && first.stock() == 3 && second.stock() == 2,
            "Repeated reference leaves the order and stock unchanged");

        OrderService stockChanged = new OrderService(shop, (id, amount, success) -> {
            second.changeStock(-2);
            return new OrderService.Receipt(true, amount, "FRESH-REFERENCE");
        });
        fails(() -> stockChanged.pay(retry.id(), true));
        check(retry.status() == OrderStatus.UNPAID && first.stock() == 3,
            "Post-charge stock validation prevents a partial deduction");
        List<Payment> retries = orders.payments(retry.id());
        check(retries.size() == 2 && retries.stream().allMatch(attempt -> attempt.status() == PaymentStatus.FAILED),
            "Post-charge validation failure leaves a completed failed attempt");
    }

    private static void checkProductReviews() {
        Shop shop = new Shop();
        UserService users = shop.usersService;
        ProductService products = shop.productsService;
        OrderService orders = shop.ordersService;
        users.login("admin@shop.local", "Admin123!");
        UUID category = products.categories().get(0).id();
        Product first = products.create("Review book", "", "Press", "", Money.of("20"), 5, category);
        Product second = products.create("Review pen", "", "Office", "", Money.of("10"), 5, category);
        Product unrated = products.create("Unrated", "", "Office", "", Money.of("5"), 5, category);
        users.logout();
        fails(() -> products.comment(first.id(), "Anonymous"));
        fails(() -> products.rate(first.id(), 5));
        check(products.average(unrated.id()) == 0, "Unrated product has zero average");
        User buyer = users.register("review1@test.com", "Reviewer One", "Password1");
        users.login("review1@test.com", "Password1");
        fails(() -> products.comment(first.id(), "No purchase"));
        fails(() -> products.rate(first.id(), 5));
        Address address = users.saveAddress(null, "Reviewer One", "09123456789", "Iran",
            "Tehran", "Street 1", "1234567890", "Home", true);
        orders.add(first.id(), 1);
        Order unpaid = orders.checkout(address.id());
        fails(() -> products.comment(first.id(), "Unpaid"));
        fails(() -> products.rate(first.id(), 5));
        check(orders.pay(unpaid.id(), false).status() == PaymentStatus.FAILED, "Rejected review order payment");
        fails(() -> products.rate(first.id(), 5));
        check(orders.pay(unpaid.id(), true).status() == PaymentStatus.SUCCESS, "Review order paid");
        fails(() -> products.comment(second.id(), "Wrong product"));
        fails(() -> products.rate(second.id(), 5));
        products.comment(first.id(), "Good book");
        products.rate(first.id(), 5);
        products.rate(first.id(), 3);
        check(products.average(first.id()) == 3, "Rating replaces previous buyer rating");
        fails(() -> products.rate(first.id(), 0));
        fails(() -> products.rate(first.id(), 6));
        fails(() -> products.comment(first.id(), " "));
        check(products.average(first.id()) == 3, "Invalid rating does not replace valid rating");
        users.logout();
        List<ProductService.PublicComment> publicComments = products.comments(first.id());
        check(publicComments.size() == 1 && publicComments.get(0).text().equals("Good book")
            && publicComments.get(0).createdAt() != null, "Public comment contains text and time");
        check(Arrays.stream(ProductService.PublicComment.class.getRecordComponents())
            .map(component -> component.getName()).toList().equals(List.of("text", "createdAt")),
            "Public projection exposes no account identifiers");
        check(!publicComments.toString().contains(buyer.id().toString())
            && !publicComments.toString().contains("review1@test.com"), "No account data in public projection");
        users.register("review2@test.com", "Reviewer Two", "Password2");
        users.login("review2@test.com", "Password2");
        Address other = users.saveAddress(null, "Reviewer Two", "09123456789", "Iran",
            "Tehran", "Street 2", "1234567891", "Home", true);
        orders.add(first.id(), 1);
        orders.add(second.id(), 1);
        Order paid = orders.checkout(other.id());
        check(orders.pay(paid.id(), true).status() == PaymentStatus.SUCCESS, "Second buyer order paid");
        products.rate(first.id(), 5);
        products.rate(second.id(), 2);
        check(products.average(first.id()) == 4, "Average uses one rating per buyer");
        check(products.average(second.id()) == 2, "Ratings isolated per product");
        check(products.search(new ProductService.Filter("", null, null, null, null, 3, false,
            Sort.HIGHEST_RATED)).stream().map(Product::id).toList().equals(List.of(first.id())),
            "Minimum rating filter excludes lower and unrated products");
        check(products.search(new ProductService.Filter("", null, null, null, null, null, false,
            Sort.HIGHEST_RATED)).stream().map(Product::id).toList()
            .equals(List.of(first.id(), second.id(), unrated.id())), "Highest rated sort descending");
        check(products.comments(second.id()).isEmpty(), "Comments isolated per product");
        fails(() -> products.average(UUID.randomUUID()));
        fails(() -> products.comments(UUID.randomUUID()));
    }
}
