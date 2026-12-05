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
