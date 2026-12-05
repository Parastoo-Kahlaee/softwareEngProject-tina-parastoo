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
